package com.devsenior.salon.clientes.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.clientes.dto.ClienteResponse;
import com.devsenior.salon.clientes.model.Cliente;
import com.devsenior.salon.clientes.repository.ClienteRepository;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.model.RolUsuario;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(
            ClienteRepository clienteRepository) {

        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listarClientes(
            UsuarioAutenticado actor) {

        validarDueno(actor);

        return clienteRepository
                .findAllBySalonIdOrderByNombreAsc(
                        actor.salonId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private ClienteResponse toResponse(
            Cliente cliente) {

        return new ClienteResponse(
                cliente.getId(),
                cliente.getNombre(),
                cliente.getTelefono());
    }

    private void validarDueno(
            UsuarioAutenticado actor) {

        if (actor == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        if (actor.rol() != RolUsuario.DUENO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueño puede consultar los clientes");
        }

        if (actor.salonId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }
    }
}