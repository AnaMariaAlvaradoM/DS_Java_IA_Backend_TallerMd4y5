package com.devsenior.sillon.cita;

import com.devsenior.sillon.cita.dto.DatosRecordatorio;
import com.devsenior.sillon.cita.dto.RecordatorioIA;
import com.devsenior.sillon.cita.dto.RecordatorioResponse;
import com.devsenior.sillon.ia.AsistenteIA;
import com.devsenior.sillon.ia.BibliotecaPrompts;
import com.devsenior.sillon.ia.CreditoService;
import com.devsenior.sillon.ia.LectorJsonIA;
import com.devsenior.sillon.ia.RespuestaIA;
import com.devsenior.sillon.ia.RespuestaIAInvalidaException;
import com.devsenior.sillon.ia.dto.FacturaIA;

import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RecordatorioService {

    private final CitaService citaService;
    private final CreditoService creditoService;
    private final BibliotecaPrompts bibliotecaPrompts;
    private final AsistenteIA asistenteIA;
    private final LectorJsonIA lectorJsonIA;

    public RecordatorioService(
            CitaService citaService,
            CreditoService creditoService,
            BibliotecaPrompts bibliotecaPrompts,
            AsistenteIA asistenteIA,
            LectorJsonIA lectorJsonIA) {

        this.citaService = citaService;
        this.creditoService = creditoService;
        this.bibliotecaPrompts = bibliotecaPrompts;
        this.asistenteIA = asistenteIA;
        this.lectorJsonIA = lectorJsonIA;
    }

    public RecordatorioResponse generar(
            Long salonId,
            Long citaId) {

        // 1. Validar cita y obtener datos verificados

        DatosRecordatorio datosRecordatorio =
                citaService.obtenerDatosRecordatorio(
                        salonId,
                        citaId
                );

        // 2. Verificar créditos disponibles

        creditoService.verificar(salonId);

        // 3. Cargar prompt

        String instrucciones = bibliotecaPrompts.cargar(
                "recordatorio",
                Map.of(
                        "salon", datosRecordatorio.salon(),
                        "cliente", datosRecordatorio.cliente(),
                        "datos", datosRecordatorio.datos()
                )
        );

        // 4. Llamar al motor de IA

        RespuestaIA respuesta = asistenteIA.completar(
                instrucciones,
                "Genera el recordatorio de la cita."
        );

        // 5. Consumir crédito después de recibir respuesta

        int creditosRestantes =
                creditoService.consumir(salonId);

        // 6. Leer y validar JSON

        RecordatorioIA recordatorio = lectorJsonIA.leer(
                respuesta,
                RecordatorioIA.class
        );

        validarRecordatorio(recordatorio, respuesta);

        // 7. Construir respuesta

        return new RecordatorioResponse(
                datosRecordatorio.citaId(),
                datosRecordatorio.telefonoCliente(),
                recordatorio.mensaje(),
                creditosRestantes,
                FacturaIA.de(respuesta)
        );
    }

    private void validarRecordatorio(
            RecordatorioIA recordatorio,
            RespuestaIA respuesta) {

        if (recordatorio == null
                || recordatorio.mensaje() == null
                || recordatorio.mensaje().isBlank()
                || recordatorio.mensaje().length() > 700) {

            throw new RespuestaIAInvalidaException(
                    respuesta.proveedor(),
                    respuesta.texto()
            );
        }
    }
}