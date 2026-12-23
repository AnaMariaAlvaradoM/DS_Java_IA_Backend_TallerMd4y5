package com.devsenior.sillon.chat.controller;

import com.devsenior.sillon.chat.dto.RespuestaSolicitudContacto;
import com.devsenior.sillon.chat.service.SolicitudContactoService;
import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints privados del dueño para revisar y atender solicitudes de contacto del chatbot.
 */
@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "8 Solicitudes", description = "Solicitudes de contacto escaladas por el chatbot")
@SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
public class ControladorSolicitudContacto {

    private final SolicitudContactoService solicitudContactoService;

    public ControladorSolicitudContacto(SolicitudContactoService solicitudContactoService) {
        this.solicitudContactoService = solicitudContactoService;
    }

    @GetMapping
    public ResponseEntity<List<RespuestaSolicitudContacto>> listar(
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(solicitudContactoService.listarPorSalon(principal.getSalonId()));
    }

    @PatchMapping("/{id}/atendida")
    public ResponseEntity<RespuestaSolicitudContacto> marcarAtendida(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(solicitudContactoService.marcarAtendida(principal.getSalonId(), id));
    }
}
