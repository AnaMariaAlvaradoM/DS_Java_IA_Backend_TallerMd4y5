package com.devsenior.sillon.ia;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Formato OpenAI. Habla con Gemini, o con la IA simulada del calificador. */
@Component
@Order(1)
public class ProveedorOpenAi implements ProveedorIa {

    private final PropiedadesIa propiedades;
    private final RestClient cliente;

    public ProveedorOpenAi(PropiedadesIa propiedades) {
        this.propiedades = propiedades;
        this.cliente = FabricaHttpIa.crear(propiedades.getTiempoMaximoSegundos());
    }

    @Override
    public String nombre() {
        return "gemini";
    }

    @Override
    public RespuestaIa generar(String instrucciones, String mensajeUsuario) {
        PropiedadesIa.Proveedor config = propiedades.getOpenai();
        String llave = propiedades.getGeminiLlave();
        if (config.getUrl() == null || config.getUrl().isBlank() || llave == null || llave.isBlank()) {
            throw new ErrorProveedorIa("Falta la URL o la llave de Gemini", true);
        }

        Map<String, Object> peticion = Map.of(
                "model", config.getModelo(),
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", instrucciones),
                        Map.of("role", "user", "content", mensajeUsuario)));

        long inicio = System.nanoTime();
        Map<String, Object> cuerpo;
        try {
            cuerpo = cliente.post()
                    .uri(config.getUrl())
                    .header("Authorization", "Bearer " + llave)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(peticion)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
        } catch (RuntimeException e) {
            throw ClasificadorErrores.clasificar(nombre(), e);
        }
        long ms = (System.nanoTime() - inicio) / 1_000_000;

        Object texto = Navegador.en(cuerpo, "choices", 0, "message", "content");
        if (!(texto instanceof String contenido) || contenido.isBlank()) {
            throw new ErrorProveedorIa("Gemini no devolvió texto en la respuesta", false);
        }
        int entrada = Navegador.entero(Navegador.en(cuerpo, "usage", "prompt_tokens"));
        int salida = Navegador.entero(Navegador.en(cuerpo, "usage", "completion_tokens"));
        double costo = Navegador.costo(entrada, salida, config.getPrecioEntradaMillon(),
                config.getPrecioSalidaMillon());
        return new RespuestaIa(contenido, nombre(), config.getModelo(), entrada, salida, costo, ms);
    }
}