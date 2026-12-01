package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 404 cuando el recurso no existe o pertenece a otro salón.
 */
public class RecursoNoEncontradoException extends SillonException {

    public RecursoNoEncontradoException(String mensaje) {
        super(HttpStatus.NOT_FOUND, mensaje);
    }
}
