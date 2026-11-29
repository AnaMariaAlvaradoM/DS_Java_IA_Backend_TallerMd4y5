package com.devsenior.sillon.ia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.IaNoDisponibleException;

class AsistenteIATest {

    @Test
    void usaElPrimerProveedorSinTocarElSegundo() {
        ProveedorIA primero = mock(ProveedorIA.class);
        ProveedorIA segundo = mock(ProveedorIA.class);
        RespuestaIA respuesta = respuesta();
        when(primero.completar("instrucciones", "mensaje")).thenReturn(respuesta);
        AsistenteIA asistente = new AsistenteIA(List.of(primero, segundo));

        RespuestaIA obtenida = asistente.completar("instrucciones", "mensaje");

        assertSame(respuesta, obtenida);
        verify(segundo, never()).completar("instrucciones", "mensaje");
    }

    @Test
    void siElPrimeroFallaUsaElSegundo() {
        ProveedorIA primero = mock(ProveedorIA.class);
        ProveedorIA segundo = mock(ProveedorIA.class);
        RespuestaIA respuesta = respuesta();
        when(primero.completar("instrucciones", "mensaje"))
                .thenThrow(new ProveedorIAException("gemini", "caido", false));
        when(segundo.completar("instrucciones", "mensaje")).thenReturn(respuesta);
        AsistenteIA asistente = new AsistenteIA(List.of(primero, segundo));

        RespuestaIA obtenida = asistente.completar("instrucciones", "mensaje");

        assertSame(respuesta, obtenida);
        verify(primero).completar("instrucciones", "mensaje");
    }

    @Test
    void errorDeConfiguracionTambienSaltaAlSiguiente() {
        ProveedorIA primero = mock(ProveedorIA.class);
        ProveedorIA segundo = mock(ProveedorIA.class);
        RespuestaIA respuesta = respuesta();
        when(primero.completar("instrucciones", "mensaje"))
                .thenThrow(new ProveedorIAException("gemini", "llave invalida", true));
        when(segundo.completar("instrucciones", "mensaje")).thenReturn(respuesta);
        AsistenteIA asistente = new AsistenteIA(List.of(primero, segundo));

        RespuestaIA obtenida = asistente.completar("instrucciones", "mensaje");

        assertSame(respuesta, obtenida);
    }

    @Test
    void siTodosFallanGeneraIaNoDisponible() {
        ProveedorIA primero = mock(ProveedorIA.class);
        ProveedorIA segundo = mock(ProveedorIA.class);
        when(primero.completar("instrucciones", "mensaje"))
                .thenThrow(new ProveedorIAException("gemini", "caido", false));
        when(segundo.completar("instrucciones", "mensaje"))
                .thenThrow(new ProveedorIAException("claude", "caido", false));
        AsistenteIA asistente = new AsistenteIA(List.of(primero, segundo));

        assertThrows(IaNoDisponibleException.class,
                () -> asistente.completar("instrucciones", "mensaje"));
    }

    private static RespuestaIA respuesta() {
        return new RespuestaIA("{}", "gemini", "flash", 10, 5,
                new BigDecimal("0.0001"), 42L);
    }
}
