package com.devsenior.sillon.chat;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/solicitudes")
@Tag(name = "8 Solicitudes")
@SecurityRequirement(name = "bearerAuth")
public class SolicitudController {

    private final SolicitudService solicitudService;

    public SolicitudController(SolicitudService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @GetMapping
    public List<SolicitudResponse> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return solicitudService.listar(principal.getSalonId());
    }

    @PatchMapping("/{id}/atendida")
    public SolicitudResponse marcarAtendida(@AuthenticationPrincipal UsuarioPrincipal principal,
                                            @PathVariable Long id) {
        return solicitudService.marcarAtendida(principal.getSalonId(), id);
    }
}
