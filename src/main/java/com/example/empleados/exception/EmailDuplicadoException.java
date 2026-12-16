package com.example.empleados.exception;

/** Se mapea a HTTP 409. */
public class EmailDuplicadoException extends RuntimeException {
    public EmailDuplicadoException(String email) {
        super("Ya existe un empleado con el email " + email);
    }
}
