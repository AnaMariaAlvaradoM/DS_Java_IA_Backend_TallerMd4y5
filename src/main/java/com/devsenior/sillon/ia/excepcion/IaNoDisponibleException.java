package com.devsenior.sillon.ia.excepcion;

import com.devsenior.sillon.compartido.excepcion.ExcepcionDominio;
import org.springframework.http.HttpStatus;

public class IaNoDisponibleException extends ExcepcionDominio {

    public IaNoDisponibleException(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
