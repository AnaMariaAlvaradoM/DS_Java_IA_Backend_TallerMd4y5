package com.devsenior.sillon.cliente.service;

import com.devsenior.sillon.cliente.dto.RespuestaCliente;
import com.devsenior.sillon.cliente.mapper.ClienteMapper;
import com.devsenior.sillon.cliente.model.Cliente;
import com.devsenior.sillon.cliente.repository.ClienteRepository;
import com.devsenior.sillon.compartido.excepcion.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.Salon;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Casos de uso para consultar clientes del salón y buscar o crear por teléfono normalizado.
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
     * Lista los clientes pertenecientes al salón ordenados por nombre.
     */
    @Transactional(readOnly = true)
    public List<RespuestaCliente> listar(Long salonId) {
        if (salonId == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        return clienteRepository.findBySalonIdOrderByNombreAsc(salonId).stream()
                .map(clienteMapper::aRespuesta)
                .toList();
    }

    /**
     * Busca un cliente por salón y teléfono normalizado; si no existe, lo crea.
     */
    @Transactional
    public Cliente buscarOCrear(Salon salon, String nombre, String telefono) {
        if (salon == null || salon.getId() == null) {
            throw new RecursoNoEncontradoException("Salón no encontrado.");
        }
        String telefonoNormalizado = normalizarTelefono(telefono);
        if (telefonoNormalizado.isEmpty() || telefonoNormalizado.equals("+")) {
            throw new ReglaDeNegocioException("El teléfono del cliente debe contener dígitos.");
        }

        return clienteRepository.findBySalonIdAndTelefono(salon.getId(), telefonoNormalizado)
                .orElseGet(() -> {
                    Cliente nuevo = new Cliente();
                    nuevo.setSalon(salon);
                    nuevo.setNombre(nombre != null ? nombre.trim() : "");
                    nuevo.setTelefono(telefonoNormalizado);
                    return clienteRepository.save(nuevo);
                });
    }

    /**
     * Conserva únicamente dígitos y el signo '+' del número telefónico.
     */
    public static String normalizarTelefono(String telefono) {
        if (telefono == null) {
            return "";
        }
        return telefono.replaceAll("[^0-9+]", "");
    }
}
