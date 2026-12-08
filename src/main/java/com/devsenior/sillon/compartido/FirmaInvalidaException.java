package com.devsenior.sillon.compartido;

public class FirmaInvalidaException extends SillonException {

    public FirmaInvalidaException(String mensaje) {
        super(400, mensaje);
    }
}