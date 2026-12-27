package com.devsenior.sillon.ia;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.IaNoDisponibleException;

/** Pide la respuesta al proveedor principal y, si falla, al de respaldo. No se usa dentro de una transacción. */
@Service
public class AsistenteIa {

    private static final Logger log = LoggerFactory.getLogger(AsistenteIa.class);

    private final List<ProveedorIa> proveedores;

    /** Spring entrega los proveedores en el orden de su anotación Order. */
    public AsistenteIa(List<ProveedorIa> proveedores) {
        this.proveedores = proveedores;
    }

    public RespuestaIa responder(SolicitudIa solicitud) {
        for (ProveedorIa proveedor : proveedores) {
            try {
                return proveedor.generar(solicitud);
            } catch (ProveedorIaException ex) {
                log.error("Falló el proveedor de IA {}: {}", proveedor.nombre(), ex.getMessage());
            }
        }
        throw new IaNoDisponibleException("La IA no está disponible en este momento. Intente más tarde");
    }
}
