package com.devsenior.salon.clientes.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.clientes.dto.ClienteResponse;
import com.devsenior.salon.clientes.service.ClienteService;
import com.devsenior.salon.security.UsuarioAutenticado;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/clientes")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "5 Clientes",
        description = "Consulta de clientes del salón autenticado"
)
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(
            ClienteService clienteService) {

        this.clienteService = clienteService;
    }

    @GetMapping
    public List<ClienteResponse> listar(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return clienteService.listarClientes(actor);
    }
}