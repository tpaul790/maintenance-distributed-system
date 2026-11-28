package com.maintenance.utility.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.maintenance.utility.security.JwtAuthenticationFilter;
import com.maintenance.utility.security.JwtValidator;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import java.io.IOException;
import java.util.Map;

@Configuration
public class SecurityConfig {

    private final AppProperties props;
    private final ObjectMapper json;

    public SecurityConfig(AppProperties props, ObjectMapper json) {
        this.props = props;
        this.json = json;
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtValidator validator) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health/**", "/api/utilities/health").permitAll()
                        .requestMatchers("/api/utilities/**").authenticated()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                writeJson(res, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Missing or invalid JWT"))
                        .accessDeniedHandler((req, res, ex) ->
                                writeJson(res, HttpServletResponse.SC_FORBIDDEN, "Forbidden", "Access denied")))
                .addFilterBefore(new JwtAuthenticationFilter(validator, props), AnonymousAuthenticationFilter.class);
        return http.build();
    }

    private void writeJson(HttpServletResponse res, int status, String error, String message) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(res.getOutputStream(), Map.of("status", status, "error", error, "message", message));
    }
}
