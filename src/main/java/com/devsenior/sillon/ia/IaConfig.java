package com.devsenior.sillon.ia;

import java.net.http.HttpClient;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(IaPropiedades.class)
public class IaConfig {

    /** Cliente HTTP con tiempo máximo: una IA lenta no puede dejar esperando a nadie sin fin. */
    @Bean
    public RestClient clienteIa(IaPropiedades propiedades) {
        HttpClient http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(propiedades.tiempoConexion())
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(propiedades.tiempoRespuesta());
        return RestClient.builder().requestFactory(fabrica).build();
    }
}
