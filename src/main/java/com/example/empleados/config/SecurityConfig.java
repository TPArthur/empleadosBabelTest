package com.example.empleados.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // API sin estado con HTTP Basic: no hay sesion ni cookies, por eso CSRF se desactiva
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/empleados/**").hasAnyRole("USER", "ADMIN")
                .requestMatchers("/api/v1/empleados/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint()))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(entryPoint())
                .accessDeniedHandler(accessDeniedHandler()));
        return http.build();
    }

    @Bean
    UserDetailsService users(PasswordEncoder encoder,
                             @Value("${app.security.admin-password}") String adminPassword,
                             @Value("${app.security.user-password}") String userPassword) {
        return new InMemoryUserDetailsManager(
                User.withUsername("admin").password(encoder.encode(adminPassword)).roles("ADMIN").build(),
                User.withUsername("usuario").password(encoder.encode(userPassword)).roles("USER").build());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 401: errores de seguridad en el mismo formato JSON que el resto de la API
    private AuthenticationEntryPoint entryPoint() {
        return (request, response, ex) -> {
            response.setHeader("WWW-Authenticate", "Basic realm=\"empleados\"");
            escribir(response, HttpServletResponse.SC_UNAUTHORIZED, "No autenticado",
                    "Se requieren credenciales válidas");
        };
    }

    // 403
    private AccessDeniedHandler accessDeniedHandler() {
        return (request, response, ex) -> escribir(response, HttpServletResponse.SC_FORBIDDEN, "Prohibido",
                "No tienes permiso para esta operación");
    }

    private static void escribir(HttpServletResponse response, int status, String titulo, String detalle)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"title\":\"" + titulo + "\",\"status\":" + status
                + ",\"detail\":\"" + detalle + "\"}");
    }
}
