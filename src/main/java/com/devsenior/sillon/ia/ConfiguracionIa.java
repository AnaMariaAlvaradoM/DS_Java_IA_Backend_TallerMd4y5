package com.devsenior.sillon.ia;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(IaProperties.class)
public class ConfiguracionIa {

    private static final long TIEMPO_POR_DEFECTO_MS = 20_000L;

    @Bean
    public RestClient restClientIa(IaProperties propiedades) {
        long tiempoMs = propiedades.tiempoMaximoMs() > 0
                ? propiedades.tiempoMaximoMs()
                : TIEMPO_POR_DEFECTO_MS;
        Duration tiempo = Duration.ofMillis(tiempoMs);

        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(tiempo);
        fabrica.setReadTimeout(tiempo);

        return RestClient.builder()
                .requestFactory(fabrica)
                .build();
    }

    @Bean
    public ProveedorIa proveedorPrincipal(IaProperties propiedades, RestClient restClientIa,
                                          ObjectMapper objectMapper) {
        return new ProveedorOpenAi(restClientIa, propiedades, objectMapper);
    }

    @Bean
    public ProveedorIa proveedorRespaldo(IaProperties propiedades, RestClient restClientIa,
                                         ObjectMapper objectMapper) {
        return new ProveedorClaude(restClientIa, propiedades, objectMapper);
    }

    @Bean
    public AsistenteIa asistenteIa(@Qualifier("proveedorPrincipal") ProveedorIa proveedorPrincipal,
                                   @Qualifier("proveedorRespaldo") ProveedorIa proveedorRespaldo) {
        return new AsistenteIa(proveedorPrincipal, proveedorRespaldo);
    }
}
