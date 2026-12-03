package com.devsenior.sillon.salon;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/salon")
public class SalonControlador {

    private final SalonServicio servicio;

    public SalonControlador(SalonServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public SalonRespuesta obtener(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return servicio.obtener(principal.getSalonId());
    }

    @PutMapping("/configuracion")
    public SalonRespuesta configurar(@AuthenticationPrincipal UsuarioPrincipal principal,
                                     @Valid @RequestBody ConfiguracionSolicitud solicitud) {
        return servicio.actualizarConfiguracion(principal.getSalonId(), solicitud);
    }
}
