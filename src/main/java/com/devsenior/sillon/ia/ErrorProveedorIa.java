package com.devsenior.sillon.ia;

/** Fallo de un proveedor. configuracion=true: llave o URL mal puestas (ERROR). false: temporal (WARN). */
public class ErrorProveedorIa extends RuntimeException {

    private final boolean configuracion;

    public ErrorProveedorIa(String mensaje, boolean configuracion) {
        super(mensaje);
        this.configuracion = configuracion;
    }

    public boolean esConfiguracion() {
        return configuracion;
    }
}