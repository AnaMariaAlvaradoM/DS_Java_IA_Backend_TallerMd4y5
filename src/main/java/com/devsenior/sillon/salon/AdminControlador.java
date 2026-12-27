package com.devsenior.sillon.salon;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.compartido.SwaggerConfig;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/** Única ruta que ve varios salones: SeguridadConfig solo deja entrar al ADMIN de la plataforma. */
@Tag(name = "9 Administración")
@SecurityRequirement(name = SwaggerConfig.TOKEN)
@RestController
@RequestMapping("/api/admin/salones")
public class AdminControlador {

    private final SalonServicio salonServicio;

    public AdminControlador(SalonServicio salonServicio) {
        this.salonServicio = salonServicio;
    }

    @GetMapping
    public List<SalonRespuesta> listar() {
        return salonServicio.listarTodos();
    }
}
