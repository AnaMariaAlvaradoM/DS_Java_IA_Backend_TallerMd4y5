package com.devsenior.sillon.cita;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.seguridad.UsuarioPrincipal;

@RestController
@RequestMapping("/api/citas")
public class RecordatorioControlador {

    private final GestionRecordatorios gestion;

    public RecordatorioControlador(GestionRecordatorios gestion) {
        this.gestion = gestion;
    }

    @PostMapping("/{id}/recordatorio")
    public RecordatorioRespuesta recordatorio(@AuthenticationPrincipal UsuarioPrincipal principal,
                                              @PathVariable Long id) {
        return gestion.generar(principal.getSalonId(), id);
    }
}
