package com.devsenior.salon.ia.config;

import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FabricaRestClientIa {

    private final ConfiguracionIa configuracionIa;

    public FabricaRestClientIa(
            ConfiguracionIa configuracionIa) {

        this.configuracionIa = configuracionIa;
    }

    public RestClient crear(
            String urlBase) {

        if (urlBase == null
                || urlBase.isBlank()) {

            throw new IllegalArgumentException(
                    "La URL del proveedor de IA es obligatoria");
        }

        int timeoutSegundos =
                configuracionIa.getTimeoutSegundos() == null
                        ? 30
                        : configuracionIa.getTimeoutSegundos();

        Duration timeout =
                Duration.ofSeconds(timeoutSegundos);

        HttpClient httpClient =
                HttpClient.newBuilder()
                        .connectTimeout(timeout)
                        .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(timeout);

        return RestClient.builder()
                .baseUrl(urlBase)
                .requestFactory(requestFactory)
                .build();
    }
}