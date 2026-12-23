package com.devsenior.salon.usuarios.dto;

import java.util.List;

import com.devsenior.salon.usuarios.model.RolUsuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CrearUsuarioRequest {

    @NotBlank
    private String nombre;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(
            min = 8,
            message = "La contraseña debe tener mínimo 8 caracteres"
    )
    private String password;

    @NotNull
    private RolUsuario rol;

    private List<Long> servicioIds;

    public CrearUsuarioRequest() {
    }

    public CrearUsuarioRequest(
            List<Long> servicioIds) {

        this.servicioIds = servicioIds;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(
            String nombre) {

        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(
            String email) {

        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(
            String password) {

        this.password = password;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public void setRol(
            RolUsuario rol) {

        this.rol = rol;
    }

    public List<Long> getServicioIds() {
        return servicioIds;
    }

    public void setServicioIds(
            List<Long> servicioIds) {

        this.servicioIds = servicioIds;
    }
}