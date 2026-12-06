package com.devsenior.sillon.compartido;

/**
 * 403: el rol no puede hacer esa acción.
 */
public class AccionNoPermitidaException extends RuntimeException {

    public AccionNoPermitidaException(String mensaje) {
        super(mensaje);
    }

    public AccionNoPermitidaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
