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

import com.devsenior.sillon.compartido.SwaggerConfig;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "4 Estilistas")
@SecurityRequirement(name = SwaggerConfig.TOKEN)
@RestController
@RequestMapping("/api/estilistas")
public class EstilistaControlador {

    private final EstilistaServicio estilistaServicio;

    public EstilistaControlador(EstilistaServicio estilistaServicio) {
        this.estilistaServicio = estilistaServicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstilistaRespuesta crear(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody EstilistaPeticion peticion) {
        return estilistaServicio.crear(usuario.getSalonId(), peticion);
    }

    @GetMapping
    public List<EstilistaRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return estilistaServicio.listar(usuario.getSalonId());
    }
}
