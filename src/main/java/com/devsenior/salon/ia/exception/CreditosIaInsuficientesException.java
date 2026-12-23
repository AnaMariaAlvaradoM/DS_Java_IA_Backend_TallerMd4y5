package com.devsenior.salon.ia.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.PAYMENT_REQUIRED)
public class CreditosIaInsuficientesException
        extends RuntimeException {

    public CreditosIaInsuficientesException() {
        super("El salón no tiene créditos de IA disponibles");
    }
}