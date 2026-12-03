package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.IaNoDisponibleException;
import com.devsenior.sillon.ia.excepcion.ProveedorIAException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

@Component
public class AsistenteIA {

    private static final Logger log = LoggerFactory.getLogger(AsistenteIA.class);

    private final List<ProveedorIA> proveedores;

    public AsistenteIA(List<ProveedorIA> proveedores) {
        this.proveedores = proveedores;
    }

    public RespuestaIA completar(String instrucciones, String mensaje) {
        return ejecutarConRespaldo(proveedor -> proveedor.completar(instrucciones, mensaje));
    }

    public RespuestaIA completarConArchivo(
            String instrucciones,
            String mensaje,
            byte[] archivo,
            String tipoArchivo
    ) {
        return ejecutarConRespaldo(
                proveedor -> proveedor.completarConArchivo(instrucciones, mensaje, archivo, tipoArchivo)
        );
    }

    private RespuestaIA ejecutarConRespaldo(Function<ProveedorIA, RespuestaIA> invocacion) {
        if (proveedores == null || proveedores.isEmpty()) {
            throw new IaNoDisponibleException("No hay proveedores de IA configurados");
        }

        for (ProveedorIA proveedor : proveedores) {
            try {
                return invocacion.apply(proveedor);
            } catch (ProveedorIAException ex) {
                if (ex.isErrorDeConfiguracion()) {
                    log.error("Error de configuración en proveedor {}: {}", proveedor.nombre(), ex.getMessage());
                } else {
                    log.warn("Fallo temporal en proveedor {}: {}", proveedor.nombre(), ex.getMessage());
                }
            } catch (Exception ex) {
                log.warn("Error inesperado en proveedor {}: {}", proveedor.nombre(), ex.getMessage());
            }
        }

        throw new IaNoDisponibleException("Todos los proveedores de IA fallaron");
    }
}
