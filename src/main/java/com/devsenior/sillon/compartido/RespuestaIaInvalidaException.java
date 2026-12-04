package com.devsenior.sillon.compartido;

public class RespuestaIaInvalidaException extends SillonException {

    public RespuestaIaInvalidaException(String mensaje) {
        super(502, mensaje);
    }
}
