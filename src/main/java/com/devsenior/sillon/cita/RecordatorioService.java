package com.devsenior.sillon.cita;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.RespuestaIaInvalidaException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.CreditoService;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.MensajeIa;
import com.devsenior.sillon.ia.RespuestaProveedor;

import tools.jackson.databind.JsonNode;

@Service
public class RecordatorioService {

    private static final int MAX_CARACTERES_MENSAJE = 700;

    private final CitaService citaService;
    private final CreditoService creditoService;
    private final AsistenteIa asistenteIa;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final LectorJson lectorJson;

    public RecordatorioService(CitaService citaService,
                               CreditoService creditoService,
                               AsistenteIa asistenteIa,
                               BibliotecaPrompts bibliotecaPrompts,
                               LectorJson lectorJson) {
        this.citaService = citaService;
        this.creditoService = creditoService;
        this.asistenteIa = asistenteIa;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.lectorJson = lectorJson;
    }

    public RecordatorioResponse generar(Long salonId, Long citaId) {
        DatosRecordatorio datos = citaService.datosRecordatorio(salonId, citaId);
        creditoService.verificar(salonId);

        String prompt = bibliotecaPrompts.renderizar("recordatorio", Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.datos()));

        RespuestaProveedor respuesta = asistenteIa.responder(List.of(
                MensajeIa.sistema(prompt),
                MensajeIa.usuario("Redacta el recordatorio para esta cita.")));

        int creditosRestantes = creditoService.consumir(salonId);

        JsonNode json = lectorJson.leer(respuesta.contenido());
        String mensaje = json.path("mensaje").asString("").strip();
        if (mensaje.isBlank()) {
            throw new RespuestaIaInvalidaException("La IA no devolvió el mensaje del recordatorio");
        }
        if (mensaje.length() > MAX_CARACTERES_MENSAJE) {
            throw new RespuestaIaInvalidaException(
                    "El mensaje del recordatorio supera los " + MAX_CARACTERES_MENSAJE + " caracteres");
        }

        return new RecordatorioResponse(datos.citaId(), datos.telefonoCliente(), mensaje,
                creditosRestantes, respuesta.factura());
    }
}
