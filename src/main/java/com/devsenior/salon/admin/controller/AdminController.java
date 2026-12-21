package com.devsenior.salon.admin.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsenior.salon.admin.dto.AdminSalonResponse;
import com.devsenior.salon.admin.service.AdminService;
import com.devsenior.salon.security.UsuarioAutenticado;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(
        name = "9 Administración",
        description = "Administración global de la plataforma Sillón"
)
public class AdminController {

    private final AdminService adminService;

    public AdminController(
            AdminService adminService) {

        this.adminService = adminService;
    }

    @GetMapping("/salones")
    public List<AdminSalonResponse> listarSalones(
            @AuthenticationPrincipal
            UsuarioAutenticado actor) {

        return adminService.listarSalones(actor);
    }
}