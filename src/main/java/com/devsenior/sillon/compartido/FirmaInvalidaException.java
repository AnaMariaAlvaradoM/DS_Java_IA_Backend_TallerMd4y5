package com.devsenior.sillon.compartido;

/**
 * 400: la firma del webhook de Stripe falta o no es válida.
 */
public class FirmaInvalidaException extends RuntimeException {

    public FirmaInvalidaException(String mensaje) {
        super(mensaje);
    }

    public FirmaInvalidaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
