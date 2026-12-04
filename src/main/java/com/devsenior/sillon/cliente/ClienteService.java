package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cliente.dto.ClienteDTO;
import com.devsenior.sillon.salon.Salon;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    /**
     * Busca al cliente por teléfono dentro del salón; si no existe, lo crea. Se llama dentro de la
     * transacción de agendar, después de validar la cita.
     */
    @Transactional
    public Cliente buscarOCrear(Salon salon, String nombre, String telefono) {
        String normalizado = normalizarTelefono(telefono);
        return clienteRepository.findBySalonIdAndTelefono(salon.getId(), normalizado)
                .orElseGet(() -> {
                    Cliente cliente = new Cliente();
                    cliente.setSalon(salon);
                    cliente.setNombre(nombre.trim());
                    cliente.setTelefono(normalizado);
                    return clienteRepository.save(cliente);
                });
    }

    @Transactional(readOnly = true)
    public List<ClienteDTO> listar(Long salonId) {
        return clienteRepository.findBySalonIdOrderByNombreAsc(salonId).stream()
                .map(cliente -> new ClienteDTO(cliente.getId(), cliente.getNombre(), cliente.getTelefono()))
                .toList();
    }

    /**
     * El teléfono se guarda solo con dígitos y el signo +: "310 222 3344" queda 3102223344.
     */
    public static String normalizarTelefono(String telefono) {
        return telefono == null ? "" : telefono.replaceAll("[^0-9+]", "");
    }
}
