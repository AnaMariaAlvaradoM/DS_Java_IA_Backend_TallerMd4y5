package com.devsenior.sillon.compartido;

/** Ningún proveedor de IA respondió (503). */
public class IaNoDisponibleException extends RuntimeException {

    public IaNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
