package com.devsenior.sillon.cita;

import java.time.LocalDateTime;

public record CitaRespuesta(Long id, LocalDateTime inicio, LocalDateTime fin, EstadoCita estado, OrigenCita origen,
        int precio, Long servicioId, String servicioNombre, Long estilistaId, String estilistaNombre,
        String clienteNombre, String clienteTelefono, String nota, LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion) {

    static CitaRespuesta de(Cita cita) {
        return new CitaRespuesta(cita.getId(), cita.getInicio(), cita.getFin(), cita.getEstado(), cita.getOrigen(),
                cita.getPrecio(), cita.getServicio().getId(), cita.getServicio().getNombre(),
                cita.getEstilista().getId(), cita.getEstilista().getNombre(), cita.getCliente().getNombre(),
                cita.getCliente().getTelefono(), cita.getNota(), cita.getFechaCreacion(),
                cita.getFechaActualizacion());
    }

    /** La misma respuesta, pero con el nombre que escribió quien reserva. */
    CitaRespuesta conClienteNombre(String nombre) {
        return new CitaRespuesta(id, inicio, fin, estado, origen, precio, servicioId, servicioNombre, estilistaId,
                estilistaNombre, nombre, clienteTelefono, nota, fechaCreacion, fechaActualizacion);
    }
}
