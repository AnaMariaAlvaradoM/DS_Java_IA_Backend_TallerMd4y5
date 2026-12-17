package com.devsenior.sillon.salon;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminControlador {

    private final SalonRepositorio salones;

    public AdminControlador(SalonRepositorio salones) {
        this.salones = salones;
    }

    @GetMapping("/salones")
    public List<SalonRespuesta> salones() {
        return salones.findAll().stream().map(SalonRespuesta::de).toList();
    }
}
