package com.devsenior.sillon.compartido;

/**
 * 502: Stripe respondió algo que no se pudo usar.
 */
public class PasarelaException extends RuntimeException {

    public PasarelaException(String mensaje) {
        super(mensaje);
    }

    public PasarelaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
