package com.devsenior.sillon.ia;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.ServicioNoDisponibleException;

/** Prueba los proveedores en orden. Sin transacciones: la IA puede tardar. */
@Service
public class AsistenteIa {

    private static final Logger log = LoggerFactory.getLogger(AsistenteIa.class);

    private final List<ProveedorIa> proveedores;

    public AsistenteIa(List<ProveedorIa> proveedores) {
        this.proveedores = proveedores;
    }

    public RespuestaIa generar(String instrucciones, String mensajeUsuario) {
        for (ProveedorIa proveedor : proveedores) {
            try {
                return proveedor.generar(instrucciones, mensajeUsuario);
            } catch (ErrorProveedorIa e) {
                if (e.esConfiguracion()) {
                    log.error("Proveedor de IA '{}' mal configurado: {}", proveedor.nombre(), e.getMessage());
                } else {
                    log.warn("Proveedor de IA '{}' falló de forma temporal: {}", proveedor.nombre(),
                            e.getMessage());
                }
            }
        }
        throw new ServicioNoDisponibleException("Ningún proveedor de IA está disponible en este momento");
    }
}