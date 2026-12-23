package com.devsenior.sillon.ia.excepcion;

import com.devsenior.sillon.compartido.excepcion.ExcepcionDominio;
import org.springframework.http.HttpStatus;

public class RespuestaIaInvalidaException extends ExcepcionDominio {

    public RespuestaIaInvalidaException(String mensaje) {
        super(HttpStatus.BAD_GATEWAY, mensaje);
    }
}
