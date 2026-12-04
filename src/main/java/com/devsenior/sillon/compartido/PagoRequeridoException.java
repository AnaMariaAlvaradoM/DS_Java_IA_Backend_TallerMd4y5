package com.devsenior.sillon.compartido;

/**
 * 402: límite del plan GRATIS o salón sin créditos de IA.
 */
public class PagoRequeridoException extends RuntimeException {

    public PagoRequeridoException(String mensaje) {
        super(mensaje);
    }

    public PagoRequeridoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
