package com.devsenior.sillon.ia;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Formato Claude: respaldo cuando el primer proveedor falla. */
@Component
@Order(2)
public class ProveedorClaude implements ProveedorIa {

    private final PropiedadesIa propiedades;
    private final RestClient cliente;

    public ProveedorClaude(PropiedadesIa propiedades) {
        this.propiedades = propiedades;
        this.cliente = FabricaHttpIa.crear(propiedades.getTiempoMaximoSegundos());
    }

    @Override
    public String nombre() {
        return "claude";
    }

    @Override
    public RespuestaIa generar(String instrucciones, String mensajeUsuario) {
        PropiedadesIa.Proveedor config = propiedades.getClaude();
        if (config.getLlave() == null || config.getLlave().isBlank()) {
            throw new ErrorProveedorIa("El respaldo de Claude no tiene llave configurada", true);
        }

        Map<String, Object> peticion = Map.of(
                "model", config.getModelo(),
                "max_tokens", 1024,
                "system", instrucciones,
                "messages", List.of(Map.of("role", "user", "content", mensajeUsuario)));

        long inicio = System.nanoTime();
        Map<String, Object> cuerpo;
        try {
            cuerpo = cliente.post()
                    .uri(config.getUrl())
                    .header("x-api-key", config.getLlave())
                    .header("anthropic-version", "2023-06-01")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(peticion)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
        } catch (RuntimeException e) {
            throw ClasificadorErrores.clasificar(nombre(), e);
        }
        long ms = (System.nanoTime() - inicio) / 1_000_000;

        Object texto = Navegador.en(cuerpo, "content", 0, "text");
        if (!(texto instanceof String contenido) || contenido.isBlank()) {
            throw new ErrorProveedorIa("Claude no devolvió texto en la respuesta", false);
        }
        int entrada = Navegador.entero(Navegador.en(cuerpo, "usage", "input_tokens"));
        int salida = Navegador.entero(Navegador.en(cuerpo, "usage", "output_tokens"));
        double costo = Navegador.costo(entrada, salida, config.getPrecioEntradaMillon(),
                config.getPrecioSalidaMillon());
        return new RespuestaIa(contenido, nombre(), config.getModelo(), entrada, salida, costo, ms);
    }
}