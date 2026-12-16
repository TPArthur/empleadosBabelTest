package com.example.empleados.exception;

/** Se mapea a HTTP 400. */
public class ParametroInvalidoException extends RuntimeException {
    public ParametroInvalidoException(String mensaje) {
        super(mensaje);
    }
}
