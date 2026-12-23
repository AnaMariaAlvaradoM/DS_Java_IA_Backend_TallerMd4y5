package com.devsenior.salon.servicios.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CrearServicioRequest {

    @NotBlank(
            message = "El nombre del servicio es obligatorio")
    @Size(
            max = 80,
            message = "El nombre no puede superar 80 caracteres")
    private String nombre;

    @Size(
            max = 300,
            message = "La descripción no puede superar 300 caracteres")
    private String descripcion;

    @NotNull(
            message = "El precio es obligatorio")
    @Min(
            value = 1,
            message = "El precio debe ser mayor que cero")
    private Integer precio;

    @NotNull(
            message = "La duración es obligatoria")
    @Min(
            value = 15,
            message = "La duración mínima es 15 minutos")
    @Max(
            value = 480,
            message = "La duración máxima es 480 minutos")
    private Integer duracionMinutos;

    private Boolean activo;

    public CrearServicioRequest() {
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(
            String nombre) {

        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(
            String descripcion) {

        this.descripcion = descripcion;
    }

    public Integer getPrecio() {
        return precio;
    }

    public void setPrecio(
            Integer precio) {

        this.precio = precio;
    }

    public Integer getDuracionMinutos() {
        return duracionMinutos;
    }

    public void setDuracionMinutos(
            Integer duracionMinutos) {

        this.duracionMinutos =
                duracionMinutos;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(
            Boolean activo) {

        this.activo = activo;
    }
}