package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 403 cuando el rol del usuario no permite ejecutar la operación.
 */
public class AccesoDenegadoException extends SillonException {

    public AccesoDenegadoException(String mensaje) {
        super(HttpStatus.FORBIDDEN, mensaje);
    }
}
