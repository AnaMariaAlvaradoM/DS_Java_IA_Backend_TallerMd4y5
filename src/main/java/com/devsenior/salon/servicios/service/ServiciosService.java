package com.devsenior.salon.servicios.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.servicios.dto.CrearServicioRequest;
import com.devsenior.salon.servicios.dto.ServicioResponse;
import com.devsenior.salon.servicios.mapper.ServicoMapper;
import com.devsenior.salon.servicios.model.Servicio;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Service
public class ServiciosService {

    private final ServicioRepository servicioRepository;
    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;

    public ServiciosService(
            ServicioRepository servicioRepository,
            SalonRepository salonRepository,
            UsuarioRepository usuarioRepository) {

        this.servicioRepository =
                servicioRepository;

        this.salonRepository =
                salonRepository;

        this.usuarioRepository =
                usuarioRepository;
    }

    @Transactional
    public ServicioResponse crearServicio(
            CrearServicioRequest request,
            UsuarioAutenticado actor) {

        validarDueno(actor);
        validarRequest(request);

        Salon salon =
                buscarSalon(actor.salonId());

        Servicio servicio = new Servicio();

        aplicarDatos(
                servicio,
                request);

        servicio.setSalon(salon);

        if (request.getActivo() == null) {
            servicio.setActivo(true);
        }

        return ServicoMapper.toResponse(
                servicioRepository.save(servicio));
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listarServicios(
            UsuarioAutenticado actor) {

        validarPuedeListar(actor);

        return servicioRepository
                .findAllBySalonId(
                        actor.salonId())
                .stream()
                .map(ServicoMapper::toResponse)
                .toList();
    }

    @Transactional
    public ServicioResponse actualizarServicio(
            Long servicioId,
            CrearServicioRequest request,
            UsuarioAutenticado actor) {

        validarDueno(actor);
        validarRequest(request);

        Servicio servicio =
                servicioRepository
                        .findByIdAndSalonId(
                                servicioId,
                                actor.salonId())
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Servicio no encontrado"));

        aplicarDatos(
                servicio,
                request);

        return ServicoMapper.toResponse(
                servicioRepository.save(servicio));
    }

    private void aplicarDatos(
            Servicio servicio,
            CrearServicioRequest request) {

        servicio.setNombre(
                request.getNombre().trim());

        servicio.setDescripcion(
                request.getDescripcion() == null
                        ? null
                        : request.getDescripcion().trim());

        servicio.setPrecio(
                request.getPrecio());

        servicio.setDuracionMinutos(
                request.getDuracionMinutos());

        if (request.getActivo() != null) {
            servicio.setActivo(
                    request.getActivo());
        }
    }

    private void validarRequest(
            CrearServicioRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del servicio son obligatorios");
        }

        if (request.getNombre() == null
                || request.getNombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del servicio es obligatorio");
        }

        if (request.getDuracionMinutos() == null
                || request.getDuracionMinutos() < 15
                || request.getDuracionMinutos() > 480) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La duración del servicio debe estar "
                            + "entre 15 y 480 minutos");
        }

        if (request.getPrecio() == null
                || request.getPrecio() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El precio del servicio no es válido");
        }
    }

    private Salon buscarSalon(
            Long salonId) {

        if (salonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }

        return salonRepository
                .findById(salonId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Salón no encontrado"));
    }

    private void validarDueno(
            UsuarioAutenticado actor) {

        validarAutenticado(actor);

        if (actor.rol() != RolUsuario.DUENO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes crear servicios");
        }
        validarSalon(actor);
    }

    private void validarPuedeListar(
            UsuarioAutenticado actor) {

        validarAutenticado(actor);

        if (actor.rol() != RolUsuario.DUENO
                && actor.rol() != RolUsuario.ESTILISTA) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No puedes consultar los servicios");
        }

        validarSalon(actor);
    }

    private void validarAutenticado(
            UsuarioAutenticado actor) {

        if (actor == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }
    }

    private void validarSalon(
            UsuarioAutenticado actor) {

        if (actor.salonId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }
    }
}