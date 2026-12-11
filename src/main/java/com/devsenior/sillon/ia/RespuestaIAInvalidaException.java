package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepciones.PasarelaException;

public class RespuestaIAInvalidaException
        extends PasarelaException {

    public RespuestaIAInvalidaException(
            String proveedor,
            String textoRecibido) {

        super("La IA (" + proveedor + ") respondió un valor no válido");
    }
}
