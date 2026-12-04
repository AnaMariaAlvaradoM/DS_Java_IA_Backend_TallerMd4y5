package com.devsenior.sillon.usuario;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.dto.EstilistaDTO;

@Component
public class UsuarioMapper {

    public EstilistaDTO aEstilistaDTO(Usuario estilista) {
        return new EstilistaDTO(estilista.getId(), estilista.getNombre(), estilista.getEmail(),
                estilista.isActivo(), estilista.getServicios().stream().map(Servicio::getNombre).toList());
    }
}
