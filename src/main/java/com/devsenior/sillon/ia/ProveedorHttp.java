package com.devsenior.sillon.ia;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import tools.jackson.databind.JsonNode;

/** Lo que tienen en común los proveedores: revisar la llave, llamar por HTTP y calcular la factura. */
abstract class ProveedorHttp implements ProveedorIa {

    private final RestClient clienteIa;
    private final IaPropiedades.Proveedor configuracion;

    ProveedorHttp(RestClient clienteIa, IaPropiedades.Proveedor configuracion) {
        this.clienteIa = clienteIa;
        this.configuracion = configuracion;
    }

    /** Ruta del servicio, que se agrega a la dirección de la configuración. */
    abstract String ruta();

    abstract void ponerLlave(HttpHeaders cabeceras, String llave);

    abstract Map<String, Object> cuerpo(String modelo, SolicitudIa solicitud);

    /** Devuelve null si la respuesta no tiene la forma esperada. */
    abstract Contenido leer(JsonNode respuesta);

    record Contenido(String texto, int tokensEntrada, int tokensSalida) {
    }

    @Override
    public RespuestaIa generar(SolicitudIa solicitud) {
        if (!configuracion.tieneLlave()) {
            throw new ProveedorIaException("error de configuración: falta la llave");
        }
        long inicio = System.nanoTime();
        JsonNode respuesta = llamar(solicitud);
        long milisegundos = Duration.ofNanos(System.nanoTime() - inicio).toMillis();
        Contenido contenido = respuesta == null ? null : leer(respuesta);
        if (contenido == null) {
            throw new ProveedorIaException("respondió con un formato desconocido");
        }
        return new RespuestaIa(contenido.texto(), Factura.de(nombre(), configuracion, contenido.tokensEntrada(),
                contenido.tokensSalida(), milisegundos));
    }

    /** Los errores se resumen en un código: el detalle podría repetir la llave o lo que escribió el cliente. */
    private JsonNode llamar(SolicitudIa solicitud) {
        try {
            return clienteIa.post()
                    .uri(configuracion.url().replaceAll("/+$", "") + ruta())
                    .headers(cabeceras -> ponerLlave(cabeceras, configuracion.llave()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(cuerpo(configuracion.modelo(), solicitud))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            throw new ProveedorIaException("respondió HTTP " + ex.getStatusCode().value());
        } catch (RestClientException ex) {
            throw new ProveedorIaException("no respondió: " + ex.getMostSpecificCause().getClass().getSimpleName());
        }
    }

    static List<Map<String, String>> mensajes(SolicitudIa solicitud) {
        return solicitud.mensajes().stream()
                .map(mensaje -> Map.of("role", mensaje.rol().nombreApi(), "content", mensaje.texto()))
                .toList();
    }
}
