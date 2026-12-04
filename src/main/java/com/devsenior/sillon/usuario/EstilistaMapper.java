package com.devsenior.sillon.usuario;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para convertir entidades {@link Usuario} con rol estilista a DTOs de respuesta.
 */
@Component
public class EstilistaMapper {

    public EstilistaResponse aRespuesta(Usuario estilista) {
        List<String> nombresServicios = estilista.getServicios().stream()
                .map(Servicio::getNombre)
                .toList();
        return new EstilistaResponse(
                estilista.getId(),
                estilista.getNombre(),
                estilista.getEmail(),
                estilista.isActivo(),
                nombresServicios
        );
    }
}
