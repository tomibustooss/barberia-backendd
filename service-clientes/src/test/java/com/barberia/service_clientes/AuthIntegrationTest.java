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
    void login_conCorreoDuplicadoAutenticaLaCuentaQueCoincideSinFallarLaConsulta() throws Exception {
        Cliente duplicado = new Cliente();
        duplicado.setNombres("Otra");
        duplicado.setApellidos("Cuenta");
        duplicado.setCorreo("admin@test.cl");
        duplicado.setPassword(passwordEncoder.encode("otra-clave"));
        duplicado.setRol("CLIENTE");
        clienteRepository.save(duplicado);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@test.cl\",\"password\":\"otra-clave\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"));
    }

    @Test
    void registro_guardaClienteConRolForzadoYNoDevuelvePassword() throws Exception {
        String body = """
                {"run":"12345678-5","nombres":"Camila","apellidos":"Prueba",
                 "correo":"camila@test.cl","telefono":"+56911112222",
                 "password":"segura123","rol":"ADMIN"}
                """;

        mockMvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password").doesNotExist());

        Cliente guardado = clienteRepository.findAllByCorreoIgnoreCase("camila@test.cl").get(0);
        org.junit.jupiter.api.Assertions.assertEquals("CLIENTE", guardado.getRol());
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches("segura123", guardado.getPassword()));
    }

    @Test
    void registro_rechazaCorreoDuplicadoYRunInvalido() throws Exception {
        String correoDuplicado = """
                {"run":"12345678-5","nombres":"Camila","apellidos":"Prueba",
                 "correo":"admin@test.cl","telefono":"+56911112222","password":"segura123"}
                """;
        mockMvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(correoDuplicado))
                .andExpect(status().isConflict());

        String runInvalido = """
                {"run":"12345678-9","nombres":"Camila","apellidos":"Prueba",
                 "correo":"otra@test.cl","telefono":"+56911112222","password":"segura123"}
                """;
        mockMvc.perform(post("/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(runInvalido))
                .andExpect(status().isBadRequest());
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
    void hashesDeSeedCorrespondenALasClavesIniciales() {
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(
                "admin123", "$2a$10$RTwXkqT7YYk2uyssyxYgh.Ot0HAsXkzdzYOqYn/iT47eXWPrRd0/m"));
        org.junit.jupiter.api.Assertions.assertTrue(passwordEncoder.matches(
                "cliente123", "$2a$10$x.26Vdens7luDeOvI5mkxumqmbb9pcEsL1fNsnLdAd9vS7.5d3BM2"));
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
