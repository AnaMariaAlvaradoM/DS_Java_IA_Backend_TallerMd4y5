package com.devsenior.sillon.cliente;

import com.devsenior.sillon.cliente.dto.ClienteResponse;
import com.devsenior.sillon.compartido.excepcion.SolicitudInvalidaException;
import com.devsenior.sillon.salon.Salon;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso para normalización, búsqueda o creación automática y listado de clientes por salón.
 */
@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final ClienteMapper clienteMapper;

    public ClienteService(ClienteRepository clienteRepository, ClienteMapper clienteMapper) {
        this.clienteRepository = clienteRepository;
        this.clienteMapper = clienteMapper;
    }

    /**
     * Conserva únicamente dígitos y el signo {@code +}; rechaza resultados vacíos como datos inválidos.
     */
    public static String normalizarTelefono(String telefono) {
        if (telefono == null) {
            throw new SolicitudInvalidaException("El teléfono del cliente es obligatorio");
        }
        String normalizado = telefono.replaceAll("[^0-9+]", "");
        if (normalizado.isEmpty()) {
            throw new SolicitudInvalidaException("El teléfono del cliente no contiene dígitos válidos");
        }
        return normalizado;
    }

    @Transactional
    public Cliente buscarOCrear(Salon salon, String nombre, String telefono) {
        String telefonoNormalizado = normalizarTelefono(telefono);
        return clienteRepository.findBySalonIdAndTelefono(salon.getId(), telefonoNormalizado)
                .orElseGet(() -> {
                    Cliente nuevo = new Cliente();
                    nuevo.setNombre(nombre.trim());
                    nuevo.setTelefono(telefonoNormalizado);
                    nuevo.setSalon(salon);
                    return clienteRepository.save(nuevo);
                });
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listarPorSalon(Long salonId) {
        return clienteRepository.findBySalonId(salonId).stream()
                .map(clienteMapper::aRespuesta)
                .toList();
    }
}
