package com.devsenior.salon.citas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.devsenior.salon.citas.dto.DatosRecordatorioCita;
import com.devsenior.salon.citas.dto.RecordatorioResponse;
import com.devsenior.salon.ia.model.FacturaIa;
import com.devsenior.salon.ia.model.RespuestaIa;
import com.devsenior.salon.ia.service.AsistenteIa;
import com.devsenior.salon.ia.service.BibliotecaPrompts;
import com.devsenior.salon.ia.service.LectorJsonIa;
import com.devsenior.salon.ia.service.ServicioCreditosIa;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.model.RolUsuario;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.devsenior.salon.ia.exception.RespuestaIaInvalidaException;

class RecordatorioServiceTest {

    private CitaService citaService;
    private ServicioCreditosIa servicioCreditosIa;
    private BibliotecaPrompts bibliotecaPrompts;
    private AsistenteIa asistenteIa;
    private RecordatorioService recordatorioService;

    private UsuarioAutenticado actor;
    private FacturaIa factura;

    @BeforeEach
    void setUp() {

        citaService =
                mock(CitaService.class);

        servicioCreditosIa =
                mock(ServicioCreditosIa.class);

        bibliotecaPrompts =
                mock(BibliotecaPrompts.class);

        asistenteIa =
                mock(AsistenteIa.class);

        LectorJsonIa lectorJsonIa =
                new LectorJsonIa();

        recordatorioService =
                new RecordatorioService(
                        citaService,
                        servicioCreditosIa,
                        bibliotecaPrompts,
                        asistenteIa,
                        lectorJsonIa);

        actor =
                new UsuarioAutenticado(
                        8L,
                        "owner@example.com",
                        RolUsuario.DUENO,
                        1L);

        factura =
                new FacturaIa(
                        "Gemini",
                        "gemini-test",
                        120,
                        30,
                        0.0,
                        600L);
    }

    @Test
    void respuestaValidaDevuelveMensajeFacturaYCreditosRestantes() {

        DatosRecordatorioCita datos =
                new DatosRecordatorioCita(
                        20L,
                        1L,
                        "Felipe Salon",
                        "Juliana",
                        "3154445566",
                        """
                        Servicio: Corte clásico (45 minutos)
                        Estilista: Sara
                        Fecha: sábado 12 de diciembre
                        Hora: 10:30 a. m.
                        Valor: $35.000
                        Dirección: Calle 10 # 20-30
                        """);

        when(citaService.prepararDatosRecordatorio(
                20L,
                actor))
                .thenReturn(datos);

        when(bibliotecaPrompts.cargarYReemplazar(
                eq("recordatorio.txt"),
                anyMap()))
                .thenReturn("Instrucciones verificadas");

        when(asistenteIa.responder(
                anyString(),
                anyString()))
                .thenReturn(
                        new RespuestaIa(
                                """
                                {
                                  "mensaje": "Hola, Juliana. Le recordamos su cita para el sábado a las 10:30 a. m."
                                }
                                """,
                                factura));

        when(servicioCreditosIa.consumir(1L))
                .thenReturn(9);

        RecordatorioResponse response =
                recordatorioService.generar(
                        20L,
                        actor);

        assertEquals(
                20L,
                response.citaId());

        assertEquals(
                "3154445566",
                response.telefonoCliente());

        assertEquals(
                "Hola, Juliana. Le recordamos su cita para el sábado a las 10:30 a. m.",
                response.mensaje());

        assertEquals(
                9,
                response.creditosRestantes());

        assertEquals(
                factura,
                response.factura());

        verify(servicioCreditosIa)
                .verificar(1L);

        verify(servicioCreditosIa)
                .consumir(1L);
    }

    @Test
    void jsonSinMensajeLanzaRespuestaIaInvalida() {

        DatosRecordatorioCita datos =
                new DatosRecordatorioCita(
                        20L,
                        1L,
                        "Felipe Salon",
                        "Juliana",
                        "3154445566",
                        "Datos verificados de la cita");

        when(citaService.prepararDatosRecordatorio(
                20L,
                actor))
                .thenReturn(datos);

        when(bibliotecaPrompts.cargarYReemplazar(
                eq("recordatorio.txt"),
                anyMap()))
                .thenReturn("Instrucciones verificadas");

        when(asistenteIa.responder(
                anyString(),
                anyString()))
                .thenReturn(
                        new RespuestaIa(
                                """
                                {
                                  "texto": "Recordatorio sin la clave requerida"
                                }
                                """,
                                factura));

        when(servicioCreditosIa.consumir(1L))
                .thenReturn(9);

        RespuestaIaInvalidaException exception =
                assertThrows(
                        RespuestaIaInvalidaException.class,
                        () -> recordatorioService.generar(
                                20L,
                                actor));

        assertEquals(
                "La IA respondió un recordatorio con formato inválido",
                exception.getMessage());

        verify(servicioCreditosIa)
                .verificar(1L);

        verify(servicioCreditosIa)
                .consumir(1L);
    }
}