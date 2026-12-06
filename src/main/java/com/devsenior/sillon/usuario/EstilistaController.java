package com.devsenior.sillon.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.dto.EstilistaDTO;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;

import jakarta.validation.Valid;

import com.devsenior.sillon.compartido.OpenApiConfig;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "4 Estilistas")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
@RestController
@RequestMapping("/api/estilistas")
public class EstilistaController {

    private final EstilistaService estilistaService;

    public EstilistaController(EstilistaService estilistaService) {
        this.estilistaService = estilistaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstilistaDTO crear(@AuthenticationPrincipal UsuarioPrincipal usuario,
                              @Valid @RequestBody EstilistaRequest request) {
        return estilistaService.crear(usuario.getSalonId(), request);
    }

    @GetMapping
    public List<EstilistaDTO> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return estilistaService.listar(usuario.getSalonId());
    }
}
