package com.devsenior.salon.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

public class ActualizarUsuarioRequest {

    @NotBlank
    private String nombre;


    private Boolean notificacionesActivas;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Boolean getNotificacionesActivas() {
        return notificacionesActivas;
    }

    public void setNotificacionesActivas(Boolean notificacionesActivas) {
        this.notificacionesActivas = notificacionesActivas;
    }
}
