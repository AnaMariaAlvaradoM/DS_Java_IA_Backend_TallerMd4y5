package com.devsenior.sillon.compartido;

public class NoEncontradoException extends SillonException {

    public NoEncontradoException(String mensaje) {
        super(404, mensaje);
    }
}