package com.barberia.api_gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtAuthorizationGlobalFilterTest {

    private static final String SECRET = "test-only-signing-key-with-at-least-32-characters";
    private JwtAuthorizationGlobalFilter filter;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        filter = new JwtAuthorizationGlobalFilter(SECRET);
    }

    @Test
    void rechazaSinTokenElListadoAdministrativo() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/citas").build());

        filter.filter(exchange, ignored -> Mono.empty()).block(Duration.ofSeconds(1));

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void clienteNoPuedeModificarServicios() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/servicios")
                        .header("Authorization", "Bearer " + token("CLIENTE", 12L))
                        .build());

        filter.filter(exchange, ignored -> Mono.empty()).block(Duration.ofSeconds(1));

        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    void sustituyeHeadersDeIdentidadPorClaimsVerificados() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/citas")
                        .header("Authorization", "Bearer " + token("CLIENTE", 12L))
                        .header("rol", "ADMIN")
                        .header("usuarioId", "999")
                        .build());
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = next -> {
            forwarded.set(next);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block(Duration.ofSeconds(1));

        assertNotNull(forwarded.get());
        assertEquals("CLIENTE", forwarded.get().getRequest().getHeaders().getFirst("rol"));
        assertEquals("12", forwarded.get().getRequest().getHeaders().getFirst("usuarioId"));
        assertFalse(forwarded.get().getRequest().getHeaders().getFirst("Authorization").isBlank());
    }

    private String token(String role, Long id) {
        return Jwts.builder()
                .subject("test@barberia.cl")
                .claim("id", id)
                .claim("rol", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();
    }
}
