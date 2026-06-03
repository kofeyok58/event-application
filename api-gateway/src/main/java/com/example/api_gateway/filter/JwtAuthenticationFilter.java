package com.example.api_gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    @Value("${app.jwt.secret}")
    private String secretKey;

    private static final List<String> PUBLIC_ENDPOINTS = List.of(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/verify-email",
            "/api/auth/refresh"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        if (path.contains("/images/")) {
            System.out.println("Skipping auth for image: " + path);
            return chain.filter(exchange);
        }
        if (isPublicEndpoint(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return unauthorizedResponse(exchange, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);

        try {

            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return unauthorizedResponse(exchange, "Invalid token format");
            }

            String payload = new String(Base64.getDecoder().decode(parts[1]));
            System.out.println("Gateway: Token payload: " + payload);

            // Извлекаем данные из payload
            String email = extractFromPayload(payload, "sub");
            Long userId = extractLongFromPayload(payload, "userId");
            String role = extractFromPayload(payload, "role");

            System.out.println("Gateway: Extracted - email: " + email + ", userId: " + userId + ", role: " + role);

            if (userId == null) {
                return unauthorizedResponse(exchange, "Invalid token: missing userId");
            }

            // Создаем новый запрос с добавленными заголовками
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                    .header(HttpHeaders.AUTHORIZATION, authHeader)  // Сохраняем оригинальный заголовок
                    .header("X-User-Id", String.valueOf(userId))
                    .header("X-User-Email", email != null ? email : "")
                    .header("X-User-Role", role != null ? role : "USER")
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate()
                    .request(mutatedRequest)
                    .build();

            return chain.filter(mutatedExchange);

        } catch (Exception e) {
            System.err.println("Gateway: Token validation error: " + e.getMessage());
            return unauthorizedResponse(exchange, "Invalid or expired token: " + e.getMessage());
        }
    }

    private String extractFromPayload(String payload, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = payload.indexOf(searchKey);
        if (startIndex == -1) {
            // Пробуем другой формат (без кавычек для чисел)
            searchKey = "\"" + key + "\":";
            startIndex = payload.indexOf(searchKey);
            if (startIndex == -1) return null;
        }

        startIndex += searchKey.length();
        if (startIndex >= payload.length()) return null;

        char firstChar = payload.charAt(startIndex);

        if (firstChar == '"') {
            // Строковое значение
            startIndex++;
            int endIndex = payload.indexOf("\"", startIndex);
            if (endIndex == -1) return null;
            return payload.substring(startIndex, endIndex);
        } else {
            // Числовое значение
            int endIndex = startIndex;
            while (endIndex < payload.length() &&
                    (Character.isDigit(payload.charAt(endIndex)) || payload.charAt(endIndex) == '-')) {
                endIndex++;
            }
            if (endIndex == startIndex) return null;
            return payload.substring(startIndex, endIndex);
        }
    }

    private Long extractLongFromPayload(String payload, String key) {
        String value = extractFromPayload(payload, key);
        if (value == null) return null;
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isPublicEndpoint(String path) {
        return PUBLIC_ENDPOINTS.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        String body = String.format("{\"error\": \"Unauthorized\", \"message\": \"%s\"}", message);
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes()))
        );
    }

    @Override
    public int getOrder() {
        return -100;
    }
}