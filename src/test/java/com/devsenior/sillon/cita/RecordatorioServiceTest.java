package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.DatosRecordatorio;
import com.devsenior.sillon.cita.dto.RecordatorioIA;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.CreditoService;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.ia.RespuestaIAInvalidaException;

import com.devsenior.sillon.compartido.excepciones.PagoRequeridoException;
import com.devsenior.sillon.ia.IaNoDisponibleException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.devsenior.sillon.cita.dto.RecordatorioResponse;

class RecordatorioServiceTest {

    private CitaService citaService;
    private CreditoService creditoService;
    private BibliotecaPrompts bibliotecaPrompts;
    private AsistenteIA asistenteIA;
    private LectorJsonIA lectorJsonIA;

    private RecordatorioService recordatorioService;

    private static final Long SALON_ID = 1L;
    private static final Long CITA_ID = 6L;

    @BeforeEach
    void configurar() {

        citaService = mock(CitaService.class);
        creditoService = mock(CreditoService.class);
        bibliotecaPrompts = mock(BibliotecaPrompts.class);
        asistenteIA = mock(AsistenteIA.class);

        lectorJsonIA = spy(
                new LectorJsonIA(new ObjectMapper())
        );

        recordatorioService = new RecordatorioService(
                citaService,
                creditoService,
                bibliotecaPrompts,
                asistenteIA,
                lectorJsonIA
        );
    }

    @Test
    void debeConsumirCreditoCuandoElJsonEsInvalido() {

        // ARRANGE: preparar los datos

        DatosRecordatorio datos = new DatosRecordatorio(
                CITA_ID,
                "Barbería La Navaja",
                "Valentina",
                "3001234567",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Mateo Gil
                Fecha: viernes 4 de diciembre
                Hora: 10:00 a. m.
                Valor: $35.000
                Dirección: Calle 10 #20-30, Medellín
                """
        );

        RespuestaIA respuesta = new RespuestaIA(
                "Aquí tienes el recordatorio solicitado.",
                "openai",
                "modelo-prueba",
                394,
                112,
                new BigDecimal("0.000398"),
                1000L
        );

        Map<String, String> variables = Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.datos()
        );

        when(citaService.obtenerDatosRecordatorio(
                SALON_ID, CITA_ID
        )).thenReturn(datos);

        when(bibliotecaPrompts.cargar(
                "recordatorio", variables
        )).thenReturn("Instrucciones simuladas");

        when(asistenteIA.completar(
                "Instrucciones simuladas",
                "Genera el recordatorio de la cita."
        )).thenReturn(respuesta);

        when(creditoService.consumir(SALON_ID))
                .thenReturn(306);

        // ACT: ejecutar el servicio

        RespuestaIAInvalidaException excepcion =
                assertThrows(
                        RespuestaIAInvalidaException.class,
                        () -> recordatorioService.generar(
                                SALON_ID, CITA_ID
                        )
                );

        // ASSERT: comprobar el resultado

        assertEquals(
                "La IA (openai) respondió un valor no válido",
                excepcion.getMessage()
        );

        InOrder orden = inOrder(
                citaService,
                creditoService,
                bibliotecaPrompts,
                asistenteIA,
                lectorJsonIA
        );

        orden.verify(citaService)
                .obtenerDatosRecordatorio(SALON_ID, CITA_ID);

        orden.verify(creditoService)
                .verificar(SALON_ID);

        orden.verify(bibliotecaPrompts)
                .cargar("recordatorio", variables);

        orden.verify(asistenteIA)
                .completar(
                        "Instrucciones simuladas",
                        "Genera el recordatorio de la cita."
                );

        orden.verify(creditoService)
                .consumir(SALON_ID);

        orden.verify(lectorJsonIA)
                .leer(respuesta, RecordatorioIA.class);

        verify(creditoService, times(1))
                .consumir(SALON_ID);
    }

    @Test
    void debeConsumirCreditoCuandoElMensajeEstaVacio() {

        // ARRANGE: preparar los datos

        DatosRecordatorio datos = new DatosRecordatorio(
                CITA_ID,
                "Barbería La Navaja",
                "Valentina",
                "3001234567",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Mateo Gil
                Fecha: viernes 4 de diciembre
                Hora: 10:00 a. m.
                Valor: $35.000
                Dirección: Calle 10 #20-30, Medellín
                """
        );

        RespuestaIA respuesta = new RespuestaIA(
                "{\"mensaje\":\"\"}",
                "openai",
                "modelo-prueba",
                394,
                112,
                new BigDecimal("0.000398"),
                1000L
        );

        Map<String, String> variables = Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.datos()
        );

