package com.devsenior.sillon.cliente;

import com.devsenior.sillon.cliente.dto.ClienteResponse;
import com.devsenior.sillon.salon.Salon;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteMapper clienteMapper;

    public ClienteService(
            ClienteRepository clienteRepository,
            ClienteMapper clienteMapper) {

        this.clienteRepository = clienteRepository;
        this.clienteMapper = clienteMapper;
    }

    @Transactional
    public Cliente buscarOCrear(
            String nombre, String telefono, Salon salon) {

        String telefonoNormalizado = normalizarTelefono(telefono);

        return clienteRepository
                .findBySalonIdAndTelefono(
                        salon.getId(), telefonoNormalizado)
                .orElseGet(() -> {

                    Cliente cliente = new Cliente(
                            nombre,
                            telefonoNormalizado,
                            salon
                    );

                    return clienteRepository.save(cliente);
                });
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listarClientes(Long salonId) {

        return clienteRepository.findBySalonId(salonId)
                .stream()
                .map(clienteMapper::toResponse)
                .toList();
    }

    private String normalizarTelefono(String telefono) {

        return telefono.replaceAll("[^0-9+]", "");
    }
}