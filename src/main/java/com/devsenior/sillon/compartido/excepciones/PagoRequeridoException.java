package com.devsenior.sillon.compartido.excepciones;


// Corresponde a código 402
public class PagoRequeridoException extends RuntimeException{
    public PagoRequeridoException(String mensaje) {
        super(mensaje);
    }
}
