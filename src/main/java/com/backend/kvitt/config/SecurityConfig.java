package com.backend.kvitt.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/v3/api-docs",        // Whitelists base openapi spec file
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/webjars/**",          // Whitelists static UI dependencies
                                "/api/receipts/**",     // Whitelists GET, POST, and /ocr receipt paths
                                "/api/receipts",        // Whitelists base GET receipts endpoint
                                "/api/users/**"         // Whitelists users endpoint
                        ).permitAll()
                        .anyRequest().authenticated()
                );
        return http.build();
    }
}
