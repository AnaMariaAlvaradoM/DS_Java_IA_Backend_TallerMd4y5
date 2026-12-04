package com.devsenior.sillon.compartido.excepciones;


// Corresponde a código 503
public class ServicioNoDisponibleException extends RuntimeException{
    public ServicioNoDisponibleException (String mensaje) {
        super(mensaje);
    }
}
