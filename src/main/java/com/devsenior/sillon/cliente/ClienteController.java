package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.cliente.dto.ClienteDTO;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import com.devsenior.sillon.compartido.OpenApiConfig;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Solo lectura: los clientes nacen al agendar.
 */
@Tag(name = "5 Clientes")
@SecurityRequirement(name = OpenApiConfig.ESQUEMA_JWT)
@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public List<ClienteDTO> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return clienteService.listar(usuario.getSalonId());
    }
}
