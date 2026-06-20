package com.easycommerce.payment.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    @ConditionalOnProperty(prefix = "payment.security", name = "enabled", havingValue = "false", matchIfMissing = true)
    SecurityWebFilterChain openSecurityWebFilterChain(ServerHttpSecurity http, PaymentSecurityProperties properties) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(Customizer.withDefaults())
            .authorizeExchange((exchanges) -> {
                String[] publicPaths = properties.getPublicPaths();
                if (publicPaths.length > 0) {
                    exchanges.pathMatchers(publicPaths).permitAll();
                }
                exchanges.anyExchange().permitAll();
            })
            .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "payment.security", name = "enabled", havingValue = "true")
    SecurityWebFilterChain jwtSecurityWebFilterChain(ServerHttpSecurity http, PaymentSecurityProperties properties) {
        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(Customizer.withDefaults())
            .authorizeExchange((exchanges) -> {
                String[] publicPaths = properties.getPublicPaths();
                if (publicPaths.length > 0) {
                    exchanges.pathMatchers(publicPaths).permitAll();
                }
                exchanges.anyExchange().authenticated();
            })
            .oauth2ResourceServer((oauth2) -> oauth2.jwt(Customizer.withDefaults()))
            .build();
    }
}

