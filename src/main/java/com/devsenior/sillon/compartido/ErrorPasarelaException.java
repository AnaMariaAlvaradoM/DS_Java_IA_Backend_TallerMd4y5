package com.devsenior.sillon.compartido;

public class ErrorPasarelaException extends RuntimeException {
    public ErrorPasarelaException(String mensaje) {
        super(mensaje);
    }

    public ErrorPasarelaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
