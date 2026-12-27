package com.devsenior.sillon.ia;

/** Un proveedor de IA no pudo responder. No sale de este paquete: el asistente prueba con el siguiente. */
class ProveedorIaException extends RuntimeException {

    ProveedorIaException(String mensaje) {
        super(mensaje);
    }
}
