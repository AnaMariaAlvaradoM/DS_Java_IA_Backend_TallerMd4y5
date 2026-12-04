package com.devsenior.sillon.ia;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AsistenteIATest {

    private ProveedorIA openai;
    private ProveedorIA claude;
    private AsistenteIA asistenteIA;

    private static final String INSTRUCCIONES =
            "Generar una respuesta JSON";

    private static final String MENSAJE =
            "Mensaje de prueba";

    @BeforeEach
    void setUp() {

        openai = mock(ProveedorIA.class);
        claude = mock(ProveedorIA.class);

        asistenteIA = new AsistenteIA(
                List.of(openai, claude)
        );
    }

    @Test
    void debeUtilizarProveedorPrincipal() {

        RespuestaIA esperada = crearRespuesta("openai");

        when(openai.completar(INSTRUCCIONES, MENSAJE))
                .thenReturn(esperada);

        RespuestaIA resultado = asistenteIA.completar(
                INSTRUCCIONES,
                MENSAJE
        );

        assertEquals(esperada, resultado);

        verifyNoInteractions(claude);
    }

    @Test
    void debeUtilizarRespaldoAnteErrorTemporal() {

        when(openai.completar(INSTRUCCIONES, MENSAJE))
                .thenThrow(new ProveedorIAException(
                        "openai",
                        "Tiempo agotado",
                        false
                ));

        RespuestaIA esperada = crearRespuesta("claude");

        when(claude.completar(INSTRUCCIONES, MENSAJE))
                .thenReturn(esperada);

        RespuestaIA resultado = asistenteIA.completar(
                INSTRUCCIONES,
                MENSAJE
        );

        assertEquals(esperada, resultado);

        verify(claude).completar(INSTRUCCIONES, MENSAJE);
    }

    @Test
    void debeUtilizarRespaldoAnteErrorDeConfiguracion() {

        when(openai.completar(INSTRUCCIONES, MENSAJE))
                .thenThrow(new ProveedorIAException(
                        "openai",
                        "Credenciales inválidas",
                        true
                ));

        RespuestaIA esperada = crearRespuesta("claude");

        when(claude.completar(INSTRUCCIONES, MENSAJE))
                .thenReturn(esperada);

        assertEquals(
                esperada,
                asistenteIA.completar(INSTRUCCIONES, MENSAJE)
        );
    }

    @Test
    void debeLanzarExcepcionCuandoTodosLosProveedoresFallan() {

        when(openai.completar(INSTRUCCIONES, MENSAJE))
                .thenThrow(new ProveedorIAException(
                        "openai",
                        "Servicio no disponible",
                        false
                ));

        when(claude.completar(INSTRUCCIONES, MENSAJE))
                .thenThrow(new ProveedorIAException(
                        "claude",
                        "Credenciales inválidas",
                        true
                ));

        assertThrows(
                IaNoDisponibleException.class,
                () -> asistenteIA.completar(
                        INSTRUCCIONES,
                        MENSAJE
                )
        );

        verify(openai).completar(INSTRUCCIONES, MENSAJE);
        verify(claude).completar(INSTRUCCIONES, MENSAJE);
    }

    @Test
    void noDebeActivarFallbackCuandoElTextoEsInvalido() {

        RespuestaIA respuesta = new RespuestaIA(
                "Texto sin JSON",
                "openai",
                "modelo-prueba",
                100,
                50,
                new BigDecimal("0.000100"),
                200
        );

        when(openai.completar(INSTRUCCIONES, MENSAJE))
                .thenReturn(respuesta);

        assertEquals(
                respuesta,
                asistenteIA.completar(INSTRUCCIONES, MENSAJE)
        );

        verifyNoInteractions(claude);
    }

    private RespuestaIA crearRespuesta(String proveedor) {

        return new RespuestaIA(
                "{\"mensaje\":\"Respuesta de prueba\"}",
                proveedor,
                "modelo-prueba",
                100,
                50,
                new BigDecimal("0.000100"),
                200
        );
    }
}
