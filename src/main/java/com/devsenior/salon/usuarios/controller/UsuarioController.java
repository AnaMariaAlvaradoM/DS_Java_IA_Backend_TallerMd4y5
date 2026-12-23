package com.devsenior.salon.usuarios.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.usuarios.dto.CrearEstilistaRequest;
import com.devsenior.salon.usuarios.dto.EstilistaResponse;
import com.devsenior.salon.usuarios.service.UsuarioService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/estilistas")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "4 Estilistas",
        description = "Creación y consulta de estilistas del salón"
)
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(
            UsuarioService usuarioService) {

        this.usuarioService = usuarioService;
    }

    @PostMapping
    public ResponseEntity<EstilistaResponse> crear(
            @Valid
            @RequestBody
            CrearEstilistaRequest request,
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        EstilistaResponse response =
                usuarioService.crearEstilista(
                        request,
                        actor);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public List<EstilistaResponse> listar(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return usuarioService.listarEstilistas(
                actor);
    }
}