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
                .route("auth-service", r -> r
                        .path("/api/auth/**")
                        .uri("lb://auth-service"))

                // Application Service — loan/claim CRUD
                .route("application-service", r -> r
                        .path("/api/applications/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://application-service"))

                // AI Service — risk narratives, summarization, RAG
                .route("ai-service", r -> r
                        .path("/api/ai/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://ai-service"))

                // Document Service — file upload and retrieval
                .route("document-service", r -> r
                        .path("/api/documents/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://document-service"))

                .build();
    }
}
