package com.devsenior.sillon.compartido;

/** El correo o la contraseña no son correctos (401). */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
