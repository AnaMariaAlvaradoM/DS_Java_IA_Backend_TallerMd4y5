package com.devsenior.sillon.compartido;

/** Un servicio externo respondió algo que no se pudo usar (502). */
public class PasarelaException extends RuntimeException {

    public PasarelaException(String mensaje) {
        super(mensaje);
    }
}
