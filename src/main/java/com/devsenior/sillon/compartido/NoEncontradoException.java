package com.devsenior.sillon.compartido;

/** El dato no existe o pertenece a otro salón (404). */
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
