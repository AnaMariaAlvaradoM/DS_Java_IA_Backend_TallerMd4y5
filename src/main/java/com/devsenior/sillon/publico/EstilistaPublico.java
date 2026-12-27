package com.devsenior.sillon.publico;

import java.util.List;

import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Usuario;

/** Lo que un cliente puede ver de un estilista: nunca su correo. */
public record EstilistaPublico(Long id, String nombre, List<Long> servicioIds) {

    static EstilistaPublico de(Usuario estilista) {
        return new EstilistaPublico(estilista.getId(), estilista.getNombre(), estilista.getServicios().stream()
                .filter(Servicio::isActivo)
                .map(Servicio::getId)
                .sorted()
                .toList());
    }
}
