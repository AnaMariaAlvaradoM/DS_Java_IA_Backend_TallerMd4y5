package com.devsenior.sillon.salon;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record SalonRespuesta(
        Long id,
        String nombre,
        String slug,
        String ciudad,
        String direccion,
        String telefono,
        Plan plan,
        int creditosIa,
        ConfiguracionRespuesta configuracion,
        LocalDateTime fechaCreacion) {

    public record ConfiguracionRespuesta(
            LocalTime horaApertura,
            LocalTime horaCierre,
            boolean abreDomingos,
            int intervaloMinutos) {
    }

    public static SalonRespuesta de(Salon s) {
        ConfiguracionSalon c = s.getConfiguracion();
        return new SalonRespuesta(s.getId(), s.getNombre(), s.getSlug(), s.getCiudad(), s.getDireccion(),
                s.getTelefono(), s.getPlan(), s.getCreditosIa(),
                new ConfiguracionRespuesta(c.getHoraApertura(), c.getHoraCierre(), c.isAbreDomingos(),
                        c.getIntervaloMinutos()),
                s.getFechaCreacion());
    }
}
