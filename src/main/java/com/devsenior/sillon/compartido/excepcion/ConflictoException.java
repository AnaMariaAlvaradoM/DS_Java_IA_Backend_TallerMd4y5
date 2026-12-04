package com.devsenior.sillon.compartido.excepcion;

import org.springframework.http.HttpStatus;

/**
 * Error 409 cuando la operación entra en conflicto con una regla de negocio.
 */
public class ConflictoException extends SillonException {

    public ConflictoException(String mensaje) {
        super(HttpStatus.CONFLICT, mensaje);
    }
}
