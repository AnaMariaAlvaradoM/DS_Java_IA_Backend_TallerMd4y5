package com.devsenior.sillon.compartido;

public class ReglaNegocioException extends SillonException {

    public ReglaNegocioException(String mensaje) {
        super(409, mensaje);
    }
}