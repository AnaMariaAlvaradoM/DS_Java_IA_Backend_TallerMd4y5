package com.devsenior.sillon.ia;

/**
 * Contrato común para los proveedores de generación de texto por IA.
 */
public interface ProveedorIa {

    String nombre();

    boolean estaDisponible();

    RespuestaIa generar(String promptSistema, String mensajeUsuario, int maxTokens);
}
