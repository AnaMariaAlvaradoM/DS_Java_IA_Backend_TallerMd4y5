package com.devsenior.sillon.compartido;

public class PagoRequeridoException extends SillonException {

    public PagoRequeridoException(String mensaje) {
        super(402, mensaje);
    }
}