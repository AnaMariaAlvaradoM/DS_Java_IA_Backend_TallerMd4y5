package com.devsenior.sillon.auth;

import org.hibernate.exception.DataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Registra un salón aunque otro con el mismo nombre se registre a la vez: los dos calculan el mismo slug y la base
 * de datos rechaza el segundo. No abre transacción, porque cada intento necesita una nueva para ver el slug ocupado.
 */
@Service
public class RegistroServicio {

    private static final Logger log = LoggerFactory.getLogger(RegistroServicio.class);
    private static final int INTENTOS = 10;

    private final AuthServicio authServicio;

    public RegistroServicio(AuthServicio authServicio) {
        this.authServicio = authServicio;
    }

    /** Si lo repetido era el correo, el siguiente intento lo encuentra y responde 409. */
    public AuthRespuesta registrar(RegistroPeticion peticion) {
        for (int intento = 1; intento < INTENTOS; intento++) {
            try {
                return authServicio.registrar(peticion);
            } catch (DataIntegrityViolationException | ConcurrencyFailureException ex) {
                if (ex.getCause() instanceof DataException) {
                    // El dato no es válido para la base: repetirlo no cambia nada
                    throw ex;
                }
                log.warn("Otro registro ocupó el mismo dato. Intento {}", intento);
            }
        }
        return authServicio.registrar(peticion);
    }
}
