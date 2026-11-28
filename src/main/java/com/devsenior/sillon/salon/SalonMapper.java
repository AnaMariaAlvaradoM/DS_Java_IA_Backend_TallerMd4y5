package com.devsenior.sillon.salon;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.salon.dto.ConfiguracionDTO;
import com.devsenior.sillon.salon.dto.SalonDTO;

@Component
public class SalonMapper {

    public SalonDTO aDTO(Salon salon) {
        return new SalonDTO(salon.getId(), salon.getNombre(), salon.getSlug(), salon.getCiudad(),
                salon.getDireccion(), salon.getTelefono(), salon.getPlan(), salon.getCreditosIa(),
                aDTO(salon.getConfiguracion()), salon.getFechaCreacion());
    }

    public ConfiguracionDTO aDTO(ConfiguracionSalon configuracion) {
        return new ConfiguracionDTO(configuracion.getHoraApertura(), configuracion.getHoraCierre(),
                configuracion.isAbreDomingos(), configuracion.getIntervaloMinutos());
    }
}
