package com.devsenior.salon.ia.service;

import com.devsenior.salon.ia.exception.ProveedorIaNoDisponibleException;
import com.devsenior.salon.ia.model.RespuestaIa;
import com.devsenior.salon.ia.provider.ProveedorClaude;
import com.devsenior.salon.ia.provider.ProveedorOpenAiCompatible;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AsistenteIa {

    private static final Logger log =
            LoggerFactory.getLogger(
                    AsistenteIa.class);

    private final ProveedorOpenAiCompatible proveedorPrincipal;
    private final ProveedorClaude proveedorRespaldo;

    public AsistenteIa(
            ProveedorOpenAiCompatible proveedorPrincipal,
            ProveedorClaude proveedorRespaldo) {

        this.proveedorPrincipal = proveedorPrincipal;
        this.proveedorRespaldo = proveedorRespaldo;
    }

    public RespuestaIa responder(
            String instrucciones,
            String mensaje) {

        validarEntrada(
                instrucciones,
                mensaje);

        RuntimeException errorPrincipal;

        try {
            return proveedorPrincipal.responder(
                    instrucciones,
                    mensaje);

        } catch (RuntimeException exception) {

            errorPrincipal = exception;

            log.error(
                    "Falló el proveedor principal de IA: {}",
                    exception.getMessage());
        }

        try {
            return proveedorRespaldo.responder(
                    instrucciones,
                    mensaje);

        } catch (RuntimeException errorRespaldo) {

            log.error(
                    "Falló el proveedor de respaldo de IA: {}",
                    errorRespaldo.getMessage());

            ProveedorIaNoDisponibleException errorFinal =
                    new ProveedorIaNoDisponibleException(
                            "Ningún proveedor de IA está disponible",
                            errorRespaldo);

            errorFinal.addSuppressed(
                    errorPrincipal);

            throw errorFinal;
        }
    }

    private void validarEntrada(
            String instrucciones,
            String mensaje) {

        if (instrucciones == null
                || instrucciones.isBlank()) {

            throw new IllegalArgumentException(
                    "Las instrucciones para la IA son obligatorias");
        }

        if (mensaje == null
                || mensaje.isBlank()) {

            throw new IllegalArgumentException(
                    "El mensaje para la IA es obligatorio");
        }
    }
}