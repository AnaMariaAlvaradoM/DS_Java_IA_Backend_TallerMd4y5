package com.devsenior.sillon.cita.service;

import com.devsenior.sillon.cita.dto.DatosRecordatorioCita;
import com.devsenior.sillon.cita.dto.RespuestaRecordatorio;
import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.ServicioCreditosIA;
import com.devsenior.sillon.ia.dto.FacturaIA;
import com.devsenior.sillon.ia.dto.RespuestaIA;
import com.devsenior.sillon.ia.excepcion.IaNoDisponibleException;
import com.devsenior.sillon.ia.excepcion.RespuestaIaInvalidaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    @Mock
    private CitaService citaService;
    @Mock
    private ServicioCreditosIA servicioCreditosIA;
    @Mock
    private BibliotecaPrompts bibliotecaPrompts;
    @Mock
    private AsistenteIA asistenteIA;

    private RecordatorioService recordatorioService;
    private DatosRecordatorioCita datosCita;

    @BeforeEach
    void setUp() {
        recordatorioService = new RecordatorioService(
                citaService,
                servicioCreditosIA,
                bibliotecaPrompts,
                asistenteIA,
                new LectorJsonIA()
        );

        datosCita = new DatosRecordatorioCita(
                "Salón Central",
                "Laura Ruiz",
                "+573001112233",
                """
                        Servicio: Corte clásico (45 minutos)
                        Estilista: Sara Mejía
                        Fecha: martes 20 de octubre
                        Hora: 10:30 a. m.
                        Valor: $35.000
                        Dirección: Calle 10 # 43-20, Medellín"""
        );
    }

    @Test
    void generarBorradorDebeSeguirOrdenFase7YDevolverRespuestaCompleta() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L)).thenReturn(datosCita);
        when(bibliotecaPrompts.cargar(eq("recordatorio"), anyMap())).thenReturn("prompt-completo");
        RespuestaIA respuestaIa = crearRespuestaIa("{\"mensaje\": \"  Hola Laura, le recordamos su cita.  \"}");
        when(asistenteIA.completar(eq("prompt-completo"), anyString())).thenReturn(respuestaIa);
        when(servicioCreditosIA.consumir(1L)).thenReturn(9);

        RespuestaRecordatorio resultado = recordatorioService.generarBorrador(1L, 100L);

        assertEquals(100L, resultado.citaId());
        assertEquals("+573001112233", resultado.telefonoCliente());
        assertEquals("Hola Laura, le recordamos su cita.", resultado.mensaje());
        assertEquals(9, resultado.creditosRestantes());
        assertEquals(new FacturaIA("gemini", "gemini-2.5-flash", 120, 45, new BigDecimal("0.0012"), 340L),
                resultado.factura());

        InOrder orden = inOrder(citaService, servicioCreditosIA, bibliotecaPrompts, asistenteIA);
        orden.verify(citaService).obtenerDatosRecordatorio(1L, 100L);
        orden.verify(servicioCreditosIA).verificar(1L);
        orden.verify(bibliotecaPrompts).cargar("recordatorio", Map.of(
                "salon", "Salón Central",
                "cliente", "Laura Ruiz",
                "datos", datosCita.datos()
        ));
        orden.verify(asistenteIA).completar(eq("prompt-completo"), anyString());
        orden.verify(servicioCreditosIA).consumir(1L);
    }

    @Test
    void generarBorradorDebeLanzar409SinTocarCreditosNiIaCuandoEstadoEsInvalido() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L))
                .thenThrow(new ReglaDeNegocioException("Estado inválido"));

        assertThrows(ReglaDeNegocioException.class, () -> recordatorioService.generarBorrador(1L, 100L));

        verifyNoInteractions(servicioCreditosIA, bibliotecaPrompts, asistenteIA);
    }

    @Test
    void generarBorradorDebeLanzar404SinTocarCreditosNiIaCuandoCitaNoExiste() {
        when(citaService.obtenerDatosRecordatorio(1L, 999L))
                .thenThrow(new RecursoNoEncontradoException("Cita no encontrada."));

        assertThrows(RecursoNoEncontradoException.class, () -> recordatorioService.generarBorrador(1L, 999L));

        verifyNoInteractions(servicioCreditosIA, bibliotecaPrompts, asistenteIA);
    }

    @Test
    void generarBorradorDebeLanzar402SinLlamarIaCuandoNoHayCreditos() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L)).thenReturn(datosCita);
        doThrow(new PagoRequeridoException("Sin créditos")).when(servicioCreditosIA).verificar(1L);

        assertThrows(PagoRequeridoException.class, () -> recordatorioService.generarBorrador(1L, 100L));

        verify(servicioCreditosIA, never()).consumir(any());
        verifyNoInteractions(bibliotecaPrompts, asistenteIA);
    }

    @Test
    void generarBorradorDebeLanzar503SinDescontarCreditosCuandoNingunProveedorResponde() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L)).thenReturn(datosCita);
        when(bibliotecaPrompts.cargar(eq("recordatorio"), anyMap())).thenReturn("prompt-completo");
        when(asistenteIA.completar(eq("prompt-completo"), anyString()))
                .thenThrow(new IaNoDisponibleException("Proveedores caídos"));

        assertThrows(IaNoDisponibleException.class, () -> recordatorioService.generarBorrador(1L, 100L));

        verify(servicioCreditosIA, never()).consumir(any());
    }

    @Test
    void generarBorradorDebeLanzar502CuandoJsonEsInvalido() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L)).thenReturn(datosCita);
        when(bibliotecaPrompts.cargar(eq("recordatorio"), anyMap())).thenReturn("prompt-completo");
        when(asistenteIA.completar(eq("prompt-completo"), anyString()))
                .thenReturn(crearRespuestaIa("texto plano sin json"));
        when(servicioCreditosIA.consumir(1L)).thenReturn(9);

        assertThrows(RespuestaIaInvalidaException.class, () -> recordatorioService.generarBorrador(1L, 100L));
    }

    @Test
    void generarBorradorDebeLanzar502CuandoMensajeFaltaOEstaVacio() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L)).thenReturn(datosCita);
        when(bibliotecaPrompts.cargar(eq("recordatorio"), anyMap())).thenReturn("prompt-completo");
        when(servicioCreditosIA.consumir(1L)).thenReturn(9);

        when(asistenteIA.completar(eq("prompt-completo"), anyString()))
                .thenReturn(crearRespuestaIa("{\"otroCampo\": \"hola\"}"));
        assertThrows(RespuestaIaInvalidaException.class, () -> recordatorioService.generarBorrador(1L, 100L));

        when(asistenteIA.completar(eq("prompt-completo"), anyString()))
                .thenReturn(crearRespuestaIa("{\"mensaje\": \"   \"}"));
        assertThrows(RespuestaIaInvalidaException.class, () -> recordatorioService.generarBorrador(1L, 100L));
    }

    @Test
    void generarBorradorDebeValidarLimiteExactoDe700Caracteres() {
        when(citaService.obtenerDatosRecordatorio(1L, 100L)).thenReturn(datosCita);
        when(bibliotecaPrompts.cargar(eq("recordatorio"), anyMap())).thenReturn("prompt-completo");
        when(servicioCreditosIA.consumir(1L)).thenReturn(9);

        String mensaje700 = "a".repeat(700);
        when(asistenteIA.completar(eq("prompt-completo"), anyString()))
                .thenReturn(crearRespuestaIa("{\"mensaje\": \"" + mensaje700 + "\"}"));
        RespuestaRecordatorio valido = recordatorioService.generarBorrador(1L, 100L);
        assertEquals(700, valido.mensaje().length());

        String mensaje701 = "a".repeat(701);
        when(asistenteIA.completar(eq("prompt-completo"), anyString()))
                .thenReturn(crearRespuestaIa("{\"mensaje\": \"" + mensaje701 + "\"}"));
        assertThrows(RespuestaIaInvalidaException.class, () -> recordatorioService.generarBorrador(1L, 100L));
    }

    private RespuestaIA crearRespuestaIa(String texto) {
        return new RespuestaIA(
                texto,
                "gemini",
                "gemini-2.5-flash",
                120,
                45,
                new BigDecimal("0.0012"),
                340L
        );
    }
}
