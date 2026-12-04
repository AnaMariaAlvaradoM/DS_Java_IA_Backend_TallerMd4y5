package com.devsenior.sillon.compartido.excepciones;

// Corresponde a 409

public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
