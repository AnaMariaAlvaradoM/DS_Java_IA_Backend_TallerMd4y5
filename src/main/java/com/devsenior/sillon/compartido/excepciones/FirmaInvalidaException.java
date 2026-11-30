package com.devsenior.sillon.compartido.excepciones;

// Corresponde a código 400
public class FirmaInvalidaException extends RuntimeException {

    public FirmaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
