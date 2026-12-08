package com.devsenior.sillon.compartido;

public class ServicioIaNoDisponibleException extends SillonException {

    public ServicioIaNoDisponibleException(String mensaje) {
        super(503, mensaje);
    }
}
