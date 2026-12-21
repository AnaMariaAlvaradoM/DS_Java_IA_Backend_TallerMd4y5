package com.devsenior.salon.salon.service;

import java.time.LocalTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.auth.dto.RegistroSalonRequest;
import com.devsenior.salon.common.exeption.ResourceNotFoundException;
import com.devsenior.salon.salon.dto.ConfiguracionSalonRequest;
import com.devsenior.salon.salon.dto.ConfiguracionSalonResponse;
import com.devsenior.salon.salon.dto.SalonResponse;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.model.Usuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;

@Service
public class SalonService {

    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;

    public SalonService(
            SalonRepository salonRepository,
            UsuarioRepository usuarioRepository) {

        this.salonRepository = salonRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public SalonResponse obtenerMiSalon(
            Long salonId) {

        Salon salon = buscarSalon(salonId);

        return toResponse(salon);
    }

    @Transactional
    public SalonResponse actualizarConfiguracion(
            Long salonId,
            ConfiguracionSalonRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "La configuración del salón es obligatoria");
        }

        if (request.horaApertura() == null
                || request.horaCierre() == null
                || request.abreDomingos() == null
                || request.intervaloMinutos() == null) {

            throw new IllegalArgumentException(
                    "Todos los campos de configuración son obligatorios");
        }

        if (!request.horaApertura()
                .isBefore(request.horaCierre())) {

            throw new IllegalStateException(
                    "La hora de apertura debe ser anterior "
                            + "a la hora de cierre");
        }

        if (request.intervaloMinutos() < 15
                || request.intervaloMinutos() > 60) {

            throw new IllegalArgumentException(
                    "El intervalo de agenda debe estar "
                            + "entre 15 y 60 minutos");
        }

        Salon salon = buscarSalon(salonId);

        salon.setHoraApertura(
                request.horaApertura());

        salon.setHoraCierre(
                request.horaCierre());

        salon.setAbreDomingos(
                request.abreDomingos());

        salon.setIntervaloAgendaMinutos(
                request.intervaloMinutos());

        Salon salonActualizado =
                salonRepository.save(salon);

        return toResponse(salonActualizado);
    }

    private Salon buscarSalon(
            Long salonId) {

        if (salonId == null || salonId <= 0) {
            throw new ResourceNotFoundException(
                    "Salón no encontrado");
        }

        return salonRepository
                .findById(salonId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Salón no encontrado"));
    }

    private SalonResponse toResponse(
            Salon salon) {

        ConfiguracionSalonResponse configuracion =
                new ConfiguracionSalonResponse(
                        salon.getHoraApertura(),
                        salon.getHoraCierre(),
                        salon.getAbreDomingos(),
                        salon.getIntervaloAgendaMinutos());

        return new SalonResponse(
                salon.getId(),
                salon.getNombre(),
                salon.getSlug(),
                salon.getCiudad(),
                salon.getDireccion(),
                salon.getTelefono(),
                salon.getPlan(),
                salon.getCreditosIa(),
                configuracion,
                salon.getFechaCreacion());
    }

    /*
     * Método anterior conservado temporalmente para evitar
     * romper referencias existentes mientras se migra el
     * controlador a /api/salon.
     */
    @Transactional
    public Salon crearSalon(
            RegistroSalonRequest request,
            UsuarioAutenticado actor) {

        Usuario usuario = usuarioRepository
                .findById(actor.id())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Usuario no encontrado"));

        if (usuario.getSalon() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El usuario ya tiene un salón asociado");
        }

        Salon salon = new Salon();

        salon.setNombre(
                request.getNombreSalon().trim());

        salon.setSlug(
                generarSlugUnico(
                        request.getNombreSalon()));

        salon.setHoraApertura(
                LocalTime.of(8, 0));

        salon.setHoraCierre(
                LocalTime.of(19, 0));

        salon.setIntervaloAgendaMinutos(30);
        salon.setAbreDomingos(false);

        salon = salonRepository.save(salon);

        usuario.setNombre(
                request.getNombreDueno().trim());

        usuario.setApellido(
                request.getApellidoDueno().trim());

        usuario.setSalon(salon);

        usuarioRepository.save(usuario);

        return salon;
    }

    private String generarSlugUnico(
            String nombreSalon) {

        String slugBase =
                Salon.generarSlugBase(nombreSalon);

        String slug = slugBase;
        int sufijo = 2;

        while (salonRepository.existsBySlug(slug)) {
            slug = slugBase + "-" + sufijo++;
        }

        return slug;
    }
}