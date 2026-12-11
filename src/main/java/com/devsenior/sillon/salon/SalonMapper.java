package com.devsenior.sillon.salon;

import com.devsenior.sillon.salon.dto.SalonResponse;
import com.devsenior.sillon.salon.dto.ConfiguracionSalonResponse;

import org.springframework.stereotype.Component;

@Component
public class SalonMapper {

    public SalonResponse toResponse(Salon salon) {

        return new SalonResponse(
                salon.getId(),
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                salon.getPlan(),
                salon.getCreditosIa(),
                toConfiguracionResponse(salon.getConfiguracion()),
                salon.getFechaCreacion()
        );
    }

    private ConfiguracionSalonResponse toConfiguracionResponse(
            ConfiguracionSalon configuracion) {

        return new ConfiguracionSalonResponse(
                configuracion.getHoraApertura(),
                configuracion.getHoraCierre(),
                configuracion.isAbreDomingos(),
                configuracion.getIntervaloMinutos()
        );
    }
}