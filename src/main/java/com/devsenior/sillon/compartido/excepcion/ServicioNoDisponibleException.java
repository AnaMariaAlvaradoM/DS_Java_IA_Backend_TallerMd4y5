package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 503 cuando ningún proveedor de IA está disponible para atender la solicitud.
 */
public class ServicioNoDisponibleException extends SillonException {

    public ServicioNoDisponibleException(String mensaje) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
