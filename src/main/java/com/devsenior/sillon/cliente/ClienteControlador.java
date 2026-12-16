package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.ConfiguracionSwagger;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Consulta de clientes del salon (solo DUENO).
 * Los clientes se crean automaticamente al agendar citas.
 */
@RestController
@RequestMapping("/api/clientes")
@Tag(name = "5 Clientes")
@SecurityRequirement(name = ConfiguracionSwagger.ESQUEMA_SEGURIDAD)
public class ClienteControlador {

    private final ClienteServicio clienteServicio;

    public ClienteControlador(ClienteServicio clienteServicio) {
        this.clienteServicio = clienteServicio;
    }

    @GetMapping
    @Operation(summary = "Listar los clientes registrados en el salón (DUENO)")
    public List<ClienteRespuesta> listar(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioPrincipal principal) {
        return clienteServicio.listar(principal.getSalonId());
    }
}
