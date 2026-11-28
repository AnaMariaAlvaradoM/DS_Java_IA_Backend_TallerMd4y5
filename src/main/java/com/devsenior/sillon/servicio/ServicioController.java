package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.servicio.dto.ServicioDTO;
import com.devsenior.sillon.servicio.dto.ServicioRequest;

import jakarta.validation.Valid;

import com.devsenior.sillon.compartido.OpenApiConfig;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "3 Servicios")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
@RestController
@RequestMapping("/api/servicios")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicioDTO crear(@AuthenticationPrincipal UsuarioPrincipal usuario,
                             @Valid @RequestBody ServicioRequest request) {
        return servicioService.crear(usuario.getSalonId(), request);
    }

    @GetMapping
    public List<ServicioDTO> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return servicioService.listar(usuario.getSalonId());
    }

    @PutMapping("/{id}")
    public ServicioDTO actualizar(@AuthenticationPrincipal UsuarioPrincipal usuario, @PathVariable Long id,
                                  @Valid @RequestBody ServicioRequest request) {
        return servicioService.actualizar(usuario.getSalonId(), id, request);
    }
}
