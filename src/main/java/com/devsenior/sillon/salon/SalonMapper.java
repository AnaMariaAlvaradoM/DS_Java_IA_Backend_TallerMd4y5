package com.devsenior.sillon.salon;

import com.devsenior.sillon.salon.dto.ConfiguracionSalonDto;
import com.devsenior.sillon.salon.dto.SalonResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para convertir entidades {@link Salon} a DTOs de respuesta.
 */
@Component
public class SalonMapper {

    public SalonResponse aRespuesta(Salon salon) {
        ConfiguracionSalon config = salon.getConfiguracion();
        ConfiguracionSalonDto configDto = config == null ? null : new ConfiguracionSalonDto(
                config.getHoraApertura(),
                config.getHoraCierre(),
                config.isAbreDomingos(),
                config.getIntervaloMinutos()
        );
        return new SalonResponse(
                salon.getId(),
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                salon.getPlan(),
                salon.getCreditosIa(),
                configDto,
                salon.getFechaCreacion()
        );
    }
}
