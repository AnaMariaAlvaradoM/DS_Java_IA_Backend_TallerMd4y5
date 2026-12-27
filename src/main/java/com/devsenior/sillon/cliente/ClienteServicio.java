package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.salon.Salon;

@Service
public class ClienteServicio {

    private final ClienteRepository clienteRepository;

    public ClienteServicio(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteRespuesta> listar(Long salonId) {
        return clienteRepository.findBySalonIdOrderByNombreAscIdAsc(salonId).stream()
                .map(ClienteRespuesta::de)
                .toList();
    }

    /**
     * Busca al cliente por su teléfono dentro del salón y lo crea si no existe. Si ya existe, conserva el
     * nombre guardado: una reserva en línea no puede cambiar los datos de un cliente.
     */
    @Transactional
    public Cliente buscarOCrear(Salon salon, String nombre, String telefono) {
        String normalizado = normalizar(telefono);
        return clienteRepository.findBySalonIdAndTelefono(salon.getId(), normalizado)
                .orElseGet(() -> clienteRepository.save(new Cliente(nombre.strip(), normalizado, salon)));
    }

    /** Deja solo dígitos y "+", para que "300 111 2233" y "300-111-2233" sean la misma persona. */
    private static String normalizar(String telefono) {
        return telefono.replaceAll("[^0-9+]", "");
    }
}
