package com.devsenior.sillon.cita;

import static com.devsenior.sillon.DatosDePrueba.SALON_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.devsenior.sillon.cita.dto.DatosRecordatorio;
import com.devsenior.sillon.cita.dto.RecordatorioDTO;
import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.ia.RespuestaIAInvalidaException;
import com.devsenior.sillon.salon.CreditosService;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class RecordatorioServiceTest {

    private static final Long CITA_ID = 44L;

    @Mock
    private CitaService citaService;
    @Mock
    private CreditosService creditosService;
    @Mock
    private AsistenteIA asistenteIA;

    private RecordatorioService recordatorioService;

    @BeforeEach
    void setUp() {
        recordatorioService = new RecordatorioService(citaService, creditosService, asistenteIA,
                new BibliotecaPrompts(), new LectorJsonIA(JsonMapper.builder().build()));
    }

    @Test
    void generar_respuestaValida_devuelveElMensajeYLosCreditosRestantes() {
        when(citaService.datosRecordatorio(SALON_ID, CITA_ID)).thenReturn(datos());
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(respuesta(
                "{\"mensaje\": \"Hola, Andrés. Le recordamos su cita con Sara Mejía el martes a las 10:30 a. m.\"}"));
        when(creditosService.consumir(SALON_ID)).thenReturn(9);

        RecordatorioDTO recordatorio = recordatorioService.generar(SALON_ID, CITA_ID);

        assertEquals("3102223344", recordatorio.telefonoCliente());
        assertEquals(9, recordatorio.creditosRestantes());
        assertEquals("openai", recordatorio.factura().proveedor());
        assertEquals(true, recordatorio.mensaje().contains("10:30"));
    }

    @Test
    void generar_jsonSinMensaje_responde502() {
        when(citaService.datosRecordatorio(SALON_ID, CITA_ID)).thenReturn(datos());
        when(asistenteIA.completar(anyString(), anyString())).thenReturn(respuesta("{\"texto\": \"Hola\"}"));

        assertThrows(RespuestaIAInvalidaException.class, () -> recordatorioService.generar(SALON_ID, CITA_ID));
    }

    @Test
    void generar_citaCompletada_noGastaCreditosNiLlamaALaIA() {
        when(citaService.datosRecordatorio(SALON_ID, CITA_ID)).thenThrow(new ReglaNegocioException("COMPLETADA"));

        assertThrows(ReglaNegocioException.class, () -> recordatorioService.generar(SALON_ID, CITA_ID));
        verify(asistenteIA, never()).completar(anyString(), anyString());
        verify(creditosService, never()).consumir(SALON_ID);
    }

    @Test
    void generar_sinCreditos_noLlamaALaIA() {
        when(citaService.datosRecordatorio(SALON_ID, CITA_ID)).thenReturn(datos());
        doThrow(new PagoRequeridoException("sin créditos")).when(creditosService).verificar(SALON_ID);

        assertThrows(PagoRequeridoException.class, () -> recordatorioService.generar(SALON_ID, CITA_ID));
        verify(asistenteIA, never()).completar(anyString(), anyString());
    }

    private DatosRecordatorio datos() {
        return new DatosRecordatorio(CITA_ID, SALON_ID, "Barbería La Navaja", "Andrés Gómez", "3102223344",
                "Estilista: Sara Mejía\nHora: 10:30 a. m.");
    }

    private RespuestaIA respuesta(String texto) {
        return new RespuestaIA(texto, "openai", "modelo-prueba", 200, 40, BigDecimal.ZERO, 300);
    }
}
