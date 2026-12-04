package com.devsenior.sillon.salon;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.ConfiguracionSwagger;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Administracion de la plataforma (solo rol ADMIN, regla en ConfiguracionSeguridad).
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "9 Administración")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class AdminControlador {

    private final SalonServicio salonServicio;

    public AdminControlador(SalonServicio salonServicio) {
        this.salonServicio = salonServicio;
    }

    @GetMapping("/salones")
    @Operation(summary = "Listar todos los salones registrados en la plataforma (solo ADMIN)")
    public List<SalonRespuesta> listarSalones() {
        return salonServicio.listarTodos();
    }
}
