package com.devsenior.sillon.compartido.excepciones;

// Corresponde a 502
public class PasarelaException extends RuntimeException {
    public PasarelaException(String mensaje) {
        super(mensaje);
    }
}
