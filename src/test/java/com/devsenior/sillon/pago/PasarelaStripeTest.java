package com.devsenior.sillon.pago;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.PasarelaException;
import com.sun.net.httpserver.HttpServer;

/** Usa un servidor local en lugar de Stripe: así se revisa qué se envía sin llamar a nadie. */
class PasarelaStripeTest {

    private HttpServer servidor;
    private PasarelaStripe pasarela;
    private volatile String recibido;
    private volatile int codigo = 200;
    private volatile String respuesta =
            "{\"id\":\"cs_test_1\",\"object\":\"checkout.session\",\"url\":\"https://checkout.stripe.com/c/1\"}";

    @BeforeEach
    void encender() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/v1/checkout/sessions", intercambio -> {
            recibido = URLDecoder.decode(new String(intercambio.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8), StandardCharsets.UTF_8);
            byte[] cuerpo = respuesta.getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(codigo, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        servidor.start();
        StripePropiedades propiedades = new StripePropiedades(
                "http://localhost:" + servidor.getAddress().getPort(), "clave-de-prueba", "secreto-de-prueba",
                "precio-pro", "precio-creditos");
        pasarela = new PasarelaStripe(new StripeConfig().stripeClient(propiedades), propiedades,
                "https://sillon.test");
    }

    @AfterEach
    void apagar() {
        servidor.stop(0);
    }

    @Test
    void laSuscripcionUsaElPrecioProYLlevaLaMetadataTambienEnLaSuscripcion() {
        SesionPagoRespuesta sesion = pasarela.crearSesion(TipoCompra.SUSCRIPCION_PRO, 7L, "camilo@navaja.co");

        assertThat(sesion).isEqualTo(new SesionPagoRespuesta(TipoCompra.SUSCRIPCION_PRO, "cs_test_1",
                "https://checkout.stripe.com/c/1"));
        assertThat(recibido.split("&")).contains("mode=subscription", "line_items[0][price]=precio-pro",
                "line_items[0][quantity]=1", "customer_email=camilo@navaja.co", "client_reference_id=7",
                "metadata[salonId]=7", "metadata[tipo]=SUSCRIPCION_PRO",
                "subscription_data[metadata][salonId]=7", "subscription_data[metadata][tipo]=SUSCRIPCION_PRO",
                "success_url=https://sillon.test/api/pagos/resultado?estado=exito",
                "cancel_url=https://sillon.test/api/pagos/resultado?estado=cancelado");
    }

    @Test
    void elPaqueteEsUnPagoUnicoConSuPropioPrecio() {
        pasarela.crearSesion(TipoCompra.PAQUETE_CREDITOS, 7L, "camilo@navaja.co");

        assertThat(recibido.split("&")).contains("mode=payment", "line_items[0][price]=precio-creditos",
                "metadata[tipo]=PAQUETE_CREDITOS");
        assertThat(recibido).doesNotContain("subscription_data");
    }

    @Test
    void siStripeFallaNoSeMuestraElDetalle() {
        codigo = 400;
        respuesta = "{\"error\":{\"type\":\"invalid_request_error\",\"message\":\"detalle interno\"}}";

        assertThatThrownBy(() -> pasarela.crearSesion(TipoCompra.PAQUETE_CREDITOS, 7L, "camilo@navaja.co"))
                .isInstanceOf(PasarelaException.class)
                .hasMessageNotContaining("detalle interno");
    }
}
