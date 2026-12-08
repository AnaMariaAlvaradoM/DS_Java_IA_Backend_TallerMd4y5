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

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/servicios")
@Tag(name = "3 Servicios")
@SecurityRequirement(name = "bearerAuth")
public class ServicioController {

    private final ServicioService servicioService;

    public ServicioController(ServicioService servicioService) {
        this.servicioService = servicioService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicioResponse crear(@AuthenticationPrincipal UsuarioPrincipal principal,
                                  @Valid @RequestBody ServicioRequest request) {
        return servicioService.crear(principal.getSalonId(), request);
    }

    @GetMapping
    public List<ServicioResponse> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return servicioService.listar(principal.getSalonId());
    }

    @PutMapping("/{id}")
    public ServicioResponse actualizar(@AuthenticationPrincipal UsuarioPrincipal principal,
                                       @PathVariable Long id,
                                       @Valid @RequestBody ServicioRequest request) {
        return servicioService.actualizar(principal.getSalonId(), id, request);
    }
}
