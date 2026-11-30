package com.barberia.service_pagos.service;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import com.barberia.service_pagos.model.Pago;
import com.barberia.service_pagos.repository.PagoRepository;

@Service
public class PagoService {

    private static final Duration SERVICE_TIMEOUT = Duration.ofSeconds(3);

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private WebClient.Builder webClientBuilder;

    @Value("${barberia.service-agendamiento.url:http://localhost:8083}")
    private String agendamientoUrl;

    public Pago registrar(Pago pago) {
        if (pago.getCitaId() == null) {
            throw new RuntimeException("citaId es obligatorio");
        }
        if (fetchCita(pago.getCitaId()) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cita no encontrada.");
        }
        if (pago.getEstado() == null || pago.getEstado().isBlank()) {
            pago.setEstado("PENDIENTE");
        }
        if (pago.getFecha() == null) {
            pago.setFecha(LocalDateTime.now());
        }
        Pago guardado = pagoRepository.save(pago);
        return enriquecer(guardado);
    }

    public Pago obtener(Long id) {
        Pago p = pagoRepository.findById(id).orElse(null);
        if (p == null) {
            return null;
        }
        return enriquecer(p);
    }

    public List<Pago> listar() {
        return pagoRepository.findAll().stream().map(this::enriquecer).toList();
    }

    public List<Pago> listarPorCita(Long citaId) {
        return pagoRepository.findByCitaId(citaId).stream().map(this::enriquecer).toList();
    }

    public List<Pago> listarPorEstado(String estado) {
        return pagoRepository.findByEstado(estado).stream().map(this::enriquecer).toList();
    }

    public Pago cambiarEstado(Long id, String estado) {
        Pago p = pagoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pago no encontrado"));
        p.setEstado(estado);
        return enriquecer(pagoRepository.save(p));
    }

    private Pago enriquecer(Pago pago) {
        pago.setDatosCita(fetchCita(pago.getCitaId()));
        return pago;
    }

    private Object fetchCita(Long citaId) {
        try {
            return webClientBuilder.build()
                    .get()
                    .uri(agendamientoUrl + "/api/v1/citas/internal/" + citaId)
                    .retrieve()
                    .bodyToMono(Object.class)
                    .block(SERVICE_TIMEOUT);
        } catch (WebClientResponseException.NotFound notFound) {
            return null;
        } catch (WebClientRequestException | WebClientResponseException requestFailure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar la cita con el servicio de agendamiento.", requestFailure);
        } catch (IllegalStateException timeout) {
            if (timeout.getCause() instanceof TimeoutException) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "El servicio de agendamiento excedió el tiempo de espera.", timeout);
            }
            throw timeout;
        }
    }
}
