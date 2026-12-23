package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.devsenior.sillon.cita.dto.DatosCitaVerificada;
import com.devsenior.sillon.cita.dto.RecordatorioResponse;
import com.devsenior.sillon.compartido.excepcion.ConflictoException;
import com.devsenior.sillon.compartido.excepcion.PagoRequeridoException;
import com.devsenior.sillon.compartido.excepcion.PasarelaException;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIa;
import com.devsenior.sillon.ia.MotorIaService;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.dto.FacturaIa;
import com.devsenior.sillon.salon.CreditosIaService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    @Mock
    private CitaService citaService;

    @Mock
    private CreditosIaService creditosIaService;

    @Mock
    private MotorIaService motorIaService;

    private RecordatorioService recordatorioService;

    @BeforeEach
    void setUp() {
        recordatorioService = new RecordatorioService(
                citaService,
                new FormateadorDatosCita(),
                creditosIaService,
                new BibliotecaPrompts(),
                motorIaService,
                new LectorJsonIa(new ObjectMapper())
        );
    }

    @Test
    void generaRecordatorioParaCitaConSeisDatosVerificadosYDescuentaCredito() {
        DatosCitaVerificada datos = datosEjemplo(LocalDateTime.of(2026, 10, 20, 10, 30), 35000);
        when(citaService.obtenerCitaParaRecordatorio(1L, 100L)).thenReturn(datos);

        FacturaIa factura = new FacturaIa("openai", "gemini-2.5-flash", 150, 40, new BigDecimal("0.00014500"), 320);
        String mensajeIa = "Hola Carlos, le recordamos su cita el martes 20 de octubre a las 10:30 a. m. "
                + "en Barbería La Navaja. ¿Nos confirma con Sí o nos avisa si desea cambiarla? Equipo de Barbería La Navaja.";
        when(motorIaService.generar(anyString(), anyString())).thenReturn(
                new RespuestaIa("{\"mensaje\": \"" + mensajeIa + "\"}", factura)
        );
        when(creditosIaService.consumirCredito(1L)).thenReturn(9);

        RecordatorioResponse respuesta = recordatorioService.generarRecordatorio(1L, 100L);

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(motorIaService).generar(promptCaptor.capture(), anyString());
        String promptEnviado = promptCaptor.getValue();

        assertTrue(promptEnviado.contains("Servicio: Corte clásico (45 minutos)"));
        assertTrue(promptEnviado.contains("Estilista: Ana López"));
        assertTrue(promptEnviado.contains("Fecha: martes 20 de octubre"));
        assertTrue(promptEnviado.contains("Hora: 10:30 a. m."));
        assertFalse(promptEnviado.contains("\u00A0"));
        assertFalse(promptEnviado.contains("\u202F"));
        assertTrue(promptEnviado.contains("Valor: $35.000"));
        assertTrue(promptEnviado.contains("Dirección: Calle 10 # 43-20, Medellín"));

        verify(creditosIaService).verificarCreditos(1L);
        verify(creditosIaService).consumirCredito(1L);

        assertEquals(100L, respuesta.citaId());
        assertEquals("3001112233", respuesta.telefonoCliente());
        assertEquals(mensajeIa, respuesta.mensaje());
        assertEquals(9, respuesta.creditosRestantes());
        assertNotNull(respuesta.factura());
        assertEquals("openai", respuesta.factura().proveedor());
    }

    @Test
    void lanza409SiCitaNoEstaPendienteNiConfirmadaYNoVerificaCreditosNiLlamaIa() {
        when(citaService.obtenerCitaParaRecordatorio(1L, 100L))
                .thenThrow(new ConflictoException("Solo se pueden generar recordatorios para citas pendientes o confirmadas"));

        assertThrows(ConflictoException.class, () -> recordatorioService.generarRecordatorio(1L, 100L));

        verify(creditosIaService, never()).verificarCreditos(1L);
        verify(creditosIaService, never()).consumirCredito(1L);
        verify(motorIaService, never()).generar(anyString(), anyString());
    }

    @Test
    void lanza404SiCitaNoExisteOEsDeOtroSalon() {
        when(citaService.obtenerCitaParaRecordatorio(1L, 999L))
                .thenThrow(new RecursoNoEncontradoException("Cita no encontrada"));

        assertThrows(RecursoNoEncontradoException.class, () -> recordatorioService.generarRecordatorio(1L, 999L));

        verify(creditosIaService, never()).verificarCreditos(1L);
        verify(motorIaService, never()).generar(anyString(), anyString());
    }

    @Test
    void lanza402SiSalonSinCreditosYNoLlamaIa() {
        DatosCitaVerificada datos = datosEjemplo(LocalDateTime.of(2026, 10, 20, 10, 30), 35000);
        when(citaService.obtenerCitaParaRecordatorio(1L, 100L)).thenReturn(datos);
        doThrow(new PagoRequeridoException("El salón no tiene créditos de IA disponibles"))
                .when(creditosIaService).verificarCreditos(1L);

        assertThrows(PagoRequeridoException.class, () -> recordatorioService.generarRecordatorio(1L, 100L));

        verify(motorIaService, never()).generar(anyString(), anyString());
        verify(creditosIaService, never()).consumirCredito(1L);
    }

    @Test
    void lanza502SiIaRespondeJsonSinClaveMensaje() {
        DatosCitaVerificada datos = datosEjemplo(LocalDateTime.of(2026, 10, 20, 10, 30), 35000);
        when(citaService.obtenerCitaParaRecordatorio(1L, 100L)).thenReturn(datos);
        when(motorIaService.generar(anyString(), anyString())).thenReturn(
                new RespuestaIa("{\"texto\": \"Hola\"}", facturaEjemplo())
        );
        when(creditosIaService.consumirCredito(1L)).thenReturn(9);

        assertThrows(PasarelaException.class, () -> recordatorioService.generarRecordatorio(1L, 100L));
    }

    @Test
    void lanza502SiMensajeEsVacioOSupera700Caracteres() {
        DatosCitaVerificada datos = datosEjemplo(LocalDateTime.of(2026, 10, 20, 10, 30), 35000);
        when(citaService.obtenerCitaParaRecordatorio(1L, 100L)).thenReturn(datos);
        when(creditosIaService.consumirCredito(1L)).thenReturn(9);

        when(motorIaService.generar(anyString(), anyString())).thenReturn(
                new RespuestaIa("{\"mensaje\": \"   \"}", facturaEjemplo())
        );
        assertThrows(PasarelaException.class, () -> recordatorioService.generarRecordatorio(1L, 100L));

        String muyLargo = "a".repeat(701);
        when(motorIaService.generar(anyString(), anyString())).thenReturn(
                new RespuestaIa("{\"mensaje\": \"" + muyLargo + "\"}", facturaEjemplo())
        );
        assertThrows(PasarelaException.class, () -> recordatorioService.generarRecordatorio(1L, 100L));
    }

    private DatosCitaVerificada datosEjemplo(LocalDateTime inicio, int precio) {
        return new DatosCitaVerificada(
                100L,
                "Barbería La Navaja",
                "Calle 10 # 43-20",
                "Medellín",
                "Carlos Pérez",
                "3001112233",
                "Corte clásico",
                45,
                "Ana López",
                inicio,
                precio
        );
    }

    private FacturaIa facturaEjemplo() {
        return new FacturaIa("openai", "gemini-2.5-flash", 50, 10, BigDecimal.ZERO, 100);
    }
}
