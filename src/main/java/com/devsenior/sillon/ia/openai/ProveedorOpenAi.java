package com.devsenior.sillon.ia.openai;

import com.devsenior.sillon.ia.FabricaHttp;
import com.devsenior.sillon.ia.IaProperties;
import com.devsenior.sillon.ia.ProveedorIA;
import com.devsenior.sillon.ia.ProveedorIAException;
import com.devsenior.sillon.ia.RespuestaIA;

import java.util.List;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
@Order(1)
@EnableConfigurationProperties(IaProperties.class)
public class ProveedorOpenAi implements ProveedorIA {

    private final IaProperties.Proveedor config;
    private final int maxTokens;
    private final RestClient restClient;

    public ProveedorOpenAi(
            RestClient.Builder builder,
            IaProperties propiedades) {

        this.config = propiedades.openai();
        this.maxTokens = propiedades.maxTokens();

        this.restClient = builder
                .baseUrl(config.url())
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + config.llave()
                )
                .requestFactory(
                        FabricaHttp.conTimeout(
                                propiedades.timeoutSegundos()
                        )
                )
                .requestInterceptor((request, body, execution) -> {

                    System.out.println(
                            "IA - Host: " + request.getURI().getHost()
                    );

                    System.out.println(
                            "IA - Ruta: " + request.getURI().getPath()
                    );

                    System.out.println(
                            "IA - Modelo: " + config.modelo()
                    );

                    return execution.execute(request, body);
                })
                .build();
    }

    @Override
    public String nombre() {
        return "openai";
    }

    @Override
    public RespuestaIA completar(
            String instrucciones,
            String mensaje) {

        OpenAiFormato.Peticion peticion =
                new OpenAiFormato.Peticion(
                        config.modelo(),
                        List.of(
                                new OpenAiFormato.Mensaje(
                                        "system",
                                        instrucciones
                                ),
                                new OpenAiFormato.Mensaje(
                                        "user",
                                        mensaje
                                )
                        ),
                        maxTokens,
                        0.0
                );

        return ejecutar(peticion);
    }

    private RespuestaIA ejecutar(
            OpenAiFormato.Peticion peticion) {

        long inicio = System.currentTimeMillis();

        OpenAiFormato.Respuesta respuesta = enviar(peticion);

        long milisegundos =
                System.currentTimeMillis() - inicio;

        String texto = extraerTexto(respuesta);

        int tokensEntrada = respuesta.usage() == null
                ? 0
                : respuesta.usage().promptTokens();

        int tokensSalida = respuesta.usage() == null
                ? 0
                : respuesta.usage().completionTokens();

        return new RespuestaIA(
                texto,
                nombre(),
                config.modelo(),
                tokensEntrada,
                tokensSalida,
                config.calcularCosto(
                        tokensEntrada,
                        tokensSalida
                ),
                milisegundos
        );
    }

    private OpenAiFormato.Respuesta enviar(
            OpenAiFormato.Peticion peticion) {

        try {

            return restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(peticion)
                    .retrieve()
                    .body(OpenAiFormato.Respuesta.class);

        } catch (RestClientResponseException ex) {

            throw ProveedorIAException.desdeEstadoHttp(
                    nombre(),
                    ex.getStatusCode().value()
            );

        } catch (ResourceAccessException ex) {

            throw new ProveedorIAException(
                    nombre(),
                    "Sin conexión o tiempo agotado",
                    false
            );

        } catch (RestClientException ex) {

            throw new ProveedorIAException(
                    nombre(),
                    "No fue posible interpretar la respuesta HTTP",
                    false
            );
        }
    }

    private String extraerTexto(
            OpenAiFormato.Respuesta respuesta) {

        if (respuesta == null
                || respuesta.choices() == null
                || respuesta.choices().isEmpty()) {

            throw new ProveedorIAException(
                    nombre(),
                    "Respuesta sin opciones",
                    false
            );
        }

        OpenAiFormato.Opcion opcion =
                respuesta.choices().get(0);

        if (opcion == null || opcion.message() == null) {

            throw new ProveedorIAException(
                    nombre(),
                    "Respuesta sin mensaje",
                    false
            );
        }

        String texto = opcion.message().content();

        return texto == null ? "" : texto.strip();
    }
}