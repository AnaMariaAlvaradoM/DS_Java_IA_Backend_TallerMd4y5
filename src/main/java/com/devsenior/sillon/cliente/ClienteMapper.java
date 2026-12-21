package com.devsenior.sillon.cliente;

import com.devsenior.sillon.cliente.dto.ClienteResponse;
import org.springframework.stereotype.Component;

/**
 * Mapper propio para convertir entidades {@link Cliente} a DTOs de respuesta.
 */
@Component
public class ClienteMapper {

    public ClienteResponse aRespuesta(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTelefono()
        );
    }
}
