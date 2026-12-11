package com.devsenior.sillon.usuario;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.dto.EstilistaRequest;
import com.devsenior.sillon.usuario.dto.EstilistaResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/estilistas")
@Tag(name = "4 Estilistas")
@SecurityRequirement(name = "bearerAuth")
public class EstilistaController {

    private final EstilistaService estilistaService;

    public EstilistaController(
            EstilistaService estilistaService) {

        this.estilistaService = estilistaService;
    }

    @Operation(summary = "Crear estilista")
    @PostMapping
    public ResponseEntity<EstilistaResponse> crearEstilista(
            @AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody EstilistaRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(estilistaService.crearEstilista(
                        usuario.getSalonId(), request));
    }

    @Operation(summary = "Listar estilistas")
    @GetMapping
    public ResponseEntity<List<EstilistaResponse>> listarEstilistas(
            @AuthenticationPrincipal UsuarioPrincipal usuario) {

        return ResponseEntity.ok(
                estilistaService.listarEstilistas(
                        usuario.getSalonId()));
    }
}