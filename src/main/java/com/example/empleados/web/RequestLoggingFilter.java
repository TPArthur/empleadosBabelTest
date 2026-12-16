package com.example.empleados.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * - Asigna un ID de correlacion (X-Correlation-ID) y lo pone en el MDC y en la respuesta.
 * - Registra la peticion, sus headers (con los sensibles enmascarados) y la respuesta con su duracion.
 * Se ejecuta antes que Spring Security, asi tambien quedan registrados los 401 y 403.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    public static final String CORRELATION_HEADER = "X-Correlation-ID";
    public static final String MDC_KEY = "correlationId";

    private static final Pattern ID_VALIDO = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final Set<String> SENSIBLES = Set.of("authorization", "cookie", "set-cookie", "x-api-key");

    private final boolean registrarHeaders;

    public RequestLoggingFilter(@Value("${app.logging.headers.enabled:true}") boolean registrarHeaders) {
        this.registrarHeaders = registrarHeaders;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Los health checks de Kubernetes o Docker llenarian el log
        return request.getRequestURI().startsWith("/actuator/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String correlationId = obtenerCorrelationId(request);
        MDC.put(MDC_KEY, correlationId);
        response.setHeader(CORRELATION_HEADER, correlationId);

        long inicio = System.nanoTime();
        try {
            String query = request.getQueryString() == null ? "" : "?" + limpiar(request.getQueryString());
            log.info("--> {} {}{}", request.getMethod(), request.getRequestURI(), query);
            if (registrarHeaders) {
                log.info("Headers: {}", headers(request));
            }
            chain.doFilter(request, response);
        } finally {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            log.info("<-- {} {} {} ({} ms)", response.getStatus(), request.getMethod(), request.getRequestURI(), ms);
            MDC.remove(MDC_KEY);
        }
    }

    private String obtenerCorrelationId(HttpServletRequest request) {
        String recibido = request.getHeader(CORRELATION_HEADER);
        // Solo se acepta un valor simple: evita inyeccion de saltos de linea en los logs
        if (recibido != null && ID_VALIDO.matcher(recibido).matches()) {
            return recibido;
        }
        return UUID.randomUUID().toString();
    }

    private String headers(HttpServletRequest request) {
        return Collections.list(request.getHeaderNames()).stream()
                .map(nombre -> nombre + "=" + (SENSIBLES.contains(nombre.toLowerCase())
                        ? "****" : limpiar(request.getHeader(nombre))))
                .collect(Collectors.joining(", ", "{", "}"));
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.replaceAll("[\\r\\n]", " ");
    }
}
