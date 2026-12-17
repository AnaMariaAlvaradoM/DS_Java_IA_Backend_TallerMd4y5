package com.devsenior.sillon.compartido;

import org.springframework.http.HttpStatus;

public class AccionNoPermitidaException extends ExcepcionNegocio {
    public AccionNoPermitidaException(String mensaje) {
        super(HttpStatus.FORBIDDEN, mensaje);
    }
}