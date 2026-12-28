package com.devsenior.sillon.cita;

import java.util.Map;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.PasarelaException;
import com.devsenior.sillon.ia.AsistenteIa;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.Factura;
import com.devsenior.sillon.ia.LectorJson;
import com.devsenior.sillon.ia.RespuestaIa;
import com.devsenior.sillon.ia.ServicioCreditos;

@Service
public class GestionRecordatorios {

    private static final int MAXIMO_CARACTERES = 700;

    private final ArmadorDatosRecordatorio armador;
    private final ServicioCreditos creditos;
    private final BibliotecaPrompts prompts;
    private final AsistenteIa asistente;
    private final LectorJson lector;

    public GestionRecordatorios(ArmadorDatosRecordatorio armador, ServicioCreditos creditos,
                                BibliotecaPrompts prompts, AsistenteIa asistente, LectorJson lector) {
        this.armador = armador;
        this.creditos = creditos;
        this.prompts = prompts;
        this.asistente = asistente;
        this.lector = lector;
    }

    public RecordatorioRespuesta generar(Long salonId, Long citaId) {
        // 1. Lo que no depende de la IA: la cita existe y se puede recordar (404, 409)
        DatosRecordatorio datos = armador.armar(salonId, citaId);

        // 2. Créditos (402): si no hay, la IA no se llama
        creditos.verificar(salonId);

        // 3. Prompt y llamada a la IA (503 si ningún proveedor responde)
        String instrucciones = prompts.cargar("recordatorio", Map.of(
                "salon", datos.salon(),
                "cliente", datos.cliente(),
                "datos", datos.lineas()));
        RespuestaIa respuesta = asistente.generar(instrucciones, "Redacta el borrador del recordatorio.");

        // 4. La IA ya respondió: los tokens ya se gastaron, se cobra el crédito
        int restantes = creditos.consumir(salonId);

        // 5. Leer y validar el JSON (502)
        Map<String, Object> json = lector.leerObjeto(respuesta.texto());
        String mensaje = lector.texto(json, "mensaje");
        if (mensaje == null || mensaje.isBlank() || mensaje.length() > MAXIMO_CARACTERES) {
            throw new PasarelaException("La IA no devolvió un mensaje de recordatorio válido");
        }

        // 6. Responder
        return new RecordatorioRespuesta(citaId, datos.telefono(), mensaje.trim(), restantes,
                Factura.de(respuesta));
    }
}
