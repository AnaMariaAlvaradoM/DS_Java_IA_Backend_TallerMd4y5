package com.devsenior.sillon.compartido.excepciones;


// Corresponde a código 401
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
