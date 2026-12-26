package com.devsenior.sillon.compartido;

/** Límite del plan GRATIS o salón sin créditos de IA (402). */
public class PagoRequeridoException extends RuntimeException {

    public PagoRequeridoException(String mensaje) {
        super(mensaje);
    }
}
