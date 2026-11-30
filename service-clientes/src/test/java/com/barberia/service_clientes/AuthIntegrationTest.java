package com.barberia.service_clientes;

import com.barberia.service_clientes.model.Cliente;
import com.barberia.service_clientes.repository.ClienteRepository;
import com.barberia.service_clientes.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Pruebas de integración para AuthController y ClienteController.
 *
 * Verifica el flujo completo:
 *   1. POST /auth/login → genera JWT
 *   2. GET  /clientes   → acceso público
 *   3. PUT  /clientes/{id} → solo con token ADMIN
 *   4. PUT  /clientes/{id} sin token → 403
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClienteRepository clienteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        clienteRepository.deleteAll();

        Cliente admin = new Cliente();
        admin.setNombres("Admin");
        admin.setApellidos("Test");
        admin.setCorreo("admin@test.cl");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setRol("ADMIN");
        clienteRepository.save(admin);

        Cliente cliente = new Cliente();
        cliente.setNombres("Ana");
        cliente.setApellidos("García");
        cliente.setCorreo("cliente@test.cl");
        cliente.setPassword(passwordEncoder.encode("cliente123"));
        cliente.setRol("CLIENTE");
        clienteRepository.save(cliente);
    }

    @Test
    void login_conCredencialesCorrectas_debeRetornarToken() throws Exception {
        String body = """
                {"correo":"admin@test.cl","password":"admin123"}
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    void login_conPasswordIncorrecta_debeRetornar401() throws Exception {
        String body = """
                {"correo":"admin@test.cl","password":"wrongpass"}
                """;

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listarClientes_esPublico_debeRetornar200() throws Exception {
        mockMvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void eliminarCliente_sinToken_debeRetornar403() throws Exception {
        Long id = clienteRepository.findAll().get(0).getId();

        mockMvc.perform(delete("/clientes/" + id))
                .andExpect(status().isForbidden());
    }

    @Test
    void eliminarCliente_conTokenAdmin_debeRetornar204() throws Exception {
        Long id = clienteRepository.findAll().get(0).getId();
        String token = jwtUtil.generateToken(id, "admin@test.cl", "ADMIN");

        mockMvc.perform(delete("/clientes/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    @Test
    void eliminarCliente_conTokenCliente_debeRetornar403() throws Exception {
        Long id = clienteRepository.findAll().get(0).getId();
        String token = jwtUtil.generateToken(99L, "cliente@test.cl", "CLIENTE");

        mockMvc.perform(delete("/clientes/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
