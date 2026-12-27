package com.devsenior.sillon.chat;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.SwaggerConfig;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "8 Solicitudes")
@SecurityRequirement(name = SwaggerConfig.TOKEN)
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudControlador {

    private final SolicitudServicio solicitudServicio;

    public SolicitudControlador(SolicitudServicio solicitudServicio) {
        this.solicitudServicio = solicitudServicio;
    }

    @GetMapping
    public List<SolicitudRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return solicitudServicio.listar(usuario.getSalonId());
    }

    @PatchMapping("/{id}/atendida")
    public SolicitudRespuesta atender(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @PathVariable("id") Long id) {
        return solicitudServicio.atender(usuario.getSalonId(), id);
    }
}
