package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.ProveedorIAException;

public interface ProveedorIA {
    String nombre();

    RespuestaIA completar(String instrucciones, String mensaje);

    default RespuestaIA completarConArchivo(
            String instrucciones,
            String mensaje,
            byte[] archivo,
            String tipoArchivo
    ) {
        throw new ProveedorIAException(nombre(), "no soporta archivos adjuntos", true);
    }
}
