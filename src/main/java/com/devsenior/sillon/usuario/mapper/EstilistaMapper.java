package com.devsenior.sillon.usuario.mapper;

import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.servicio.model.Servicio;
import com.devsenior.sillon.usuario.dto.RespuestaEstilista;
import com.devsenior.sillon.usuario.dto.SolicitudEstilista;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Conversor entre DTOs de estilista y la entidad {@link Usuario}.
 */
@Component
public class EstilistaMapper {

    public Usuario aEntidad(
            SolicitudEstilista solicitud,
            Salon salon,
            String correoNormalizado,
            String passwordHash,
            Set<Servicio> servicios
    ) {
        Usuario estilista = new Usuario();
        estilista.setNombre(solicitud.nombre().trim());
        estilista.setEmail(correoNormalizado);
        estilista.setPasswordHash(passwordHash);
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        estilista.setServicios(servicios);
        return estilista;
    }

    public RespuestaEstilista aRespuesta(Usuario estilista) {
        List<String> nombresServicios = estilista.getServicios().stream()
                .map(Servicio::getNombre)
                .sorted()
                .toList();

        return new RespuestaEstilista(
                estilista.getId(),
                estilista.getNombre(),
                estilista.getEmail(),
                estilista.isActivo(),
                nombresServicios
        );
    }
}
