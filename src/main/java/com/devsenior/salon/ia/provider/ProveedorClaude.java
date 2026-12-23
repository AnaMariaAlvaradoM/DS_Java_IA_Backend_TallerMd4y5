package com.devsenior.salon.ia.provider;

import java.util.List;

import com.devsenior.salon.ia.config.ConfiguracionIa;
import com.devsenior.salon.ia.config.FabricaRestClientIa;
import com.devsenior.salon.ia.model.FacturaIa;
import com.devsenior.salon.ia.model.RespuestaIa;
import com.fasterxml.jackson.annotation.JsonProperty;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProveedorClaude
        implements ProveedorIa {

    private static final String VERSION_ANTHROPIC =
            "2023-06-01";

    private static final int MAX_TOKENS =
            1024;

    private final ConfiguracionIa.Proveedor configuracion;
    private final RestClient restClient;

    public ProveedorClaude(
            ConfiguracionIa configuracionIa,
            FabricaRestClientIa fabricaRestClientIa) {

        this.configuracion =
                configuracionIa.getClaude();

        this.restClient =
                fabricaRestClientIa.crear(
                        configuracion.getUrl());
    }

    @Override
    public String nombre() {

        String nombre =
                configuracion.getNombre();

        return nombre == null || nombre.isBlank()
                ? "Claude"
                : nombre;
    }

    @Override
    public RespuestaIa responder(
            String instrucciones,
            String mensaje) {

        validarConfiguracion();
        validarEntrada(
                instrucciones,
                mensaje);

        SolicitudClaude solicitud =
                new SolicitudClaude(
                        configuracion.getModelo(),
                        MAX_TOKENS,
                        instrucciones,
                        List.of(
                                new MensajeClaude(
                                        "user",
                                        mensaje)));

        long inicio =
                System.nanoTime();

        RespuestaClaude respuesta =
                restClient
                        .post()
                        .uri("/v1/messages")
                        .header(
                                "x-api-key",
                                configuracion.getLlave())
                        .header(
                                "anthropic-version",
                                VERSION_ANTHROPIC)
                        .body(solicitud)
                        .retrieve()
                        .body(RespuestaClaude.class);

        long milisegundos =
                (System.nanoTime() - inicio)
                        / 1_000_000;

        if (respuesta == null) {
            throw new IllegalStateException(
                    nombre()
                            + " respondió sin contenido");
        }

        String contenido =
                extraerContenido(respuesta);

        UsoClaude uso =
                respuesta.usage() == null
                        ? new UsoClaude(0, 0)
                        : respuesta.usage();

        FacturaIa factura =
                crearFactura(
                        uso,
                        milisegundos);

        return new RespuestaIa(
                contenido,
                factura);
    }

    private void validarConfiguracion() {

        if (configuracion == null) {
            throw new IllegalStateException(
                    "No existe configuración para Claude");
        }

        if (configuracion.getUrl() == null
                || configuracion.getUrl().isBlank()) {

            throw new IllegalStateException(
                    "La URL de Claude no está configurada");
        }

        if (configuracion.getLlave() == null
                || configuracion.getLlave().isBlank()
                || "sin-configurar".equals(
                configuracion.getLlave())) {

            throw new IllegalStateException(
                    "La llave de Claude no está configurada");
        }

        if (configuracion.getModelo() == null
                || configuracion.getModelo().isBlank()) {

            throw new IllegalStateException(
                    "El modelo de Claude no está configurado");
        }
    }

    private void validarEntrada(
            String instrucciones,
            String mensaje) {

        if (instrucciones == null
                || instrucciones.isBlank()) {

            throw new IllegalArgumentException(
                    "Las instrucciones para Claude son obligatorias");
        }

        if (mensaje == null
                || mensaje.isBlank()) {

            throw new IllegalArgumentException(
                    "El mensaje para Claude es obligatorio");
        }
    }

    private String extraerContenido(
            RespuestaClaude respuesta) {

        if (respuesta.content() == null
                || respuesta.content().isEmpty()) {

            throw new IllegalStateException(
                    nombre()
                            + " respondió sin bloques de contenido");
        }

        return respuesta.content()
                .stream()
                .filter(bloque ->
                        bloque != null
                                && "text".equals(
                                bloque.type()))
                .map(BloqueContenido::text)
                .filter(texto ->
                        texto != null
                                && !texto.isBlank())
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                nombre()
                                        + " respondió sin texto"));
    }

    private FacturaIa crearFactura(
            UsoClaude uso,
            long milisegundos) {

        int tokensEntrada =
                uso.inputTokens() == null
                        ? 0
                        : uso.inputTokens();

        int tokensSalida =
                uso.outputTokens() == null
                        ? 0
                        : uso.outputTokens();

        double costoEntrada =
                calcularCosto(
                        tokensEntrada,
                        configuracion
                                .getCostoEntradaPorMillon());

        double costoSalida =
                calcularCosto(
                        tokensSalida,
                        configuracion
                                .getCostoSalidaPorMillon());

        return new FacturaIa(
                nombre(),
                configuracion.getModelo(),
                tokensEntrada,
                tokensSalida,
                costoEntrada + costoSalida,
                milisegundos);
    }

    private double calcularCosto(
            int tokens,
            Double costoPorMillon) {

        if (costoPorMillon == null
                || costoPorMillon <= 0) {

            return 0.0;
        }

        return tokens
                * costoPorMillon
                / 1_000_000.0;
    }

    private record SolicitudClaude(
            String model,

            @JsonProperty("max_tokens")
            Integer maxTokens,

            String system,

            List<MensajeClaude> messages) {
    }

    private record MensajeClaude(
            String role,
            String content) {
    }

    private record RespuestaClaude(
            String id,
            String model,
            List<BloqueContenido> content,
            UsoClaude usage) {
    }

    private record BloqueContenido(
            String type,
            String text) {
    }

    private record UsoClaude(
            @JsonProperty("input_tokens")
            Integer inputTokens,

            @JsonProperty("output_tokens")
            Integer outputTokens) {
    }
}