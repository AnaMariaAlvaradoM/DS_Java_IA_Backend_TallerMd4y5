package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

public class ErrorPasarelaException extends ExcepcionDominio {

    public ErrorPasarelaException(String mensaje) {
        super(HttpStatus.BAD_GATEWAY, mensaje);
    }

    public ErrorPasarelaException(String mensaje, Throwable causa) {
        super(HttpStatus.BAD_GATEWAY, mensaje, causa);
    }
}
