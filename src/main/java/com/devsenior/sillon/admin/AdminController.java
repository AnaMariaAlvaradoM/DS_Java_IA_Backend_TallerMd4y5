package com.devsenior.sillon.admin;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.sillon.salon.SalonService;
import com.devsenior.sillon.salon.dto.SalonDTO;

/**
 * Administración de la plataforma: solo el rol ADMIN. El primer ADMIN se crea registrando una cuenta normal
 * y cambiando su rol a ADMIN directamente en la base de datos.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final SalonService salonService;

    public AdminController(SalonService salonService) {
        this.salonService = salonService;
    }

    @GetMapping("/salones")
    public List<SalonDTO> salones() {
        return salonService.listarTodos();
    }
}
