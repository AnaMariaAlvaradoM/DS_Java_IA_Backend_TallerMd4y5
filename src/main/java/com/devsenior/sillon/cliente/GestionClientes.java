package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.salon.SalonRepositorio;

@Service
public class GestionClientes {

    private final ClienteRepositorio clientes;
    private final SalonRepositorio salones;

    public GestionClientes(ClienteRepositorio clientes, SalonRepositorio salones) {
        this.clientes = clientes;
        this.salones = salones;
    }

    /** Busca el cliente por teléfono dentro del salón; si no existe, lo crea. */
    @Transactional
    public Cliente buscarOCrear(Long salonId, String nombre, String telefono) {
        String telefonoLimpio = normalizarTelefono(telefono);
        return clientes.findBySalonIdAndTelefono(salonId, telefonoLimpio).orElseGet(() -> {
            Cliente nuevo = new Cliente();
            nuevo.setSalon(salones.getReferenceById(salonId));
            nuevo.setNombre(nombre.trim());
            nuevo.setTelefono(telefonoLimpio);
            return clientes.save(nuevo);
        });
    }

    @Transactional(readOnly = true)
    public List<ClienteRespuesta> listar(Long salonId) {
        return clientes.findBySalonIdOrderById(salonId).stream()
                .map(c -> new ClienteRespuesta(c.getId(), c.getNombre(), c.getTelefono())).toList();
    }

    public String normalizarTelefono(String telefono) {
        return telefono.replaceAll("[^0-9+]", "");
    }
}