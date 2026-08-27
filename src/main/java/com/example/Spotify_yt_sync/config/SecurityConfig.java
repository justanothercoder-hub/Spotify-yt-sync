package com.example.Spotify_yt_sync.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Custom client service that stores tokens keyed by registrationId only,
     * ignoring the principalName. This solves the dual-OAuth problem where
     * logging in with a second provider changes the principal and makes
     * the first provider's token unreachable.
     */
    @Bean
    public OAuth2AuthorizedClientService authorizedClientService() {
        return new DualProviderClientService();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/error", "/auth/status", "/auth/error").permitAll()
                .requestMatchers("/api/**").authenticated()
                .anyRequest().authenticated()
            )
            .oauth2Login(oauth2 -> oauth2
                .defaultSuccessUrl("/auth/status", true)
                .failureHandler(oAuthFailureHandler())
            )
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"));

        return http.build();
    }

    /**
     * Custom failure handler that shows the actual OAuth error message
     * instead of the generic "Invalid credentials" page.
     */
    @Bean
    public AuthenticationFailureHandler oAuthFailureHandler() {
        return (HttpServletRequest request, HttpServletResponse response,
                AuthenticationException exception) -> {
            String message = exception.getMessage() != null ? exception.getMessage() : "Unknown OAuth error";
            String errorMsg = URLEncoder.encode(message, StandardCharsets.UTF_8);
            response.sendRedirect("/auth/error?message=" + errorMsg);
        };
    }
}
