package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Excepción base para errores de negocio y pasarela asociados a un estado HTTP.
 */
public abstract class SillonException extends RuntimeException {

    private final HttpStatus estado;

    protected SillonException(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
