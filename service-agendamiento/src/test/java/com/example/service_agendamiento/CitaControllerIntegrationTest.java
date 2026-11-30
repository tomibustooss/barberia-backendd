package com.example.service_agendamiento;

import com.example.service_agendamiento.model.Cita;
import com.example.service_agendamiento.repository.CitaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de integración para CitaController.
 *
 * Usa el perfil 'test' con H2 en memoria para no depender
 * de MySQL durante la ejecución de los tests.
 *
 * Cubre los requisitos de:
 * - GET  /api/v1/citas          → listar todas
 * - GET  /api/v1/citas/cliente/{id} → filtrar por cliente
 * - GET  /api/v1/citas/fecha/{fecha} → filtrar por fecha
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CitaControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CitaRepository citaRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        citaRepository.deleteAll();

        // Insertar citas de prueba directamente en la BD H2
        Cita c1 = new Cita();
        c1.setClienteId(1L);
        c1.setBarberoId(1L);
        c1.setServicioId(1L);
        c1.setFecha(LocalDate.of(2026, 12, 1));
        c1.setHora(LocalTime.of(10, 30));
        c1.setEstado("PENDIENTE");
        citaRepository.save(c1);

        Cita c2 = new Cita();
        c2.setClienteId(2L);
        c2.setBarberoId(2L);
        c2.setServicioId(2L);
        c2.setFecha(LocalDate.of(2026, 12, 2));
        c2.setHora(LocalTime.of(14, 0));
        c2.setEstado("CONFIRMADA");
        citaRepository.save(c2);
    }

    @Test
    void listarTodasLasCitas_debeRetornarDosRegistros() throws Exception {
        mockMvc.perform(get("/api/v1/citas")
                        .header("rol", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void listarPorCliente_debeRetornarSoloCitasDelCliente() throws Exception {
        mockMvc.perform(get("/api/v1/citas/cliente/1")
                        .header("rol", "ADMIN")
                        .header("usuarioId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].clienteId").value(1));
    }

    @Test
    void listarPorFecha_debeRetornarCitasDeLaFechaIndicada() throws Exception {
        mockMvc.perform(get("/api/v1/citas/fecha/2026-12-01")
                        .header("rol", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"));
    }

    @Test
    void listarPorCliente_sinRolCorrectoClienteAjeno_debeRetornar403() throws Exception {
        // Cliente 1 intentando ver las citas del cliente 2
        mockMvc.perform(get("/api/v1/citas/cliente/2")
                        .header("rol", "CLIENTE")
                        .header("usuarioId", "1"))
                .andExpect(status().isForbidden());
    }

    @Test
    void clientePuedeCancelarUnaCitaFuturaUnaSolaVez() throws Exception {
        Long citaId = citaRepository.findByClienteId(1L).get(0).getId();
        String body = "{\"estado\":\"CANCELADA\"}";

        mockMvc.perform(post("/api/v1/citas/" + citaId + "/estado")
                        .header("rol", "CLIENTE")
                        .header("usuarioId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADA"));

        mockMvc.perform(post("/api/v1/citas/" + citaId + "/estado")
                        .header("rol", "CLIENTE")
                        .header("usuarioId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }
}
