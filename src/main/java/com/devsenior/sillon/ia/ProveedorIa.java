package com.devsenior.sillon.ia;

public interface ProveedorIa {

    String nombre();

    /** Lanza ProveedorIaException si no puede responder. */
    RespuestaIa generar(SolicitudIa solicitud);
}
