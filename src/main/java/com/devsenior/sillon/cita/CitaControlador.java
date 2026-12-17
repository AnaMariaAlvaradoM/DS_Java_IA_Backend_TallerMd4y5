package com.devsenior.sillon.cita;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/citas")
public class CitaControlador {

    private final GestionCitas gestion;

    public CitaControlador(GestionCitas gestion) {
        this.gestion = gestion;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CitaRespuesta crear(@AuthenticationPrincipal UsuarioPrincipal principal,
                               @Valid @RequestBody CitaSolicitud solicitud) {
        return gestion.crearDelSalon(principal.getSalonId(), solicitud);
    }

    @GetMapping
    public List<CitaRespuesta> listar(@AuthenticationPrincipal UsuarioPrincipal principal,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return gestion.listar(principal, fecha);
    }

    @PatchMapping("/{id}/estado")
    public CitaRespuesta cambiarEstado(@AuthenticationPrincipal UsuarioPrincipal principal, @PathVariable Long id,
                                       @Valid @RequestBody CambioEstadoSolicitud solicitud) {
        return gestion.cambiarEstado(principal, id, solicitud.estado());
    }
}