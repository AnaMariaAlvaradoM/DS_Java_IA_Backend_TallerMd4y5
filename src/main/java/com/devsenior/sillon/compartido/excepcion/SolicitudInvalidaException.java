package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 400 para datos de entrada o firmas inválidas.
 */
public class SolicitudInvalidaException extends SillonException {

    public SolicitudInvalidaException(String mensaje) {
        super(HttpStatus.BAD_REQUEST, mensaje);
    }
}
