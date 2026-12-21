package com.devsenior.sillon.ia;

import com.devsenior.sillon.compartido.excepcion.ServicioNoDisponibleException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Orquestador de llamadas de IA con fallback secuencial entre proveedores configurados.
 * No ejecuta transacciones de base de datos para no retener conexiones durante esperas de red.
 */
@Service
public class MotorIaService {

    private static final Logger log = LoggerFactory.getLogger(MotorIaService.class);

    private final List<ProveedorIa> proveedores;
    private final int maxTokensPorDefecto;

    public MotorIaService(ProveedorOpenAi proveedorOpenAi, ProveedorClaude proveedorClaude, IaProperties properties) {
        this.proveedores = Stream.of(proveedorOpenAi, proveedorClaude)
                .filter(Objects::nonNull)
                .toList();
        this.maxTokensPorDefecto = properties.getMaxTokens();
    }

    static MotorIaService crearParaPruebas(List<ProveedorIa> proveedores, int maxTokens) {
        IaProperties properties = new IaProperties();
        properties.setMaxTokens(maxTokens);
        return new MotorIaService(null, null, properties) {
            @Override
            List<ProveedorIa> obtenerProveedores() {
                return proveedores;
            }
        };
    }

    List<ProveedorIa> obtenerProveedores() {
        return proveedores;
    }

    public RespuestaIa generar(String promptSistema, String mensajeUsuario) {
        return generar(promptSistema, mensajeUsuario, maxTokensPorDefecto);
    }

    public RespuestaIa generar(String promptSistema, String mensajeUsuario, int maxTokens) {
        for (ProveedorIa proveedor : obtenerProveedores()) {
            if (!proveedor.estaDisponible()) {
                log.error("El proveedor de IA {} no está disponible o carece de configuración válida", proveedor.nombre());
                continue;
            }
            try {
                RespuestaIa respuesta = proveedor.generar(promptSistema, mensajeUsuario, maxTokens);
                if (respuesta != null && respuesta.contenido() != null && !respuesta.contenido().isBlank()) {
                    return respuesta;
                }
                log.warn("El proveedor de IA {} devolvió una respuesta vacía", proveedor.nombre());
            } catch (RuntimeException ex) {
                log.warn("Fallo al invocar el proveedor de IA {}: {}", proveedor.nombre(), ex.getMessage());
            }
        }

        log.error("Ningún proveedor de IA logró responder la solicitud");
        throw new ServicioNoDisponibleException("Ningún proveedor de IA está disponible en este momento");
    }
}
