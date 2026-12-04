package com.devsenior.sillon.compartido;

public class CredencialesInvalidasException extends SillonException {

    public CredencialesInvalidasException(String mensaje) {
        super(401, mensaje);
    }
}