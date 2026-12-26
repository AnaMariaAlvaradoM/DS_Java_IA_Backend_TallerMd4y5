package com.devsenior.sillon.ia;

import java.util.List;

/** Las instrucciones son nuestras; lo que escribe el cliente va solo en los mensajes. */
public record SolicitudIa(String instrucciones, List<MensajeIa> mensajes) {

    public SolicitudIa {
        if (mensajes.isEmpty()) {
            throw new IllegalArgumentException("La IA necesita al menos un mensaje");
        }
        mensajes = List.copyOf(mensajes);
    }
}
