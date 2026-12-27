package com.devsenior.sillon.compartido;

/** El usuario no puede hacer esta acción (403). */
public class AccionNoPermitidaException extends RuntimeException {

    public AccionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
