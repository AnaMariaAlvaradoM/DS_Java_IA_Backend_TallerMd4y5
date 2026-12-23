package com.devsenior.sillon.salon.dto;

import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Datos públicos/internos del salón expuestos al dueño autenticado.
 */
public record RespuestaSalon(
        Long id,
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        Plan plan,
        int creditosIa,
        RespuestaConfiguracionSalon configuracion,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime fechaCreacion
) {
    public static RespuestaSalon desde(Salon salon) {
        return new RespuestaSalon(
                salon.getId(),
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                salon.getPlan(),
                salon.getCreditosIa(),
                RespuestaConfiguracionSalon.desde(salon.getConfiguracion()),
                salon.getFechaCreacion()
        );
    }
}
