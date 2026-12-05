package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

public class ReglaDeNegocioException extends ExcepcionDominio {

    public ReglaDeNegocioException(String mensaje) {
        super(HttpStatus.CONFLICT, mensaje);
    }
}
