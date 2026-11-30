package com.devsenior.sillon.compartido.excepciones;

// Corresponde a 404
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }

}
