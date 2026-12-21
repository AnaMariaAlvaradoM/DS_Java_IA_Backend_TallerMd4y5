package com.devsenior.salon.admin.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.admin.dto.AdminSalonResponse;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.model.RolUsuario;

@Service
public class AdminService {

    private final SalonRepository salonRepository;

    public AdminService(
            SalonRepository salonRepository) {

        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminSalonResponse> listarSalones(
            UsuarioAutenticado actor) {

        validarAdmin(actor);

        return salonRepository
                .findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void validarAdmin(
            UsuarioAutenticado actor) {

        if (actor == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        if (actor.rol() != RolUsuario.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el administrador puede consultar todos los salones");
        }
    }

    private AdminSalonResponse toResponse(
            Salon salon) {

        return new AdminSalonResponse(
                salon.getId(),
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                salon.getPlan(),
                salon.getCreditosIa(),
                salon.getFechaCreacion());
    }
}