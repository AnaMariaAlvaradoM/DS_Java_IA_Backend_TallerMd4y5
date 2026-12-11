package com.devsenior.sillon.usuario;

import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class EstilistaMapper {

    public EstilistaResponse toResponse(Usuario usuario) {

        return new EstilistaResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.isActivo(),
                usuario.getServicios()
                        .stream()
                        .map(Servicio::getNombre)
                        .toList()
        );
    }

    public Usuario toEntity(
            EstilistaRequest request,
            String emailNormalizado,
            String passwordCodificada,
            Salon salon,
            Set<Servicio> servicios) {

        Usuario usuario = new Usuario(
                request.nombre(),
                emailNormalizado,
                passwordCodificada,
                Rol.ESTILISTA,
                true,
                salon
        );

        usuario.setServicios(servicios);

        return usuario;
    }
}