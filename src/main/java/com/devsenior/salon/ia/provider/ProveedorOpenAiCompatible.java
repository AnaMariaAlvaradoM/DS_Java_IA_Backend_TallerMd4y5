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
public class ProveedorOpenAiCompatible
        implements ProveedorIa {

    private final ConfiguracionIa.Proveedor configuracion;
    private final RestClient restClient;

    public ProveedorOpenAiCompatible(
            ConfiguracionIa configuracionIa,
            FabricaRestClientIa fabricaRestClientIa) {

        this.configuracion =
                configuracionIa.getOpenai();

        this.restClient =
                fabricaRestClientIa.crear(
                        configuracion.getUrl());
    }

    @Override
    public String nombre() {

        String nombre =
                configuracion.getNombre();

        return nombre == null || nombre.isBlank()
                ? "OpenAICompatible"
                : nombre;
    }

    @Override
    public RespuestaIa responder(
            String instrucciones,
            String mensaje) {

        validarConfiguracion();
        validarEntrada(instrucciones, mensaje);

        SolicitudChat solicitud =
                new SolicitudChat(
                        configuracion.getModelo(),
                        List.of(
                                new MensajeChat(
                                        "system",
                                        instrucciones),
                                new MensajeChat(
                                        "user",
                                        mensaje)),
                        "low",
                        2000);
        long inicio =
                System.nanoTime();

        RespuestaChat respuesta =
                restClient
                        .post()
                        .uri("/chat/completions")
                        .headers(headers ->
                                headers.setBearerAuth(
                                        configuracion.getLlave()))
                        .body(solicitud)
                        .retrieve()
                        .body(RespuestaChat.class);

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

        UsoTokens uso =
                respuesta.usage() == null
                        ? new UsoTokens(0, 0)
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
                    "No existe configuración para el proveedor OpenAI");
        }

        if (configuracion.getUrl() == null
                || configuracion.getUrl().isBlank()) {

            throw new IllegalStateException(
                    "La URL del proveedor de IA no está configurada");
        }

        if (configuracion.getLlave() == null
                || configuracion.getLlave().isBlank()
                || "sin-configurar".equals(
                configuracion.getLlave())) {

            throw new IllegalStateException(
                    "La llave del proveedor "
                            + nombre()
                            + " no está configurada");
        }

        if (configuracion.getModelo() == null
                || configuracion.getModelo().isBlank()) {

            throw new IllegalStateException(
                    "El modelo del proveedor "
                            + nombre()
                            + " no está configurado");
        }
    }

    private void validarEntrada(
            String instrucciones,
            String mensaje) {

        if (instrucciones == null
                || instrucciones.isBlank()) {

            throw new IllegalArgumentException(
                    "Las instrucciones para la IA son obligatorias");
        }

        if (mensaje == null
                || mensaje.isBlank()) {

            throw new IllegalArgumentException(
                    "El mensaje para la IA es obligatorio");
        }
    }

    private String extraerContenido(
            RespuestaChat respuesta) {

        if (respuesta.choices() == null
                || respuesta.choices().isEmpty()) {

            throw new IllegalStateException(
                    nombre()
                            + " respondió sin opciones");
        }

        OpcionChat opcion =
                respuesta.choices().getFirst();

        if (opcion == null
                || opcion.message() == null
                || opcion.message().content() == null
                || opcion.message().content().isBlank()) {

            throw new IllegalStateException(
                    nombre()
                            + " respondió sin texto");
        }

        return opcion.message().content();
    }

    private FacturaIa crearFactura(
            UsoTokens uso,
            long milisegundos) {

        int tokensEntrada =
                uso.promptTokens() == null
                        ? 0
                        : uso.promptTokens();

        int tokensSalida =
                uso.completionTokens() == null
                        ? 0
                        : uso.completionTokens();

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

    private record SolicitudChat(
            String model,

            List<MensajeChat> messages,

            @JsonProperty("reasoning_effort")
            String reasoningEffort,

            @JsonProperty("max_completion_tokens")
            Integer maxCompletionTokens
    ) {
    }

    private record MensajeChat(
            String role,
            String content) {
    }

    private record RespuestaChat(
            List<OpcionChat> choices,
            UsoTokens usage) {
    }

    private record OpcionChat(
            MensajeRespuesta message) {
    }

    private record MensajeRespuesta(
            String role,
            String content) {
    }

    private record UsoTokens(
            @JsonProperty("prompt_tokens")
            Integer promptTokens,

            @JsonProperty("completion_tokens")
            Integer completionTokens) {
    }
}