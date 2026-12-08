package com.devsenior.sillon.cliente;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final SalonRepository salonRepository;
    private final ClienteMapper clienteMapper;

    public ClienteService(ClienteRepository clienteRepository,
                          SalonRepository salonRepository,
                          ClienteMapper clienteMapper) {
        this.clienteRepository = clienteRepository;
        this.salonRepository = salonRepository;
        this.clienteMapper = clienteMapper;
    }

    @Transactional
    public Cliente buscarOCrear(Long salonId, String nombre, String telefono) {
        String telefonoNormalizado = normalizarTelefono(telefono);
        Optional<Cliente> existente = clienteRepository.findBySalonIdAndTelefono(salonId, telefonoNormalizado);
        if (existente.isPresent()) {
            return existente.get();
        }

        Salon salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el salón"));
        Cliente cliente = new Cliente(salon, nombre.trim(), telefonoNormalizado);
        return clienteRepository.save(cliente);
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar(Long salonId) {
        return clienteRepository.findBySalonIdOrderByNombreAsc(salonId).stream()
                .map(clienteMapper::toResponse)
                .toList();
    }

    public String normalizarTelefono(String telefono) {
        return telefono == null ? null : telefono.replaceAll("[^0-9+]", "");
    }
}
