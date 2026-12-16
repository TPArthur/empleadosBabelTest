package com.example.empleados.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "Datos para crear o actualizar un empleado")
public record EmpleadoRequest(

        @Schema(example = "Laura")
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 50, message = "El nombre no puede superar 50 caracteres")
        String nombre,

        @Schema(example = "Mora")
        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 50, message = "El apellido no puede superar 50 caracteres")
        String apellido,

        @Schema(example = "laura.mora@empresa.com")
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 100, message = "El email no puede superar 100 caracteres")
        String email,

        @Schema(example = "TI")
        @NotBlank(message = "El departamento es obligatorio")
        @Size(max = 50, message = "El departamento no puede superar 50 caracteres")
        String departamento,

        @Schema(example = "4500.00")
        @NotNull(message = "El salario es obligatorio")
        @Positive(message = "El salario debe ser mayor que cero")
        @Digits(integer = 10, fraction = 2, message = "El salario admite hasta 10 enteros y 2 decimales")
        BigDecimal salario,

        @Schema(example = "2024-03-01")
        @NotNull(message = "La fecha de ingreso es obligatoria")
        @PastOrPresent(message = "La fecha de ingreso no puede ser futura")
        LocalDate fechaIngreso) {
}
