package com.devsenior.sillon.compartido;

/** La firma del webhook falta o es falsa (400). */
public class FirmaInvalidaException extends RuntimeException {

    public FirmaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
