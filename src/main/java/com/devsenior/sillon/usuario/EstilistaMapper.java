package com.devsenior.sillon.usuario;

import java.util.List;

import org.springframework.stereotype.Component;

import com.devsenior.sillon.servicio.Servicio;

@Component
public class EstilistaMapper {

    public EstilistaResponse toResponse(Usuario estilista) {
        List<String> servicios = estilista.getServicios().stream()
                .map(Servicio::getNombre)
                .sorted()
                .toList();
        return new EstilistaResponse(estilista.getId(), estilista.getNombre(), estilista.getEmail(),
                estilista.isActivo(), servicios);
    }
}
