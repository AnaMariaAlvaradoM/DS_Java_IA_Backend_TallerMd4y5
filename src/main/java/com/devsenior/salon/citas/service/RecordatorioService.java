package com.devsenior.salon.citas.service;

import java.util.Map;

import com.devsenior.salon.citas.dto.DatosRecordatorioCita;
import com.devsenior.salon.citas.dto.RecordatorioResponse;
import com.devsenior.salon.ia.exception.RespuestaIaInvalidaException;
import com.devsenior.salon.ia.model.RespuestaIa;
import com.devsenior.salon.ia.service.AsistenteIa;
import com.devsenior.salon.ia.service.BibliotecaPrompts;
import com.devsenior.salon.ia.service.LectorJsonIa;
import com.devsenior.salon.ia.service.ServicioCreditosIa;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.stereotype.Service;

@Service
public class RecordatorioService {

    private static final String ARCHIVO_PROMPT =
            "recordatorio.txt";

    private static final int MAXIMO_CARACTERES =
            700;

    private final CitaService citaService;
    private final ServicioCreditosIa servicioCreditosIa;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIa asistenteIa;
    private final LectorJsonIa lectorJsonIa;

    public RecordatorioService(
            CitaService citaService,
            ServicioCreditosIa servicioCreditosIa,
            BibliotecaPrompts bibliotecaPrompts,
            AsistenteIa asistenteIa,
            LectorJsonIa lectorJsonIa) {

        this.citaService = citaService;
        this.servicioCreditosIa = servicioCreditosIa;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIa = asistenteIa;
        this.lectorJsonIa = lectorJsonIa;
    }

    public RecordatorioResponse generar(
            Long citaId,
            UsuarioAutenticado actor) {

        /*
         * Paso 1:
         * Validar la cita y preparar los datos verificados.
         *
         * Este método también comprueba:
         * - dueño autenticado;
         * - mismo salón;
         * - cita existente;
         * - estado PENDIENTE o CONFIRMADA.
         */
        DatosRecordatorioCita datos =
                citaService.prepararDatosRecordatorio(
                        citaId,
                        actor);

        /*
         * Paso 2:
         * Verificar el saldo antes de llamar a la IA.
         */
        servicioCreditosIa.verificar(
                datos.salonId());

        /*
         * Paso 3:
         * Cargar el prompt desde resources y reemplazar
         * únicamente los datos verificados por Java.
         */
        String instrucciones =
                bibliotecaPrompts.cargarYReemplazar(
                        ARCHIVO_PROMPT,
                        Map.of(
                                "salon",
                                datos.salonNombre(),
                                "cliente",
                                datos.clienteNombre(),
                                "datos",
                                datos.datos()));

        /*
         * Paso 4:
         * Llamada HTTP a la IA.
         *
         * RecordatorioService no es transaccional,
         * por lo que no mantiene una conexión de base
         * de datos abierta durante esta llamada.
         */
        RespuestaIa respuestaIa =
                asistenteIa.responder(
                        instrucciones,
                        "Genere el borrador del recordatorio "
                                + "siguiendo exactamente las instrucciones.");

        /*
         * Paso 5:
         * La IA ya respondió y los tokens ya se gastaron.
         * Ahora se consume un crédito de forma atómica.
         */
        int creditosRestantes =
                servicioCreditosIa.consumir(
                        datos.salonId());

        /*
         * Paso 6:
         * Leer y validar el JSON devuelto por la IA.
         */

        String mensaje =
                extraerMensaje(
                        respuestaIa.contenido());

        /*
         * Paso 7:
         * Responder con el contrato exacto del PDF.
         */
        return new RecordatorioResponse(
                datos.citaId(),
                datos.clienteTelefono(),
                mensaje,
                creditosRestantes,
                respuestaIa.factura());
    }




    private String extraerMensaje(
            String contenido) {

        try {
            JsonNode json =
                    lectorJsonIa.leerObjeto(
                            contenido);

            lectorJsonIa.exigirClavesExactas(
                    json,
                    "mensaje");

            String mensaje =
                    lectorJsonIa.leerTextoObligatorio(
                            json,
                            "mensaje");

            if (mensaje.length()
                    > MAXIMO_CARACTERES) {

                throw new RespuestaIaInvalidaException(
                        "El mensaje generado por la IA "
                                + "supera los 700 caracteres");
            }

            return mensaje;

        } catch (RespuestaIaInvalidaException exception) {
            throw exception;

        } catch (RuntimeException exception) {

            throw new RespuestaIaInvalidaException(
                    "La IA respondió un recordatorio "
                            + "con formato inválido",
                    exception);
        }
    }
}