package com.devsenior.sillon.chat;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.ConfiguracionSwagger;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "8 Solicitudes")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class SolicitudControlador {

    private final SolicitudServicio solicitudServicio;

    public SolicitudControlador(SolicitudServicio solicitudServicio) {
        this.solicitudServicio = solicitudServicio;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Listar las solicitudes de contacto escaladas por el chatbot, más recientes primero (DUENO)")
    public List<SolicitudContactoRespuesta> listarSolicitudes(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return solicitudServicio.listarSolicitudes(principal.getSalonId());
    }

    @PatchMapping("/{id}/atendida")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Marcar una solicitud de contacto como ATENDIDA (DUENO)")
    public SolicitudContactoRespuesta marcarAtendida(
            @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return solicitudServicio.marcarAtendida(id, principal.getSalonId());
    }
}