        when(citaService.obtenerDatosRecordatorio(
                SALON_ID, CITA_ID
        )).thenReturn(datos);

        when(bibliotecaPrompts.cargar(
                "recordatorio", variables
        )).thenReturn("Instrucciones simuladas");

        when(asistenteIA.completar(
                "Instrucciones simuladas",
                "Genera el recordatorio de la cita."
        )).thenReturn(respuesta);

        when(creditoService.consumir(SALON_ID))
                .thenReturn(306);

        // ACT: ejecutar el servicio

        RespuestaIAInvalidaException excepcion =
                assertThrows(
                        RespuestaIAInvalidaException.class,
                        () -> recordatorioService.generar(
                                SALON_ID, CITA_ID
                        )
                );

        // ASSERT: comprobar el resultado

        assertEquals(
                "La IA (openai) respondió un valor no válido",
                excepcion.getMessage()
        );

        InOrder orden = inOrder(
                creditoService,
                asistenteIA,
                lectorJsonIA
        );

        orden.verify(creditoService)
                .verificar(SALON_ID);

        orden.verify(asistenteIA)
                .completar(
                        "Instrucciones simuladas",
                        "Genera el recordatorio de la cita."
                );

        orden.verify(creditoService)
                .consumir(SALON_ID);

        orden.verify(lectorJsonIA)
                .leer(respuesta, RecordatorioIA.class);

