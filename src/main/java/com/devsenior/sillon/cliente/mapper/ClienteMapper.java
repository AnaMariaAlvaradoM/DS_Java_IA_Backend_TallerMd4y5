package com.devsenior.sillon.cliente.mapper;

import com.devsenior.sillon.cliente.dto.RespuestaCliente;
import com.devsenior.sillon.cliente.model.Cliente;
import org.springframework.stereotype.Component;

/**
 * Conversor de la entidad {@link Cliente} a DTOs de respuesta.
 */
@Component
public class ClienteMapper {

    public RespuestaCliente aRespuesta(Cliente cliente) {
        return new RespuestaCliente(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTelefono()
        );
    }
}
