package com.devsenior.sillon.chat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.devsenior.sillon.chat.dto.SolicitudResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "8 Solicitudes")
@SecurityRequirement(name = "bearerAuth")
public class SolicitudController {

    private final SolicitudContactoService solicitudService;

    public SolicitudController(
            SolicitudContactoService solicitudService) {

        this.solicitudService = solicitudService;
    }

    // Listar solicitudes del salón

    @Operation(summary = "Listar solicitudes de contacto")
    @GetMapping
    public ResponseEntity<List<SolicitudResponse>> listarSolicitudes(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return ResponseEntity.ok(
                solicitudService.listarSolicitudes(
                        usuario.getSalonId()
                )
        );
    }

    // Marcar solicitud como atendida

    @Operation(summary = "Marcar solicitud como atendida")
    @PatchMapping("/{id}/atendida")
    public ResponseEntity<Void> marcarAtendida(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable Long id) {

        solicitudService.marcarAtendida(
                usuario.getSalonId(),
                id
        );

        return ResponseEntity.ok().build();
    }
}