        verify(creditoService, times(1))
                .consumir(SALON_ID);
    }

    @Test
    void debeConsumirCreditoCuandoElMensajeSupera700Caracteres() {

        // ARRANGE: preparar los datos

        DatosRecordatorio datos = new DatosRecordatorio(
                CITA_ID,
                "Barbería La Navaja",
                "Valentina",
                "3001234567",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Mateo Gil
                Fecha: viernes 4 de diciembre
                Hora: 10:00 a. m.
                Valor: $35.000
                Dirección: Calle 10 #20-30, Medellín
                """
        );

        String mensaje = "a".repeat(701);

        RespuestaIA respuesta = new RespuestaIA(
                "{\"mensaje\":\"" + mensaje + "\"}",
                "openai",
                "modelo-prueba",
                394,
                200,
                new BigDecimal("0.000618"),
                1000L
        );

        Map<String, String> variables = Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.datos()
        );

        when(citaService.obtenerDatosRecordatorio(
                SALON_ID, CITA_ID
        )).thenReturn(datos);

        when(bibliotecaPrompts.cargar(
                "recordatorio", variables
        )).thenReturn("Instrucciones simuladas");

        when(asistenteIA.completar(
                "Instrucciones simuladas",
                "Genera el recordatorio de la cita."
        )).thenReturn(respuesta);

        when(creditoService.consumir(SALON_ID))
                .thenReturn(306);

        // ACT: ejecutar el servicio

        RespuestaIAInvalidaException excepcion =
                assertThrows(
                        RespuestaIAInvalidaException.class,
                        () -> recordatorioService.generar(
                                SALON_ID, CITA_ID
                        )
                );

        // ASSERT: comprobar el resultado

        assertEquals(701, mensaje.length());

        assertEquals(
                "La IA (openai) respondió un valor no válido",
                excepcion.getMessage()
        );

        InOrder orden = inOrder(
                creditoService,
                asistenteIA,
                lectorJsonIA
        );

        orden.verify(creditoService)
                .verificar(SALON_ID);

        orden.verify(asistenteIA)
                .completar(
                        "Instrucciones simuladas",
                        "Genera el recordatorio de la cita."
                );

        orden.verify(creditoService)
                .consumir(SALON_ID);

        orden.verify(lectorJsonIA)
                .leer(respuesta, RecordatorioIA.class);

        verify(creditoService, times(1))
                .consumir(SALON_ID);
    }

    @Test
    void debeGenerarRecordatorioCorrectamente() {

        // ARRANGE: preparar los datos

        DatosRecordatorio datos = new DatosRecordatorio(
                CITA_ID,
                "Barbería La Navaja",
                "Valentina",
                "3001234567",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Mateo Gil
                Fecha: viernes 4 de diciembre
                Hora: 10:00 a. m.
                Valor: $35.000
                Dirección: Calle 10 #20-30, Medellín
                """
        );

        String mensaje = """
            Hola Valentina, le recordamos su cita de Corte clásico (45 minutos)
            con Mateo Gil el viernes 4 de diciembre a las 10:00 a. m.,
            por un valor de $35.000 en Calle 10 #20-30, Medellín.
            Por favor, confirme respondiendo SÍ o avísenos si necesita cambiar su cita.
            Equipo de Barbería La Navaja.
            """.strip().replace("\n", " ");

        RespuestaIA respuesta = new RespuestaIA(
                "{\"mensaje\":\"" + mensaje + "\"}",
                "openai",
                "modelo-prueba",
                394,
                112,
                new BigDecimal("0.000398"),
                1000L
        );

        Map<String, String> variables = Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.datos()
        );

        when(citaService.obtenerDatosRecordatorio(
                SALON_ID, CITA_ID
        )).thenReturn(datos);

        when(bibliotecaPrompts.cargar(
                "recordatorio", variables
        )).thenReturn("Instrucciones simuladas");

        when(asistenteIA.completar(
                "Instrucciones simuladas",
                "Genera el recordatorio de la cita."
        )).thenReturn(respuesta);

        when(creditoService.consumir(SALON_ID))
                .thenReturn(306);

        // ACT: ejecutar el servicio

        RecordatorioResponse resultado =
                recordatorioService.generar(SALON_ID, CITA_ID);

        // ASSERT: validar la respuesta

        assertNotNull(resultado);

        assertEquals(CITA_ID, resultado.citaId());
        assertEquals("3001234567", resultado.telefonoCliente());
        assertEquals(mensaje, resultado.mensaje());
        assertEquals(306, resultado.creditosRestantes());

        // Validar la factura de IA

        assertNotNull(resultado.factura());

        assertEquals("openai", resultado.factura().proveedor());
        assertEquals("modelo-prueba", resultado.factura().modelo());
        assertEquals(394, resultado.factura().tokensEntrada());
        assertEquals(112, resultado.factura().tokensSalida());

        assertEquals(
                new BigDecimal("0.000398"),
                resultado.factura().costoEstimadoUsd()
        );

        assertEquals(1000L, resultado.factura().milisegundos());

        // Verificar el orden de ejecución

        InOrder orden = inOrder(
                citaService,
                creditoService,
                bibliotecaPrompts,
                asistenteIA,
                lectorJsonIA
        );

        orden.verify(citaService)
                .obtenerDatosRecordatorio(SALON_ID, CITA_ID);

        orden.verify(creditoService)
                .verificar(SALON_ID);

        orden.verify(bibliotecaPrompts)
                .cargar("recordatorio", variables);

        orden.verify(asistenteIA)
                .completar(
                        "Instrucciones simuladas",
                        "Genera el recordatorio de la cita."
                );

        orden.verify(creditoService)
                .consumir(SALON_ID);

        orden.verify(lectorJsonIA)
                .leer(respuesta, RecordatorioIA.class);

        verify(creditoService, times(1))
                .consumir(SALON_ID);
    }

    @Test
    void debeAceptarMensajeDeExactamente700Caracteres() {

        // ARRANGE: preparar los datos

        DatosRecordatorio datos = new DatosRecordatorio(
                CITA_ID,
                "Barbería La Navaja",
                "Valentina",
                "3001234567",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Mateo Gil
                Fecha: viernes 4 de diciembre
                Hora: 10:00 a. m.
                Valor: $35.000
                Dirección: Calle 10 #20-30, Medellín
                """
        );

        String mensaje = "a".repeat(700);

        RespuestaIA respuesta = new RespuestaIA(
                "{\"mensaje\":\"" + mensaje + "\"}",
                "openai",
                "modelo-prueba",
                394,
                200,
                new BigDecimal("0.000618"),
                1000L
        );

        Map<String, String> variables = Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.datos()
        );

        when(citaService.obtenerDatosRecordatorio(
                SALON_ID, CITA_ID
        )).thenReturn(datos);

        when(bibliotecaPrompts.cargar(
                "recordatorio", variables
        )).thenReturn("Instrucciones simuladas");

        when(asistenteIA.completar(
                "Instrucciones simuladas",
                "Genera el recordatorio de la cita."
        )).thenReturn(respuesta);

        when(creditoService.consumir(SALON_ID))
                .thenReturn(306);

        // ACT: ejecutar el servicio

        RecordatorioResponse resultado = assertDoesNotThrow(
                () -> recordatorioService.generar(
                        SALON_ID, CITA_ID
                )
        );

        // ASSERT: comprobar el resultado

        assertNotNull(resultado);

        assertEquals(700, resultado.mensaje().length());
        assertEquals(mensaje, resultado.mensaje());
        assertEquals(306, resultado.creditosRestantes());

        InOrder orden = inOrder(
                creditoService,
                asistenteIA,
                lectorJsonIA
        );

        orden.verify(creditoService)
                .verificar(SALON_ID);

        orden.verify(asistenteIA)
                .completar(
                        "Instrucciones simuladas",
                        "Genera el recordatorio de la cita."
                );

        orden.verify(creditoService)
                .consumir(SALON_ID);

        orden.verify(lectorJsonIA)
                .leer(respuesta, RecordatorioIA.class);

        verify(creditoService, times(1))
                .consumir(SALON_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"mensaje\":null}", "{\"mensaje\":\"   \"}"})
    void debeRechazarMensajeAusenteNuloOEnBlanco(String json) {
        prepararDatosAdicionales();
        prepararPromptAdicional();
        RespuestaIA respuesta = new RespuestaIA(json, "openai",
                "modelo-prueba", 394, 112,
                new BigDecimal("0.000398"), 1000L);
        when(asistenteIA.completar("Instrucciones simuladas",
                "Genera el recordatorio de la cita.")).thenReturn(respuesta);
        when(creditoService.consumir(SALON_ID)).thenReturn(306);

        assertThrows(RespuestaIAInvalidaException.class,
                () -> recordatorioService.generar(SALON_ID, CITA_ID));

        InOrder orden = inOrder(creditoService, asistenteIA, lectorJsonIA);
        orden.verify(creditoService).verificar(SALON_ID);
        orden.verify(asistenteIA).completar("Instrucciones simuladas",
                "Genera el recordatorio de la cita.");
        orden.verify(creditoService).consumir(SALON_ID);
        orden.verify(lectorJsonIA).leer(respuesta, RecordatorioIA.class);
        verify(creditoService, times(1)).consumir(SALON_ID);
    }

    @Test
    void noDebeLlamarIaCuandoNoHayCreditos() {
        prepararDatosAdicionales();
        doThrow(new PagoRequeridoException(
                "El salón no tiene créditos de IA disponibles"))
                .when(creditoService).verificar(SALON_ID);

        assertThrows(PagoRequeridoException.class,
                () -> recordatorioService.generar(SALON_ID, CITA_ID));

        verify(citaService).obtenerDatosRecordatorio(SALON_ID, CITA_ID);
        verify(creditoService).verificar(SALON_ID);
        verify(creditoService, never()).consumir(anyLong());
        verifyNoInteractions(bibliotecaPrompts, asistenteIA, lectorJsonIA);
    }

    @Test
    void noDebeConsumirCreditoCuandoNingunProveedorResponde() {
        prepararDatosAdicionales();
        prepararPromptAdicional();
        when(asistenteIA.completar("Instrucciones simuladas",
                "Genera el recordatorio de la cita."))
                .thenThrow(new IaNoDisponibleException());

        assertThrows(IaNoDisponibleException.class,
                () -> recordatorioService.generar(SALON_ID, CITA_ID));

        InOrder orden = inOrder(creditoService, asistenteIA);
        orden.verify(creditoService).verificar(SALON_ID);
        orden.verify(asistenteIA).completar("Instrucciones simuladas",
                "Genera el recordatorio de la cita.");
        verify(creditoService, never()).consumir(anyLong());
        verifyNoInteractions(lectorJsonIA);
    }

    private void prepararDatosAdicionales() {
        DatosRecordatorio datos = new DatosRecordatorio(
                CITA_ID, "Barbería La Navaja", "Valentina", "3001234567",
                """
                Servicio: Corte clásico (45 minutos)
                Estilista: Mateo Gil
                Fecha: viernes 4 de diciembre
                Hora: 10:00 a. m.
                Valor: $35.000
                Dirección: Calle 10 #20-30, Medellín
                """);
        when(citaService.obtenerDatosRecordatorio(SALON_ID, CITA_ID))
                .thenReturn(datos);
    }

    private void prepararPromptAdicional() {
        when(bibliotecaPrompts.cargar(eq("recordatorio"), anyMap()))
                .thenReturn("Instrucciones simuladas");
    }
}
