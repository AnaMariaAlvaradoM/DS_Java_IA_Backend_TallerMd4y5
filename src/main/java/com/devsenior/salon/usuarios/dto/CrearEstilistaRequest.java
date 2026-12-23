package com.devsenior.salon.usuarios.dto;

import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

public class CrearEstilistaRequest {

    @NotBlank(
            message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(
            message = "El correo es obligatorio")
    @Email(
            message = "El correo no tiene un formato válido")
    private String email;

    @NotBlank(
            message = "La contraseña es obligatoria")
    @Size(
            min = 8,
            max = 72,
            message = "La contraseña debe tener entre 8 y 72 caracteres")
    private String password;

    @NotEmpty(
            message = "Debe asignar al menos un servicio")
    private List<Long> servicioIds;

    public CrearEstilistaRequest() {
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

    public List<Long> getServicioIds() {
        return servicioIds;
    }

    public void setServicioIds(
            List<Long> servicioIds) {

        this.servicioIds = servicioIds;
    }
}