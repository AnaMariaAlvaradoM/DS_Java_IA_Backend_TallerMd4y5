package com.devsenior.sillon.ia;

import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.IaNoDisponibleException;
import com.devsenior.sillon.ia.excepcion.ProveedorIAException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AsistenteIATest {

    @Test
    @DisplayName("completar_primerProveedorExitoso_retornaRespuestaSinInvocarSegundo")
    void completar_primerProveedorExitoso_retornaRespuestaSinInvocarSegundo() {
        RespuestaIA respuestaEsperada = new RespuestaIA(
                "Hola", "openai", "gemini-2.5-flash-lite", 15, 2, BigDecimal.ZERO, 100L
        );
        ProveedorStub p1 = new ProveedorStub("openai", respuestaEsperada);
        ProveedorStub p2 = new ProveedorStub("claude", new RespuestaIA("Respaldo", "claude", "modelo", 10, 1, BigDecimal.ZERO, 50L));

        AsistenteIA asistenteIA = new AsistenteIA(List.of(p1, p2));
        RespuestaIA respuesta = asistenteIA.completar("instrucciones", "mensaje");

        assertNotNull(respuesta);
        assertEquals("Hola", respuesta.texto());
        assertEquals("openai", respuesta.proveedor());
        assertEquals(1, p1.getLlamadas());
        assertEquals(0, p2.getLlamadas());
    }

    @Test
    @DisplayName("completar_primerProveedorFallaConfiguracion_intentaSegundoConExito")
    void completar_primerProveedorFallaConfiguracion_intentaSegundoConExito() {
        ProveedorStub p1 = new ProveedorStub("openai", ProveedorIAException.desdeEstadoHttp("openai", 401));
        RespuestaIA respuestaRespaldo = new RespuestaIA(
                "Respaldo OK", "claude", "claude-sonnet-4", 25, 2, BigDecimal.ZERO, 150L
        );
        ProveedorStub p2 = new ProveedorStub("claude", respuestaRespaldo);

        AsistenteIA asistenteIA = new AsistenteIA(List.of(p1, p2));
        RespuestaIA respuesta = asistenteIA.completar("instrucciones", "mensaje");

        assertNotNull(respuesta);
        assertEquals("Respaldo OK", respuesta.texto());
        assertEquals("claude", respuesta.proveedor());
        assertEquals(1, p1.getLlamadas());
        assertEquals(1, p2.getLlamadas());
    }

    @Test
    @DisplayName("completar_primerProveedorFallaTemporal_intentaSegundoConExito")
    void completar_primerProveedorFallaTemporal_intentaSegundoConExito() {
        ProveedorStub p1 = new ProveedorStub("openai", new ProveedorIAException("openai", "tiempo agotado", false));
        RespuestaIA respuestaRespaldo = new RespuestaIA(
                "Respaldo OK", "claude", "claude-sonnet-4", 25, 2, BigDecimal.ZERO, 150L
        );
        ProveedorStub p2 = new ProveedorStub("claude", respuestaRespaldo);

        AsistenteIA asistenteIA = new AsistenteIA(List.of(p1, p2));
        RespuestaIA respuesta = asistenteIA.completar("instrucciones", "mensaje");

        assertNotNull(respuesta);
        assertEquals("Respaldo OK", respuesta.texto());
        assertEquals("claude", respuesta.proveedor());
        assertEquals(1, p1.getLlamadas());
        assertEquals(1, p2.getLlamadas());
    }

    @Test
    @DisplayName("completar_todosProveedoresFallan_lanzaIaNoDisponibleException")
    void completar_todosProveedoresFallan_lanzaIaNoDisponibleException() {
        ProveedorStub p1 = new ProveedorStub("openai", ProveedorIAException.desdeEstadoHttp("openai", 401));
        ProveedorStub p2 = new ProveedorStub("claude", ProveedorIAException.desdeEstadoHttp("claude", 401));

        AsistenteIA asistenteIA = new AsistenteIA(List.of(p1, p2));

        assertThrows(
                IaNoDisponibleException.class,
                () -> asistenteIA.completar("instrucciones", "mensaje")
        );
        assertEquals(1, p1.getLlamadas());
        assertEquals(1, p2.getLlamadas());
    }

    @Test
    @DisplayName("completar_sinProveedores_lanzaIaNoDisponibleException")
    void completar_sinProveedores_lanzaIaNoDisponibleException() {
        AsistenteIA asistenteIA = new AsistenteIA(List.of());

        assertThrows(
                IaNoDisponibleException.class,
                () -> asistenteIA.completar("instrucciones", "mensaje")
        );
    }

    @Test
    @DisplayName("completarConArchivo_primerProveedorNoSoportaArchivos_usaSegundoProveedor")
    void completarConArchivo_primerProveedorNoSoportaArchivos_usaSegundoProveedor() {
        ProveedorStub sinSoporte = new ProveedorStub("claude", new RespuestaIA("texto", "claude", "modelo", 1, 1, BigDecimal.ZERO, 10L));
        RespuestaIA respuestaEsperada = new RespuestaIA("{\"ok\":true}", "openai", "gemini", 50, 20, BigDecimal.ZERO, 80L);
        ProveedorIA conSoporte = new ProveedorIA() {
            @Override
            public String nombre() {
                return "openai";
            }

            @Override
            public RespuestaIA completar(String instrucciones, String mensaje) {
                throw new UnsupportedOperationException();
            }

            @Override
            public RespuestaIA completarConArchivo(String instrucciones, String mensaje, byte[] archivo, String tipoArchivo) {
                return respuestaEsperada;
            }
        };

        AsistenteIA asistenteIA = new AsistenteIA(List.of(sinSoporte, conSoporte));
        RespuestaIA respuesta = asistenteIA.completarConArchivo("inst", "msg", new byte[]{1, 2, 3}, "image/png");

        assertNotNull(respuesta);
        assertEquals("openai", respuesta.proveedor());
        assertEquals("{\"ok\":true}", respuesta.texto());
    }

    private static class ProveedorStub implements ProveedorIA {
        private final String nombre;
        private final RespuestaIA respuesta;
        private final RuntimeException excepcion;
        private int llamadas = 0;

        ProveedorStub(String nombre, RespuestaIA respuesta) {
            this(nombre, respuesta, null);
        }

        ProveedorStub(String nombre, RuntimeException excepcion) {
            this(nombre, null, excepcion);
        }

        private ProveedorStub(String nombre, RespuestaIA respuesta, RuntimeException excepcion) {
            this.nombre = nombre;
            this.respuesta = respuesta;
            this.excepcion = excepcion;
        }

        @Override
        public String nombre() {
            return nombre;
        }

        @Override
        public RespuestaIA completar(String instrucciones, String mensaje) {
            llamadas++;
            if (excepcion != null) {
                throw excepcion;
            }
            return respuesta;
        }

        int getLlamadas() {
            return llamadas;
        }
    }
}
