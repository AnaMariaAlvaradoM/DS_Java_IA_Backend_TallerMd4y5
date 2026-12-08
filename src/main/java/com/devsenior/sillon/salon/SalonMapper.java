package com.devsenior.sillon.salon;

import org.springframework.stereotype.Component;

@Component
public class SalonMapper {

    public SalonResponse toResponse(Salon salon) {
        return new SalonResponse(salon.getId(), salon.getNombre(), salon.getSlug(), salon.getCiudad(),
                salon.getDireccion(), salon.getTelefono(), salon.getPlan(), salon.getCreditosIa(),
                toConfiguracion(salon.getConfiguracion()), salon.getFechaCreacion());
    }

    public ConfiguracionSalonResponse toConfiguracion(ConfiguracionSalon configuracion) {
        return new ConfiguracionSalonResponse(configuracion.getHoraApertura(), configuracion.getHoraCierre(),
                configuracion.isAbreDomingos(), configuracion.getIntervaloMinutos());
    }
}
