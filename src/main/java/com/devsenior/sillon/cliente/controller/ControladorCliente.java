package com.devsenior.sillon.cliente.controller;

import com.devsenior.sillon.cliente.dto.RespuestaCliente;
import com.devsenior.sillon.cliente.service.ClienteService;
import com.devsenior.sillon.compartido.configuracion.ConfiguracionOpenApi;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoint de solo lectura para consultar los clientes registrados en el salón.
 */
@RestController
@RequestMapping("/api/clientes")
@Tag(name = "5 Clientes", description = "Consulta de clientes del salón")
@SecurityRequirement(name = ConfiguracionOpenApi.ESQUEMA_BEARER)
public class ControladorCliente {

    private final ClienteService clienteService;

    public ControladorCliente(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    @GetMapping
    public ResponseEntity<List<RespuestaCliente>> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return ResponseEntity.ok(clienteService.listar(principal.getSalonId()));
    }
}
