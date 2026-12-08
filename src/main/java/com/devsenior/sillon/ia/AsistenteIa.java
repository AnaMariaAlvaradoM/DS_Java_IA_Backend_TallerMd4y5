package com.devsenior.sillon.ia;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;

public class AsistenteIa {

    private static final Logger log = LoggerFactory.getLogger(AsistenteIa.class);

    private final ProveedorIa proveedorPrincipal;
    private final ProveedorIa proveedorRespaldo;

    public AsistenteIa(ProveedorIa proveedorPrincipal, ProveedorIa proveedorRespaldo) {
        this.proveedorPrincipal = proveedorPrincipal;
        this.proveedorRespaldo = proveedorRespaldo;
    }

    public RespuestaProveedor responder(List<MensajeIa> mensajes) {
        try {
            return proveedorPrincipal.responder(mensajes);
        } catch (RuntimeException ex) {
            log.warn("El proveedor principal de IA falló: {}", ex.getMessage());
        }

        try {
            return proveedorRespaldo.responder(mensajes);
        } catch (RuntimeException ex) {
            log.error("El proveedor de respaldo de IA falló: {}", ex.getMessage());
        }

        throw new ServicioIaNoDisponibleException("Ningún proveedor de IA está disponible");
    }
}
