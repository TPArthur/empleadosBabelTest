package com.example.empleados.dto;

import com.example.empleados.model.Empleado;

import java.math.BigDecimal;
import java.time.LocalDate;

public record EmpleadoResponse(
        Long id,
        String nombre,
        String apellido,
        String email,
        String departamento,
        BigDecimal salario,
        LocalDate fechaIngreso) {

    public static EmpleadoResponse from(Empleado e) {
        return new EmpleadoResponse(e.getId(), e.getNombre(), e.getApellido(), e.getEmail(),
                e.getDepartamento(), e.getSalario(), e.getFechaIngreso());
    }
}
