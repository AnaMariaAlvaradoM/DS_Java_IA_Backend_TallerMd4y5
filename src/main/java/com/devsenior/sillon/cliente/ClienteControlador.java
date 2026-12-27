package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.SwaggerConfig;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Solo lectura: los clientes nacen al agendar una cita. */
@Tag(name = "5 Clientes")
@SecurityRequirement(name = SwaggerConfig.TOKEN)
@RestController
@RequestMapping("/api/clientes")
public class ClienteControlador {

    private final ClienteServicio clienteServicio;

    public ClienteControlador(ClienteServicio clienteServicio) {
        this.clienteServicio = clienteServicio;
    }

    @GetMapping
    public List<ClienteRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return clienteServicio.listar(usuario.getSalonId());
    }
}
