package com.devsenior.salon.ia.exception;

public class ProveedorIaNoDisponibleException
        extends RuntimeException {

    public ProveedorIaNoDisponibleException(
            String mensaje,
            Throwable causa) {

        super(mensaje, causa);
    }
}