package com.devsenior.sillon.ia;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

public final class ClasificadorErrores {

    private ClasificadorErrores() {
    }

    /** 400, 401, 403 y 404 son de configuración; 429, 5xx y los cortes de red son temporales. */
    public static ErrorProveedorIa clasificar(String proveedor, RuntimeException e) {
        if (e instanceof RestClientResponseException http) {
            int codigo = http.getStatusCode().value();
            boolean configuracion = codigo == 400 || codigo == 401 || codigo == 403 || codigo == 404;
            return new ErrorProveedorIa(proveedor + " respondió HTTP " + codigo, configuracion);
        }
        if (e instanceof ResourceAccessException) {
            return new ErrorProveedorIa(proveedor + " no respondió a tiempo o no se pudo conectar", false);
        }
        return new ErrorProveedorIa(proveedor + " devolvió algo que no se pudo leer: " + e.getClass().getSimpleName(),
                false);
    }
}
