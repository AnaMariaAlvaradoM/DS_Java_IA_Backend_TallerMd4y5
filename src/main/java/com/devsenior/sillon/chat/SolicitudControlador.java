package com.devsenior.sillon.chat;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudControlador {

    private final GestionSolicitudes gestion;

    public SolicitudControlador(GestionSolicitudes gestion) {
        this.gestion = gestion;
    }

    @GetMapping
    public List<SolicitudRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return gestion.listar(principal.getSalonId());
    }

    @PatchMapping("/{id}/atendida")
    public SolicitudRespuesta atendida(@AuthenticationPrincipal UsuarioPrincipal principal, @PathVariable Long id) {
        return gestion.marcarAtendida(principal.getSalonId(), id);
    }
}
