package com.devsenior.sillon.usuario;

import java.util.List;

import com.devsenior.sillon.servicio.Servicio;

/** Muestra los nombres de los servicios y nunca la contraseña. */
public record EstilistaRespuesta(Long id, String nombre, String email, boolean activo, List<String> servicios) {

    static EstilistaRespuesta de(Usuario estilista) {
        return new EstilistaRespuesta(estilista.getId(), estilista.getNombre(), estilista.getEmail(),
                estilista.isActivo(), estilista.getServicios().stream().map(Servicio::getNombre).sorted().toList());
    }
}
