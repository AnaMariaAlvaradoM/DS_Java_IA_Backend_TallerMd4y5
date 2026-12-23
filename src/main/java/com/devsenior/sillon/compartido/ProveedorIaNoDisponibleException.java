package com.devsenior.sillon.compartido;

public class ProveedorIaNoDisponibleException extends RuntimeException {
    public ProveedorIaNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
