package com.devsenior.sillon.cliente;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

@RestController
@RequestMapping("/api/clientes")
public class ClienteControlador {

    private final GestionClientes gestion;

    public ClienteControlador(GestionClientes gestion) {
        this.gestion = gestion;
    }

    @GetMapping
    public List<ClienteRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return gestion.listar(principal.getSalonId());
    }
}
