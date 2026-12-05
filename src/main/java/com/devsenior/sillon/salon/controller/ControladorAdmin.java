package com.devsenior.sillon.salon.controller;

import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.salon.dto.RespuestaSalon;
import com.devsenior.sillon.salon.service.ServicioSalon;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints globales de administración de la plataforma.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "9 Administración", description = "Operaciones globales de administración de la plataforma")
@SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
public class ControladorAdmin {

    private final ServicioSalon servicioSalon;

    public ControladorAdmin(ServicioSalon servicioSalon) {
        this.servicioSalon = servicioSalon;
    }

    @GetMapping("/salones")
    public ResponseEntity<List<RespuestaSalon>> listarSalones() {
        return ResponseEntity.ok(servicioSalon.listarTodos());
    }
}
