package com.example.service_agendamiento;

import com.example.service_agendamiento.model.Cita;
import com.example.service_agendamiento.repository.CitaRepository;
import com.example.service_agendamiento.services.AgendamientoService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AgendamientoAvailabilityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private AgendamientoService agendamientoService;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpServer dependencies;
    private LocalDate fecha;

    @BeforeEach
    void setUp() throws Exception {
        citaRepository.deleteAll();
        fecha = LocalDate.now().plusDays(1);
        dependencies = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        dependencies.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String body;
            if (path.startsWith("/api/v1/servicios/")) {
                boolean larga = path.endsWith("/2");
                body = "{\"id\":1,\"nombre\":\"Servicio\",\"duracionMinutos\":"
                        + (larga ? "60" : "40") + ",\"precio\":18000}";
            } else if (path.startsWith("/api/v1/barberos/")) {
                body = "{\"id\":1,\"nombre\":\"Barbero\"}";
            } else if (path.startsWith("/sucursales/")) {
                body = "{\"id\":1,\"nombre\":\"Sucursal\"}";
            } else {
                body = "{\"id\":1,\"correo\":\"cliente@test.cl\"}";
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        dependencies.start();
        String baseUrl = "http://127.0.0.1:" + dependencies.getAddress().getPort();
        ReflectionTestUtils.setField(agendamientoService, "clientesUrl", baseUrl);
        ReflectionTestUtils.setField(agendamientoService, "barberosUrl", baseUrl);
        ReflectionTestUtils.setField(agendamientoService, "serviciosUrl", baseUrl);
        ReflectionTestUtils.setField(agendamientoService, "sucursalesUrl", baseUrl);
    }

    @AfterEach
    void detenerDependencias() {
        if (dependencies != null) dependencies.stop(0);
    }

    @Test
    void disponibilidadExcluyeSolapamientosYHorariosPasados() throws Exception {
        citaRepository.save(cita(fecha, LocalTime.of(10, 0), 2L, "PENDIENTE"));
        citaRepository.save(cita(fecha, LocalTime.of(12, 0), 1L, "CANCELADA"));

        MvcResult result = mockMvc.perform(get("/api/v1/citas/disponibilidad")
                        .param("fecha", fecha.toString())
                        .param("barberoId", "1")
                        .param("servicioId", "1")
                        .param("sucursalId", "1"))
                .andExpect(status().isOk())
                .andReturn();

        List<String> slots = objectMapper.readValue(result.getResponse().getContentAsString(), new TypeReference<>() {});
        assertFalse(slots.contains("09:30:00"));
        assertFalse(slots.contains("10:00:00"));
        assertFalse(slots.contains("10:30:00"));
        assertTrue(slots.contains("11:00:00"));
        assertTrue(slots.contains("12:00:00"));

        mockMvc.perform(get("/api/v1/citas/disponibilidad")
                        .param("fecha", LocalDate.now().minusDays(1).toString())
                        .param("barberoId", "1")
                        .param("servicioId", "1")
                        .param("sucursalId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void crearCitaUsaClientePrecioYEstadoDelServidorYRechazaDuplicados() throws Exception {
        String body = """
                {"fecha":"%s","hora":"11:00","costo":1,"estado":"COMPLETADA",
                 "clienteId":999,"barberoId":1,"servicioId":1,"sucursalId":1}
                """.formatted(fecha);

        mockMvc.perform(post("/api/v1/citas")
                        .header("rol", "CLIENTE")
                        .header("usuarioId", "12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteId").value(12))
                .andExpect(jsonPath("$.costo").value(18000.0))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        mockMvc.perform(post("/api/v1/citas")
                        .header("rol", "CLIENTE")
                        .header("usuarioId", "12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void crearCitaRechazaFechaPasada() throws Exception {
        String body = """
                {"fecha":"%s","hora":"11:00","barberoId":1,"servicioId":1,"sucursalId":1}
                """.formatted(LocalDate.now().minusDays(1));

        mockMvc.perform(post("/api/v1/citas")
                        .header("rol", "CLIENTE")
                        .header("usuarioId", "12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    private Cita cita(LocalDate fecha, LocalTime hora, Long serviceId, String estado) {
        Cita cita = new Cita();
        cita.setFecha(fecha);
        cita.setHora(hora);
        cita.setClienteId(12L);
        cita.setBarberoId(1L);
        cita.setServicioId(serviceId);
        cita.setSucursalId(1L);
        cita.setCosto(18000.0);
        cita.setEstado(estado);
        return cita;
    }
}
