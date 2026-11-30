package com.barberia.api_gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class JwtAuthorizationGlobalFilter implements GlobalFilter, Ordered {

    private final SecretKey signingKey;

    public JwtAuthorizationGlobalFilter(@Value("${jwt.secret}") String secret) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        if (method == HttpMethod.OPTIONS || isDocumentation(path)
                || isPublicAuthentication(path, method)) {
            return chain.filter(withTrustedIdentity(exchange, request, null, null));
        }

        String authorization = request.getHeaders().getFirst("Authorization");
        Claims claims = null;
        if (authorization != null) {
            if (!authorization.startsWith("Bearer ")) return reject(exchange, HttpStatus.UNAUTHORIZED);
            try {
                claims = Jwts.parser()
                        .verifyWith(signingKey)
                        .build()
                        .parseSignedClaims(authorization.substring(7))
                        .getPayload();
            } catch (JwtException | IllegalArgumentException invalidToken) {
                return reject(exchange, HttpStatus.UNAUTHORIZED);
            }
        }

        if (claims == null && !isPublicRead(path, method)) {
            return reject(exchange, HttpStatus.UNAUTHORIZED);
        }
        if (claims != null && !isAllowed(path, method, claims)) {
            return reject(exchange, HttpStatus.FORBIDDEN);
        }

        String role = claims == null ? null : claims.get("rol", String.class);
        Object rawId = claims == null ? null : claims.get("id");
        String userId = rawId instanceof Number ? String.valueOf(((Number) rawId).longValue()) : null;
        return chain.filter(withTrustedIdentity(exchange, request, role, userId));
    }

    private boolean isAllowed(String path, HttpMethod method, Claims claims) {
        Object rawRole = claims.get("rol");
        Object rawId = claims.get("id");
        if (!(rawRole instanceof String roleClaim) || !(rawId instanceof Number idClaim)) return false;
        String role = roleClaim.toUpperCase(Locale.ROOT);
        long userId = idClaim.longValue();
        if (userId <= 0) return false;

        if (isPublicRead(path, method)) return true;
        if (method == HttpMethod.POST && path.equals("/api/v1/citas")) return role.equals("CLIENTE");
        if (method == HttpMethod.GET && path.matches("/api/v1/citas/cliente/\\d+")) {
            String requestedId = path.substring(path.lastIndexOf('/') + 1);
            return role.equals("ADMIN") || (role.equals("CLIENTE") && requestedId.equals(Long.toString(userId)));
        }
        if (method == HttpMethod.GET && path.matches("/api/v1/citas/\\d+")) {
            return role.equals("ADMIN") || role.equals("CLIENTE");
        }
        if (method == HttpMethod.POST && path.matches("/api/v1/citas/\\d+/estado")) {
            return role.equals("ADMIN") || role.equals("CLIENTE");
        }
        return role.equals("ADMIN");
    }

    private boolean isPublicAuthentication(String path, HttpMethod method) {
        return method == HttpMethod.POST
                && (path.equals("/auth/login") || path.equals("/auth/registro"));
    }

    private boolean isPublicRead(String path, HttpMethod method) {
        if (method != HttpMethod.GET) return false;
        return path.equals("/api/v1/citas/disponibilidad")
                || path.matches("/api/v1/servicios(?:/\\d+)?")
                || path.matches("/api/v1/barberos(?:/\\d+)?")
                || path.matches("/api/v1/especialidades(?:/\\d+)?")
                || path.matches("/sucursales(?:/\\d+)?")
                || path.matches("/promociones(?:/\\d+)?");
    }

    private boolean isDocumentation(String path) {
        return path.equals("/swagger-ui.html")
                || path.startsWith("/swagger-ui/")
                || path.startsWith("/v3/api-docs")
                || path.matches("/[a-z-]+-api/v3/api-docs");
    }

    private ServerWebExchange withTrustedIdentity(
            ServerWebExchange exchange, ServerHttpRequest request, String role, String userId) {
        ServerHttpRequest sanitized = request.mutate().headers(headers -> {
            headers.remove("rol");
            headers.remove("usuarioId");
            if (role != null) headers.set("rol", role);
            if (userId != null) headers.set("usuarioId", userId);
        }).build();
        return exchange.mutate().request(sanitized).build();
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"error\":\"" + (status == HttpStatus.UNAUTHORIZED
                ? "Autenticación requerida o token inválido."
                : "No tienes permiso para esta operación.") + "\"}").getBytes(StandardCharsets.UTF_8);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
