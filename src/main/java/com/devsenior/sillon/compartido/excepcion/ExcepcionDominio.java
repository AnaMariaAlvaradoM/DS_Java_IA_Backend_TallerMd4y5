package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

public abstract class ExcepcionDominio extends RuntimeException {

    private final HttpStatus estado;

    protected ExcepcionDominio(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    protected ExcepcionDominio(HttpStatus estado, String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}
