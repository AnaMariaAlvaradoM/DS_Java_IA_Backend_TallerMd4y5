package com.devsenior.sillon.salon;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.salon.dto.ConfiguracionRequest;
import com.devsenior.sillon.salon.dto.SalonDTO;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/salon")
public class SalonController {

    private final SalonService salonService;

    public SalonController(SalonService salonService) {
        this.salonService = salonService;
    }

    @GetMapping
    public SalonDTO miSalon(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return salonService.obtener(usuario.getSalonId());
    }

    @PutMapping("/configuracion")
    public SalonDTO configurar(@AuthenticationPrincipal UsuarioPrincipal usuario,
                               @Valid @RequestBody ConfiguracionRequest request) {
        return salonService.configurar(usuario.getSalonId(), request);
    }
}
