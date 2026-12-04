package com.devsenior.sillon.compartido;

/**
 * 400: un dato de la petición no es válido (fuera de las validaciones de los DTO).
 */
public class DatoInvalidoException extends RuntimeException {

    public DatoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
