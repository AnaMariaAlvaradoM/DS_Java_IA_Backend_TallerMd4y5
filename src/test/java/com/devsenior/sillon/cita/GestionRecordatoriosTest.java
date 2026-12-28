package com.devsenior.sillon.cita;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.ServicioCreditos;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GestionRecordatoriosTest {

    @Mock
    private ArmadorDatosRecordatorio armador;
    @Mock
    private ServicioCreditos creditos;
    @Mock
    private BibliotecaPrompts prompts;
    @Mock
    private AsistenteIa asistente;

    private GestionRecordatorios gestion;

    @BeforeEach
    void preparar() {
        when(armador.armar(1L, 5L)).thenReturn(new DatosRecordatorio("Barbería La Navaja", "Andrés Gómez",
                "3102223344", "Servicio: Corte clásico (45 minutos)\nEstilista: Sara Mejía"));
        when(prompts.cargar(eq("recordatorio"), anyMap())).thenReturn("instrucciones");
        when(creditos.consumir(1L)).thenReturn(9);
        gestion = new GestionRecordatorios(armador, creditos, prompts, asistente, new LectorJson());
    }

    private void laIaResponde(String json) {
        when(asistente.generar(anyString(), anyString()))
                .thenReturn(new RespuestaIa(json, "gemini", "gemini-2.5-flash", 274, 64, 0.000242, 97));
    }

    @Test
    void respuestaValidaDevuelveElMensajeYLosCreditosRestantes() {
        laIaResponde("{\"mensaje\":\"Hola Andrés, su cita con Sara es a las 10:30 a. m. ¿Nos confirma con SÍ?\"}");

        RecordatorioRespuesta r = gestion.generar(1L, 5L);

        assertTrue(r.mensaje().contains("Sara"));
        assertEquals(9, r.creditosRestantes());
        assertEquals("3102223344", r.telefonoCliente());
        assertEquals("gemini", r.factura().proveedor());
    }

    @Test
    void jsonSinLaClaveMensajeDa502() {
        laIaResponde("{\"otra\":\"cosa\"}");

        assertThrows(PasarelaException.class, () -> gestion.generar(1L, 5L));
    }

    @Test
    void mensajeDemasiadoLargoDa502() {
        laIaResponde("{\"mensaje\":\"" + "a".repeat(701) + "\"}");

        assertThrows(PasarelaException.class, () -> gestion.generar(1L, 5L));
    }

    @Test
    void sinCreditosNoSeLlamaALaIa() {
        doThrow(new PagoRequeridoException("sin créditos")).when(creditos).verificar(1L);

        assertThrows(PagoRequeridoException.class, () -> gestion.generar(1L, 5L));
        verify(asistente, never()).generar(anyString(), anyString());
    }

    @Test
    void citaQueNoSePuedeRecordarNoGastaCreditos() {
        when(armador.armar(1L, 6L)).thenThrow(new ReglaNegocioException("La cita está COMPLETADA"));

        assertThrows(ReglaNegocioException.class, () -> gestion.generar(1L, 6L));
        verify(creditos, never()).consumir(any());
        verify(asistente, never()).generar(anyString(), anyString());
    }
}