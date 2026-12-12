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

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/estilistas")
public class EstilistaControlador {

    private final GestionEstilistas gestion;

    public EstilistaControlador(GestionEstilistas gestion) {
        this.gestion = gestion;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstilistaRespuesta crear(@AuthenticationPrincipal UsuarioPrincipal principal,
                                    @Valid @RequestBody EstilistaSolicitud solicitud) {
        return gestion.crear(principal.getSalonId(), solicitud);
    }

    @GetMapping
    public List<EstilistaRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal principal) {
        return gestion.listar(principal.getSalonId());
    }
}