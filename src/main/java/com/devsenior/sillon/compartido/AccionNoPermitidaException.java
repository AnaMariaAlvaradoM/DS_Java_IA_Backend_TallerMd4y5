package com.devsenior.sillon.compartido;

public class AccionNoPermitidaException extends SillonException {

    public AccionNoPermitidaException(String mensaje) {
        super(403, mensaje);
    }
}