package com.devsenior.sillon.compartido;

public class ErrorPasarelaException extends SillonException {

    public ErrorPasarelaException(String mensaje) {
        super(502, mensaje);
    }
}