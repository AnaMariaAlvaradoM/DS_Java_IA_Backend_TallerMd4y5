package com.devsenior.sillon.compartido;

public abstract class SillonException extends RuntimeException {

    private final int codigo;

    protected SillonException(int codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public int getCodigo() {
        return codigo;
    }
}