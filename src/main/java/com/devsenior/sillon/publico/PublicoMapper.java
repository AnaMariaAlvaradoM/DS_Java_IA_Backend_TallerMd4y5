package com.devsenior.sillon.publico;

import com.devsenior.sillon.publico.dto.CatalogoPublicoResponse;
import com.devsenior.sillon.publico.dto.EstilistaPublicoDto;
import com.devsenior.sillon.publico.dto.ServicioPublicoDto;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Usuario;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para construir las respuestas públicas del salón sin exponer datos internos.
 */
@Component
public class PublicoMapper {

    public ServicioPublicoDto aServicioPublico(Servicio servicio) {
        return new ServicioPublicoDto(
                servicio.getId(),
                servicio.getNombre(),
                servicio.getDescripcion(),
                servicio.getDuracionMinutos(),
                servicio.getPrecio()
        );
    }

    public EstilistaPublicoDto aEstilistaPublico(Usuario estilista, Set<Long> idsServiciosActivos) {
        List<Long> servicioIds = estilista.getServicios().stream()
                .map(Servicio::getId)
                .filter(idsServiciosActivos::contains)
                .toList();
        return new EstilistaPublicoDto(
                estilista.getId(),
                estilista.getNombre(),
                servicioIds
        );
    }

    public CatalogoPublicoResponse aCatalogoPublico(
            Salon salon,
            String horario,
            List<ServicioPublicoDto> servicios,
            List<EstilistaPublicoDto> estilistas
    ) {
        return new CatalogoPublicoResponse(
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                horario,
                servicios,
                estilistas
        );
    }
}
