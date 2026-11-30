package com.example.service_agendamiento.services;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeoutException;

import com.example.service_agendamiento.model.Cita;
import com.example.service_agendamiento.repository.CitaRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AgendamientoService {

    private static final Logger log = LoggerFactory.getLogger(AgendamientoService.class);
    private static final Set<String> ACTIVE_STATES = Set.of("PENDIENTE", "CONFIRMADA");
    private static final Set<String> ALLOWED_STATES = Set.of("PENDIENTE", "CONFIRMADA", "COMPLETADA", "CANCELADA");
    private static final Duration SERVICE_TIMEOUT = Duration.ofSeconds(3);

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private WebClient.Builder webClientBuilder;

    @Value("${barberia.service-clientes.url:http://localhost:8082}")
    private String clientesUrl;

    @Value("${barberia.service-barberos.url:http://localhost:8084}")
    private String barberosUrl;

    @Value("${barberia.service-servicios.url:http://localhost:8085}")
    private String serviciosUrl;

    @Value("${barberia.service-sucursales.url:http://localhost:8087}")
    private String sucursalesUrl;

    @Value("${barberia.horario.inicio:09:00}")
    private LocalTime horarioInicio;

    @Value("${barberia.horario.fin:20:00}")
    private LocalTime horarioFin;

    @Value("${barberia.horario.intervalo-minutos:30}")
    private int intervaloMinutos;

    @Transactional
    public synchronized Cita guardarCita(Cita cita) {
        if (cita.getFecha() == null || cita.getHora() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha y el horario son obligatorios.");
        }
        if (cita.getFecha().isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se puede reservar una fecha pasada.");
        }
        validarReferencias(cita);
        Map<?, ?> servicio = comoMapa(fetchRequired(serviciosUrl + "/api/v1/servicios/" + cita.getServicioId(), "Servicio"));
        int duracion = numero(servicio.get("duracionMinutos"), "La duración del servicio no es válida.");
        double precio = decimal(servicio.get("precio"), "El precio del servicio no es válido.");

        if (!horarioValido(cita.getHora(), duracion)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El horario solicitado está fuera del horario de atención.");
        }
        if (!disponible(cita.getFecha(), cita.getBarberoId(), cita.getHora(), duracion)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El horario ya no está disponible para ese barbero.");
        }

        cita.setCosto(precio);
        cita.setEstado("PENDIENTE");
        return enriquecer(citaRepository.save(cita));
    }

    public List<LocalTime> disponibilidad(LocalDate fecha, Long barberoId, Long servicioId, Long sucursalId) {
        if (fecha == null || barberoId == null || servicioId == null || sucursalId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fecha, servicio, barbero y sucursal son obligatorios.");
        }
        if (fecha.isBefore(LocalDate.now())) return List.of();

        Map<?, ?> servicio = comoMapa(fetchRequired(serviciosUrl + "/api/v1/servicios/" + servicioId, "Servicio"));
        int duracion = numero(servicio.get("duracionMinutos"), "La duración del servicio no es válida.");
        fetchRequired(barberosUrl + "/api/v1/barberos/" + barberoId, "Barbero");
        fetchRequired(sucursalesUrl + "/sucursales/" + sucursalId, "Sucursal");

        if (intervaloMinutos <= 0 || !horarioInicio.isBefore(horarioFin)) {
            throw new IllegalStateException("La configuración de horarios de atención no es válida.");
        }
        List<Cita> existentes = citaRepository.findByFecha(fecha);
        Map<Long, Integer> duraciones = duracionesExistentes(existentes, barberoId);
        java.util.ArrayList<LocalTime> horarios = new java.util.ArrayList<>();
        for (LocalTime hora = horarioInicio; !hora.plusMinutes(duracion).isAfter(horarioFin); hora = hora.plusMinutes(intervaloMinutos)) {
            if (disponible(fecha, barberoId, hora, duracion, existentes, duraciones)) horarios.add(hora);
        }
        return horarios;
    }

    private boolean horarioValido(LocalTime hora, int duracion) {
        return intervaloMinutos > 0
                && !hora.isBefore(horarioInicio)
                && !hora.plusMinutes(duracion).isAfter(horarioFin)
                && (hora.getMinute() % intervaloMinutos == 0)
                && hora.getSecond() == 0
                && hora.getNano() == 0;
    }

    private boolean disponible(LocalDate fecha, Long barberoId, LocalTime hora, int duracion) {
        List<Cita> existentes = citaRepository.findByFecha(fecha);
        Map<Long, Integer> duraciones = duracionesExistentes(existentes, barberoId);
        return disponible(fecha, barberoId, hora, duracion, existentes, duraciones);
    }

    private boolean disponible(
            LocalDate fecha, Long barberoId, LocalTime hora, int duracion,
            List<Cita> existentes, Map<Long, Integer> duraciones) {
        LocalDateTime inicio = LocalDateTime.of(fecha, hora);
        LocalDateTime fin = inicio.plusMinutes(duracion);
        for (Cita existente : existentes) {
            if (!barberoId.equals(existente.getBarberoId())
                    || !ACTIVE_STATES.contains(normalizarEstado(existente.getEstado()))
                    || existente.getHora() == null) continue;

            int duracionExistente = existente.getServicioId() == null
                    ? intervaloMinutos : duraciones.getOrDefault(existente.getServicioId(), intervaloMinutos);
            LocalDateTime inicioExistente = LocalDateTime.of(fecha, existente.getHora());
            LocalDateTime finExistente = inicioExistente.plusMinutes(duracionExistente);
            if (inicio.isBefore(finExistente) && fin.isAfter(inicioExistente)) return false;
        }
        return !fecha.equals(LocalDate.now()) || inicio.isAfter(LocalDateTime.now());
    }

    private Map<Long, Integer> duracionesExistentes(List<Cita> citas, Long barberoId) {
        Map<Long, Integer> duraciones = new HashMap<>();
        for (Cita existente : citas) {
            Long servicioId = existente.getServicioId();
            if (!barberoId.equals(existente.getBarberoId())
                    || !ACTIVE_STATES.contains(normalizarEstado(existente.getEstado()))
                    || servicioId == null || duraciones.containsKey(servicioId)) continue;
            Map<?, ?> servicio = comoMapa(fetchRequired(
                    serviciosUrl + "/api/v1/servicios/" + servicioId, "Servicio"));
            duraciones.put(servicioId, numero(servicio.get("duracionMinutos"),
                    "La duración del servicio no es válida."));
        }
        return duraciones;
    }

    private void validarReferencias(Cita cita) {
        if (cita.getClienteId() == null || cita.getBarberoId() == null
                || cita.getServicioId() == null || cita.getSucursalId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cliente, barbero, servicio y sucursal son obligatorios.");
        }
        fetchRequired(clientesUrl + "/clientes/" + cita.getClienteId(), "Cliente");
        fetchRequired(barberosUrl + "/api/v1/barberos/" + cita.getBarberoId(), "Barbero");
        fetchRequired(sucursalesUrl + "/sucursales/" + cita.getSucursalId(), "Sucursal");
    }

    public Cita cambiarEstado(Long id, String nuevoEstado) {
        Cita cita = citaRepository.findById(id).orElse(null);
        if (cita == null) return null;
        String estado = normalizarEstado(nuevoEstado);
        if (!ALLOWED_STATES.contains(estado)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado de la cita no es válido.");
        }
        if ("CANCELADA".equals(estado)) {
            if (!ACTIVE_STATES.contains(normalizarEstado(cita.getEstado()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "La cita ya no se puede cancelar.");
            }
            if (cita.getFecha() == null || cita.getHora() == null
                    || !LocalDateTime.of(cita.getFecha(), cita.getHora()).isAfter(LocalDateTime.now())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede cancelar una cita pasada.");
            }
        }
        cita.setEstado(estado);
        return enriquecer(citaRepository.save(cita));
    }

    public Cita obtenerCitaCompleta(Long id) {
        return citaRepository.findById(id).map(this::enriquecer).orElse(null);
    }

    public List<Cita> listarTodas() {
        return citaRepository.findAll().stream().map(this::enriquecer).toList();
    }

    public List<Cita> listarPorCliente(Long clienteId) {
        return citaRepository.findByClienteId(clienteId).stream().map(this::enriquecer).toList();
    }

    public List<Cita> listarPorBarbero(Long barberoId) {
        return citaRepository.findByBarberoId(barberoId).stream().map(this::enriquecer).toList();
    }

    public List<Cita> listarPorFecha(LocalDate fecha) {
        return citaRepository.findByFecha(fecha).stream().map(this::enriquecer).toList();
    }

    private Cita enriquecer(Cita cita) {
        cita.setDatosCliente(fetchOptional(clientesUrl + "/clientes/" + cita.getClienteId()));
        cita.setDatosBarbero(fetchOptional(barberosUrl + "/api/v1/barberos/" + cita.getBarberoId()));
        cita.setDatosServicio(fetchOptional(serviciosUrl + "/api/v1/servicios/" + cita.getServicioId()));
        if (cita.getSucursalId() != null) {
            cita.setDatosSucursal(fetchOptional(sucursalesUrl + "/sucursales/" + cita.getSucursalId()));
        }
        return cita;
    }

    private Object fetchRequired(String url, String resourceName) {
        try {
            Object response = webClientBuilder.build().get().uri(url).retrieve()
                    .bodyToMono(Object.class).block(SERVICE_TIMEOUT);
            if (response == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, resourceName + " no encontrado.");
            }
            return response;
        } catch (WebClientResponseException.NotFound notFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, resourceName + " no encontrado.");
        } catch (WebClientRequestException | WebClientResponseException requestFailure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo validar " + resourceName.toLowerCase() + " con su servicio.", requestFailure);
        } catch (IllegalStateException timeout) {
            if (timeout.getCause() instanceof TimeoutException) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "El servicio de " + resourceName.toLowerCase() + " excedió el tiempo de espera.", timeout);
            }
            throw timeout;
        }
    }

    private Object fetchOptional(String url) {
        try {
            return webClientBuilder.build().get().uri(url).retrieve()
                    .bodyToMono(Object.class).block(SERVICE_TIMEOUT);
        } catch (WebClientRequestException | WebClientResponseException failure) {
            log.warn("No se pudo enriquecer una cita desde {}: {}", url, failure.getMessage());
            return null;
        } catch (IllegalStateException timeout) {
            if (!(timeout.getCause() instanceof TimeoutException)) throw timeout;
            log.warn("Tiempo de espera agotado al enriquecer una cita desde {}", url);
            return null;
        }
    }

    private Map<?, ?> comoMapa(Object value) {
        if (value instanceof Map<?, ?> map) return map;
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "El servicio devolvió datos no válidos.");
    }

    private int numero(Object value, String error) {
        if (value instanceof Number number && number.intValue() > 0) return number.intValue();
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, error);
    }

    private double decimal(Object value, String error) {
        if (value instanceof Number number && number.doubleValue() >= 0) return number.doubleValue();
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, error);
    }

    private String normalizarEstado(String estado) {
        return estado == null ? "" : estado.trim().toUpperCase(java.util.Locale.ROOT);
    }
}
