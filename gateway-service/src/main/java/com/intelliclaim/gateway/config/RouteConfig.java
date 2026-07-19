package com.intelliclaim.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RouteConfig {

    @Bean
    public RouteLocator intelliClaimRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Auth Service — public endpoints (login, register, refresh)
                // NOTE: no stripPrefix so the auth controller's @RequestMapping("/api/auth") matches
                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        .filters(f -> f
                                .requestRateLimiter(config -> config
                                        .setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(userKeyResolver())))
                        .uri("lb://auth-service"))

                // Application Service — loan/claim CRUD
                .route("application-service", r -> r
                        .path("/api/applications/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .requestRateLimiter(config -> config
                                        .setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(userKeyResolver())))
                        .uri("lb://application-service"))

                // AI Service — risk narratives, summarization, RAG
                .route("ai-service", r -> r
                        .path("/api/ai/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .requestRateLimiter(config -> config
                                        .setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(userKeyResolver())))
                        .uri("lb://ai-service"))

                // Document Service — file upload and retrieval
                .route("document-service", r -> r
                        .path("/api/documents/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .requestRateLimiter(config -> config
                                        .setRateLimiter(redisRateLimiter())
                                        .setKeyResolver(userKeyResolver())))
                        .uri("lb://document-service"))

                .build();
    }

    /**
     * Redis-backed rate limiter.
     * Default configuration: 10 requests per second, burst of 20.
     * Actual values are overridden from config-repo/gateway-service.yml.
     */
    @Bean
    public org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter redisRateLimiter() {
        return new org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter(
                10,   // default replenishRate
                20,   // default burstCapacity
                1     // default requestedTokens
        );
    }

    /**
     * Key resolver that uses the remote client IP as the rate-limit key.
     * A more sophisticated version could extract the authenticated user ID
     * from the JWT after validation.
     */
    @Bean
    public org.springframework.cloud.gateway.filter.ratelimit.KeyResolver userKeyResolver() {
        return exchange -> {
            String clientIp = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    : "unknown";
            return reactor.core.publisher.Mono.just(clientIp);
        };
    }
}
