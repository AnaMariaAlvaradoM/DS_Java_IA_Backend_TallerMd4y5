package com.devsenior.sillon.chat;

import com.devsenior.sillon.chat.dto.SolicitudContactoResponse;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints privados del dueño para revisar y marcar como atendidas las solicitudes del chatbot.
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudContactoController {

    private final SolicitudContactoService solicitudContactoService;

    public SolicitudContactoController(SolicitudContactoService solicitudContactoService) {
        this.solicitudContactoService = solicitudContactoService;
    }

    @GetMapping
    public ResponseEntity<List<SolicitudContactoResponse>> listar(
            @AuthenticationPrincipal UsuarioPrincipal principal
    ) {
        return ResponseEntity.ok(solicitudContactoService.listarPorSalon(principal.getSalonId()));
    }

    @PatchMapping("/{id}/atendida")
    public ResponseEntity<SolicitudContactoResponse> marcarAtendida(
            @AuthenticationPrincipal UsuarioPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(solicitudContactoService.marcarAtendida(principal.getSalonId(), id));
    }
}
