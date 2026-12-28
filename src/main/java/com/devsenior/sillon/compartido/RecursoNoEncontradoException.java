package com.devsenior.sillon.compartido;

import org.springframework.http.HttpStatus;

public class RecursoNoEncontradoException extends ExcepcionNegocio {
    public RecursoNoEncontradoException(String mensaje) {
        super(HttpStatus.NOT_FOUND, mensaje);
    }
}