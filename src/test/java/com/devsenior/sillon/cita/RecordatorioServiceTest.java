package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.compartido.RespuestaIaInvalidaException;
import com.devsenior.sillon.compartido.ServicioIaNoDisponibleException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.CreditoService;
import com.devsenior.sillon.ia.FacturaIa;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.RespuestaProveedor;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    @Mock
    private CitaService citaService;

    @Mock
    private CreditoService creditoService;

    @Mock
    private AsistenteIa asistenteIa;

    @Mock
    private BibliotecaPrompts bibliotecaPrompts;

    @Mock
    private LectorJson lectorJson;

    private RecordatorioService recordatorioService;

    @BeforeEach
    void setUp() {
        recordatorioService = new RecordatorioService(citaService, creditoService, asistenteIa,
                bibliotecaPrompts, lectorJson);
    }

    @Test
    void generaRecordatorioYConsumeCreditoDespuesDeLaIa() throws Exception {
        DatosRecordatorio datos = datos();
        FacturaIa factura = factura();
        when(citaService.datosRecordatorio(1L, 50L)).thenReturn(datos);
        when(bibliotecaPrompts.renderizar(eq("recordatorio"), argThat(variables ->
                "Barbería".equals(variables.get("salon"))
                        && "Sara".equals(variables.get("cliente"))
                        && datos.datos().equals(variables.get("datos"))))).thenReturn("prompt");
        when(asistenteIa.responder(anyList()))
                .thenReturn(new RespuestaProveedor("{\"mensaje\":\"Hola Sara...\"}", factura));
        when(creditoService.consumir(1L)).thenReturn(9);
        when(lectorJson.leer(anyString()))
                .thenReturn(json("{\"mensaje\":\"Hola Sara, su cita es a las 10:30.\"}"));

        RecordatorioResponse respuesta = recordatorioService.generar(1L, 50L);

        assertEquals(50L, respuesta.citaId());
        assertEquals("3102223344", respuesta.telefonoCliente());
        assertEquals("Hola Sara, su cita es a las 10:30.", respuesta.mensaje());
        assertEquals(9, respuesta.creditosRestantes());
        assertEquals(factura, respuesta.factura());

        InOrder orden = inOrder(citaService, creditoService, bibliotecaPrompts, asistenteIa, lectorJson);
        orden.verify(citaService).datosRecordatorio(1L, 50L);
        orden.verify(creditoService).verificar(1L);
        orden.verify(bibliotecaPrompts).renderizar(eq("recordatorio"), anyMap());
        orden.verify(asistenteIa).responder(anyList());
        orden.verify(creditoService).consumir(1L);
        orden.verify(lectorJson).leer(anyString());
    }

    @Test
    void verificaCreditosAntesDeLlamarAla() {
        when(citaService.datosRecordatorio(1L, 50L)).thenReturn(datos());
        doThrow(new PagoRequeridoException("No hay créditos de IA disponibles"))
                .when(creditoService).verificar(1L);

        PagoRequeridoException ex = assertThrows(PagoRequeridoException.class,
                () -> recordatorioService.generar(1L, 50L));

        assertEquals(402, ex.getCodigo());
        verify(creditoService, never()).consumir(anyLong());
        verifyNoInteractions(bibliotecaPrompts, asistenteIa, lectorJson);
    }

    @Test
    void noVerificaCreditosSiLaCitaNoEsRecordable() {
        when(citaService.datosRecordatorio(1L, 50L))
                .thenThrow(new ReglaNegocioException("La cita no está pendiente ni confirmada"));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> recordatorioService.generar(1L, 50L));

        assertEquals(409, ex.getCodigo());
        verifyNoInteractions(creditoService, bibliotecaPrompts, asistenteIa, lectorJson);
    }

    @Test
    void noConsumeCreditoSiElProveedorDeIaFalla() {
        when(citaService.datosRecordatorio(1L, 50L)).thenReturn(datos());
        when(bibliotecaPrompts.renderizar(eq("recordatorio"), anyMap())).thenReturn("prompt");
        when(asistenteIa.responder(anyList()))
                .thenThrow(new ServicioIaNoDisponibleException("Proveedor caído"));

        ServicioIaNoDisponibleException ex = assertThrows(ServicioIaNoDisponibleException.class,
                () -> recordatorioService.generar(1L, 50L));

        assertEquals(503, ex.getCodigo());
        verify(creditoService, never()).consumir(anyLong());
        verifyNoInteractions(lectorJson);
    }

    @Test
    void rechazaRespuestaSinMensajeDespuesDeConsumirCredito() throws Exception {
        prepararRespuesta(json("{\"mensaje\":\"   \"}"));

        RespuestaIaInvalidaException ex = assertThrows(RespuestaIaInvalidaException.class,
                () -> recordatorioService.generar(1L, 50L));

        assertEquals(502, ex.getCodigo());
        verify(creditoService).consumir(1L);
    }

    @Test
    void rechazaMensajeDeMasDeSetecientosCaracteres() throws Exception {
        prepararRespuesta(json("{\"mensaje\":\"" + "x".repeat(701) + "\"}"));

        RespuestaIaInvalidaException ex = assertThrows(RespuestaIaInvalidaException.class,
                () -> recordatorioService.generar(1L, 50L));

        assertEquals(502, ex.getCodigo());
        verify(creditoService).consumir(1L);
    }

    private void prepararRespuesta(JsonNode json) {
        when(citaService.datosRecordatorio(1L, 50L)).thenReturn(datos());
        when(bibliotecaPrompts.renderizar(eq("recordatorio"), anyMap())).thenReturn("prompt");
        when(asistenteIa.responder(anyList()))
                .thenReturn(new RespuestaProveedor("contenido", factura()));
        when(creditoService.consumir(1L)).thenReturn(9);
        when(lectorJson.leer(anyString())).thenReturn(json);
    }

    private DatosRecordatorio datos() {
        return new DatosRecordatorio(50L, "Barbería", "Sara", "3102223344",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Sara Mejía
                Fecha: martes 20 de octubre
                Hora: 10:30 a. m.
                Valor: $35.000
                Dirección: Calle 1, Bogotá""");
    }

    private FacturaIa factura() {
        return new FacturaIa("gemini", "gemini-2.0-flash", 12, 5,
                new BigDecimal("0.000003"), 120);
    }

    private JsonNode json(String contenido) throws Exception {
        return new ObjectMapper().readTree(contenido);
    }
}
