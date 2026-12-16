package com.example.empleados;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional   // cada prueba revierte sus cambios
@WithMockUser(roles = "ADMIN")
class EmpleadoControllerTest {

    private static final String URL = "/api/v1/empleados";

    @Autowired
    MockMvc mvc;

    private static String json(String email) {
        return """
                {"nombre":"Laura","apellido":"Mora","email":"%s","departamento":"TI",
                 "salario":4500.00,"fechaIngreso":"2024-03-01"}""".formatted(email);
    }

    @Test
    void listaPaginada() throws Exception {
        mvc.perform(get(URL).param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.totalElements").value(8))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true));
    }

    @Test
    void filtraPorDepartamento() throws Exception {
        mvc.perform(get(URL).param("departamento", "ti"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void ordenInvalidoDevuelve400() throws Exception {
        mvc.perform(get(URL).param("sort", "password,asc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearDevuelve201ConLocation() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("laura.mora@empresa.com")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value("laura.mora@empresa.com"));
    }

    @Test
    void crearConDatosInvalidosDevuelve400() throws Exception {
        String invalido = """
                {"nombre":"","apellido":"X","email":"no-es-correo","departamento":"TI",
                 "salario":-5,"fechaIngreso":"2999-01-01"}""";
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(invalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.email").exists())
                .andExpect(jsonPath("$.errores.salario").exists())
                .andExpect(jsonPath("$.errores.fechaIngreso").exists());
    }

    @Test
    void emailDuplicadoDevuelve409() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("ana.garcia@empresa.com")))
                .andExpect(status().isConflict());
    }

    @Test
    void obtenerInexistenteDevuelve404() throws Exception {
        mvc.perform(get(URL + "/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void idNoNumericoDevuelve400() throws Exception {
        mvc.perform(get(URL + "/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void actualizarConSuPropioEmailDevuelve200() throws Exception {
        mvc.perform(put(URL + "/1").contentType(MediaType.APPLICATION_JSON).content(json("ana.garcia@empresa.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Laura"));
    }

    @Test
    void eliminarDevuelve204() throws Exception {
        mvc.perform(delete(URL + "/1")).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/1")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "USER")
    void usuarioPuedeLeerPeroNoCrear() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isOk());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("otro@empresa.com")))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void sinCredencialesDevuelve401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    void devuelveElCorrelationIdRecibido() throws Exception {
        mvc.perform(get(URL).header("X-Correlation-ID", "abc-123"))
                .andExpect(header().string("X-Correlation-ID", "abc-123"));
    }

    @Test
    @WithAnonymousUser
    void healthCheckEsPublico() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
