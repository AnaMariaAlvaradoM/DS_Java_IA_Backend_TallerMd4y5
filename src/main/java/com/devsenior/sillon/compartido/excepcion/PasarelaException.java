package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 502 cuando una pasarela externa o proveedor de IA responde datos inutilizables.
 */
public class PasarelaException extends SillonException {

    public PasarelaException(String mensaje) {
        super(HttpStatus.BAD_GATEWAY, mensaje);
    }
}
