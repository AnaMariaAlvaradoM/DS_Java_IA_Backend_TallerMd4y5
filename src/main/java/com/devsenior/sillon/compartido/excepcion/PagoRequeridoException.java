package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 402 cuando se supera el límite del plan o se agotan los créditos de IA.
 */
public class PagoRequeridoException extends SillonException {

    public PagoRequeridoException(String mensaje) {
        super(HttpStatus.PAYMENT_REQUIRED, mensaje);
    }
}
