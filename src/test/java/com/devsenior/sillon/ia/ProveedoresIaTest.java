package com.devsenior.sillon.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Usa un servidor local en lugar de Gemini y Claude: así se revisa qué se envía sin llamar a nadie. */
class ProveedoresIaTest {

    private static final String LLAVE = "llave-de-prueba";
    private static final SolicitudIa SOLICITUD = new SolicitudIa("Nuestras instrucciones", List.of(
            new MensajeIa(RolMensaje.CLIENTE, "¿Cuánto cuesta?"), new MensajeIa(RolMensaje.ASISTENTE, "$35.000"),
            new MensajeIa(RolMensaje.CLIENTE, "Gracias")));

    private HttpServer servidor;
    private volatile String ruta;
    private volatile Headers cabeceras;
    private volatile JsonNode recibido;
    private volatile int codigo = 200;
    private volatile String respuesta;
    private volatile long demora;

    @BeforeEach
    void encender() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", intercambio -> {
            ruta = intercambio.getRequestURI().getPath();
            cabeceras = intercambio.getRequestHeaders();
            recibido = JsonMapper.shared().readTree(intercambio.getRequestBody().readAllBytes());
            try {
                Thread.sleep(demora);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().set("Content-Type", "application/json");
            intercambio.sendResponseHeaders(codigo, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        servidor.start();
    }

    @AfterEach
    void apagar() {
        servidor.stop(0);
    }

    @Test
    void geminiUsaElFormatoOpenAiYEntregaLaFactura() {
        respuesta = """
                {"choices":[{"message":{"role":"assistant","content":"Con gusto"}}],
                "usage":{"prompt_tokens":1000,"completion_tokens":200}}""";

        RespuestaIa resultado = gemini(LLAVE).generar(SOLICITUD);

        assertThat(resultado.texto()).isEqualTo("Con gusto");
        assertThat(ruta).isEqualTo("/v1/chat/completions");
        assertThat(cabeceras.getFirst("Authorization")).isEqualTo("Bearer " + LLAVE);
        assertThat(recibido.get("model").asString()).isEqualTo("modelo-openai");
        assertThat(recibido.get("messages").valueStream().map(m -> m.get("role").asString()))
                .containsExactly("system", "user", "assistant", "user");
        assertThat(recibido.get("messages").get(0).get("content").asString()).isEqualTo("Nuestras instrucciones");
        Factura factura = resultado.factura();
        assertThat(factura.proveedor()).isEqualTo("gemini");
        assertThat(factura.modelo()).isEqualTo("modelo-openai");
        assertThat(factura.tokensEntrada()).isEqualTo(1000);
        assertThat(factura.tokensSalida()).isEqualTo(200);
        assertThat(factura.costoEstimadoUsd()).isEqualByComparingTo("0.0008");
        assertThat(factura.milisegundos()).isNotNegative();
    }

    @Test
    void aGeminiSeLePideResponderSiempreEnJson() {
        respuesta = """
                {"choices":[{"message":{"role":"assistant","content":"{}"}}]}""";

        gemini(LLAVE).generar(SOLICITUD);

        assertThat(recibido.path("response_format").path("type").asString("")).isEqualTo("json_object");
    }

    @Test
    void claudeUsaSuFormatoYSoloLeeLosBloquesDeTexto() {
        respuesta = """
                {"content":[{"type":"thinking","thinking":"razonando"},{"type":"text","text":"Con gusto"}],
                "usage":{"input_tokens":1000,"output_tokens":200}}""";

        RespuestaIa resultado = claude(LLAVE).generar(SOLICITUD);

        assertThat(resultado.texto()).isEqualTo("Con gusto");
        assertThat(ruta).isEqualTo("/v1/messages");
        assertThat(cabeceras.getFirst("x-api-key")).isEqualTo(LLAVE);
        assertThat(cabeceras.getFirst("anthropic-version")).isNotBlank();
        assertThat(recibido.get("system").asString()).isEqualTo("Nuestras instrucciones");
        assertThat(recibido.get("max_tokens").asInt()).isPositive();
        assertThat(recibido.get("messages").size()).isEqualTo(3);
        assertThat(resultado.factura().proveedor()).isEqualTo("claude");
        assertThat(resultado.factura().tokensEntrada()).isEqualTo(1000);
    }

    @Test
    void sinLlaveNoSeLlamaAlProveedor() {
        assertThatThrownBy(() -> gemini("sin-configurar").generar(SOLICITUD))
                .isInstanceOf(ProveedorIaException.class).hasMessageContaining("falta la llave");
        assertThatThrownBy(() -> claude("").generar(SOLICITUD)).isInstanceOf(ProveedorIaException.class);
        assertThat(ruta).isNull();
    }

    @Test
    void unErrorDelProveedorNoMuestraSuDetalle() {
        codigo = 401;
        respuesta = "{\"error\":\"detalle con " + LLAVE + "\"}";

        assertThatThrownBy(() -> gemini(LLAVE).generar(SOLICITUD))
                .isInstanceOf(ProveedorIaException.class)
                .hasMessageContaining("401")
                .hasMessageNotContaining(LLAVE);
    }

    @Test
    void unaRespuestaConOtraFormaCuentaComoFalla() {
        respuesta = "{\"otra\":\"cosa\"}";
        assertThatThrownBy(() -> gemini(LLAVE).generar(SOLICITUD)).isInstanceOf(ProveedorIaException.class);
        assertThatThrownBy(() -> claude(LLAVE).generar(SOLICITUD)).isInstanceOf(ProveedorIaException.class);

        respuesta = "esto no es json";
        assertThatThrownBy(() -> gemini(LLAVE).generar(SOLICITUD)).isInstanceOf(ProveedorIaException.class);
    }

    @Test
    void siElProveedorTardaDemasiadoSeAbandona() {
        demora = 2000;
        respuesta = "{}";

        assertThatThrownBy(() -> gemini(LLAVE).generar(SOLICITUD))
                .isInstanceOf(ProveedorIaException.class).hasMessageContaining("no respondió");
    }

    private ProveedorIa gemini(String llave) {
        IaPropiedades propiedades = propiedades(llave);
        return new ProveedorOpenAi(cliente(propiedades), propiedades);
    }

    private ProveedorIa claude(String llave) {
        IaPropiedades propiedades = propiedades(llave);
        return new ProveedorClaude(cliente(propiedades), propiedades);
    }

    private static RestClient cliente(IaPropiedades propiedades) {
        return new IaConfig().clienteIa(propiedades);
    }

    private IaPropiedades propiedades(String llave) {
        String url = "http://localhost:" + servidor.getAddress().getPort() + "/v1/";
        BigDecimal entrada = new BigDecimal("0.30");
        BigDecimal salida = new BigDecimal("2.50");
        return new IaPropiedades(Duration.ofSeconds(1), Duration.ofMillis(700),
                new IaPropiedades.Proveedor(url, llave, "modelo-openai", entrada, salida),
                new IaPropiedades.Proveedor(url, llave, "modelo-claude", entrada, salida));
    }
}
