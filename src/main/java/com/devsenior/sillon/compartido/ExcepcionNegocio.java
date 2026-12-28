package com.devsenior.sillon.compartido;

import org.springframework.http.HttpStatus;

public class ExcepcionNegocio extends RuntimeException {

    private final HttpStatus estado;

    public ExcepcionNegocio(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}