package com.devsenior.sillon.salon;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

/** El salón siempre es el del usuario autenticado, nunca uno pedido por id. */
@RestController
@RequestMapping("/api/salon")
public class SalonControlador {

    private final SalonServicio salonServicio;

    public SalonControlador(SalonServicio salonServicio) {
        this.salonServicio = salonServicio;
    }

    @GetMapping
    public SalonRespuesta ver(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return salonServicio.ver(usuario.getSalonId());
    }

    @PutMapping("/configuracion")
    public SalonRespuesta configurar(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody ConfiguracionPeticion peticion) {
        return salonServicio.configurar(usuario.getSalonId(), peticion);
    }
}
