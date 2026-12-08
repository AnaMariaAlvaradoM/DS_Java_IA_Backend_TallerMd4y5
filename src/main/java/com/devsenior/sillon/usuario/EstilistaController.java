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

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/estilistas")
@Tag(name = "4 Estilistas")
@SecurityRequirement(name = "bearerAuth")
public class EstilistaController {

    private final EstilistaService estilistaService;

    public EstilistaController(EstilistaService estilistaService) {
        this.estilistaService = estilistaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstilistaResponse crear(@AuthenticationPrincipal UsuarioPrincipal principal,
                                   @Valid @RequestBody EstilistaRequest request) {
        return estilistaService.crear(principal.getSalonId(), request);
    }

    @GetMapping
    public List<EstilistaResponse> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return estilistaService.listar(principal.getSalonId());
    }
}
