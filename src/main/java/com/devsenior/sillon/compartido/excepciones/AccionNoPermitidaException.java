package com.devsenior.sillon.compartido.excepciones;


// Corresponde al código 403
public class AccionNoPermitidaException extends RuntimeException {

    public AccionNoPermitidaException(String mensaje) {
        super(mensaje);
    }

}