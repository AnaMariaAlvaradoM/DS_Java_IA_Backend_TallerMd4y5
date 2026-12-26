package com.devsenior.sillon.compartido;

/** La petición choca con una regla de negocio (409). */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
