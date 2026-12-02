package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

public class ServicioNoDisponibleException extends ExcepcionDominio {

    public ServicioNoDisponibleException(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
