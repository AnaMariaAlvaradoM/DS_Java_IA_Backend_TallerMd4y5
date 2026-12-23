package com.devsenior.salon.chat.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.devsenior.salon.chat.dto.SolicitudContactoResponse;
import com.devsenior.salon.chat.model.SolicitudContacto;
import com.devsenior.salon.chat.service.SolicitudContactoService;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.model.RolUsuario;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/solicitudes")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "8 Solicitudes",
        description = "Consulta y atención de solicitudes de contacto"
)
public class SolicitudContactoController {

    private final SolicitudContactoService solicitudContactoService;

    public SolicitudContactoController(
            SolicitudContactoService solicitudContactoService) {

        this.solicitudContactoService =
                solicitudContactoService;
    }

    @GetMapping
    public List<SolicitudContactoResponse> listar(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        validarDueno(actor);

        return solicitudContactoService
                .listarPorSalon(actor.salonId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PatchMapping("/{id}/atendida")
    public SolicitudContactoResponse marcarAtendida(
            @PathVariable
            Long id,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        validarDueno(actor);

        SolicitudContacto solicitud =
                solicitudContactoService
                        .marcarAtendida(
                                id,
                                actor.salonId());

        return toResponse(solicitud);
    }

    private void validarDueno(
            UsuarioAutenticado actor) {

        if (actor == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        if (actor.rol() != RolUsuario.DUENO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueño puede gestionar solicitudes");
        }

        if (actor.salonId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }
    }

    private SolicitudContactoResponse toResponse(
            SolicitudContacto solicitud) {

        return new SolicitudContactoResponse(
                solicitud.getId(),
                solicitud.getClienteNombre(),
                solicitud.getClienteContacto(),
                solicitud.getMensajes(),
                solicitud.getMotivo(),
                solicitud.getEstado(),
                solicitud.getFechaCreacion());
    }
}