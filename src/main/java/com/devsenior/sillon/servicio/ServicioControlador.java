package com.devsenior.sillon.servicio;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.SwaggerConfig;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "3 Servicios")
@SecurityRequirement(name = SwaggerConfig.TOKEN)
@RestController
@RequestMapping("/api/servicios")
public class ServicioControlador {

    private final CatalogoServicio catalogoServicio;

    public ServicioControlador(CatalogoServicio catalogoServicio) {
        this.catalogoServicio = catalogoServicio;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServicioRespuesta crear(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @Valid @RequestBody ServicioPeticion peticion) {
        return catalogoServicio.crear(usuario.getSalonId(), peticion);
    }

    @GetMapping
    public List<ServicioRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal usuario) {
        return catalogoServicio.listar(usuario.getSalonId());
    }

    @PutMapping("/{id}")
    public ServicioRespuesta editar(@AuthenticationPrincipal UsuarioPrincipal usuario, @PathVariable("id") Long id,
            @Valid @RequestBody ServicioPeticion peticion) {
        return catalogoServicio.editar(usuario.getSalonId(), id, peticion);
    }
}
