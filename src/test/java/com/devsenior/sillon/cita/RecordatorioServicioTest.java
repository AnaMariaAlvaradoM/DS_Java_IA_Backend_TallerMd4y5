package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RespuestaIAInvalidaException;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.salon.CreditoIaServicio;

import tools.jackson.databind.ObjectMapper;

class RecordatorioServicioTest {

    private CitaServicio citaServicio;
    private CreditoIaServicio creditoIaServicio;
    private AsistenteIA asistenteIA;
    private RecordatorioServicio servicio;

    @BeforeEach
    void setUp() {
        citaServicio = mock(CitaServicio.class);
        creditoIaServicio = mock(CreditoIaServicio.class);
        asistenteIA = mock(AsistenteIA.class);
        servicio = new RecordatorioServicio(citaServicio, creditoIaServicio,
                new BibliotecaPrompts(), asistenteIA, new LectorJsonIA(new ObjectMapper()));
    }

    @Test
    void generarDevuelveElMensajeYLosCreditosRestantes() {
        DatosRecordatorio datos = new DatosRecordatorio("Barberia Central", "Ana", "3001112233",
                "Servicio: Corte (30 minutos)");
        when(citaServicio.datosVerificados(1L, 42L)).thenReturn(datos);
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(
                respuesta("{\"mensaje\":\"Hola Ana, le recordamos su cita\"}"));
        when(creditoIaServicio.consumir(1L)).thenReturn(9);

        RecordatorioRespuesta respuesta = servicio.generar(1L, 42L);

        assertEquals(42L, respuesta.citaId());
        assertEquals("3001112233", respuesta.telefonoCliente());
        assertEquals("Hola Ana, le recordamos su cita", respuesta.mensaje());
        assertEquals(9, respuesta.creditosRestantes());
        assertEquals("gemini", respuesta.factura().proveedor());
        verify(creditoIaServicio).verificar(1L);
    }

    @Test
    void sinCreditosNoLlamaALaIA() {
        when(citaServicio.datosVerificados(1L, 42L)).thenReturn(
                new DatosRecordatorio("Barberia Central", "Ana", "3001112233", "datos"));
        doThrow(new PagoRequeridoException("Sin creditos de IA"))
                .when(creditoIaServicio).verificar(1L);

        assertThrows(PagoRequeridoException.class, () -> servicio.generar(1L, 42L));

        verify(asistenteIA, never()).completar(anyString(), anyString());
        verify(creditoIaServicio, never()).consumir(any());
    }

    @Test
    void respuestaDeIAEnBlancoSeRechaza() {
        when(citaServicio.datosVerificados(1L, 42L)).thenReturn(
                new DatosRecordatorio("Barberia Central", "Ana", "3001112233", "datos"));
        when(asistenteIA.completar(anyString(), anyString()))
                .thenReturn(respuesta("{\"mensaje\":\"   \"}"));
        when(creditoIaServicio.consumir(1L)).thenReturn(9);

        assertThrows(RespuestaIAInvalidaException.class, () -> servicio.generar(1L, 42L));
    }

    @Test
    void citaInexistenteNoTocaLosCreditos() {
        when(citaServicio.datosVerificados(1L, 42L))
                .thenThrow(new NoEncontradoException("Cita no encontrada"));

        assertThrows(NoEncontradoException.class, () -> servicio.generar(1L, 42L));

        verify(creditoIaServicio, never()).verificar(any());
        verify(asistenteIA, never()).completar(anyString(), anyString());
    }

    private static RespuestaIA respuesta(String texto) {
        return new RespuestaIA(texto, "gemini", "flash", 120, 40,
                new BigDecimal("0.0001"), 850L);
    }
}
