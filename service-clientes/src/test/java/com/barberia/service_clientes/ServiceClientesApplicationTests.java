package com.barberia.service_clientes;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ServiceClientesApplicationTests {

    @Test
    void contextLoads() {
        // Verifica que el contexto levanta con Spring Security + JWT + H2
    }
}
