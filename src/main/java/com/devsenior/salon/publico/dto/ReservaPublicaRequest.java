package com.devsenior.salon.publico.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReservaPublicaRequest {

    @NotBlank(
            message = "El nombre del cliente es obligatorio")
    @Size(
            max = 100,
            message = "El nombre no puede superar 100 caracteres")
    private String clienteNombre;

    @NotBlank(
            message = "El teléfono del cliente es obligatorio")
    @Size(
            min = 7,
            max = 30,
            message = "El teléfono debe tener entre 7 y 30 caracteres")
    private String clienteTelefono;

    @NotNull(
            message = "El servicio es obligatorio")
    private Long servicioId;

    @NotNull(
            message = "El estilista es obligatorio")
    private Long estilistaId;

    @NotNull(
            message = "La fecha y hora de inicio son obligatorias")
    @FutureOrPresent(
            message = "La cita no puede estar en el pasado")
    private LocalDateTime inicio;

    @Size(
            max = 300,
            message = "La nota no puede superar 300 caracteres")
    private String nota;

    public ReservaPublicaRequest() {
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(
            String clienteNombre) {

        this.clienteNombre = clienteNombre;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(
            String clienteTelefono) {

        this.clienteTelefono = clienteTelefono;
    }

    public Long getServicioId() {
        return servicioId;
    }

    public void setServicioId(
            Long servicioId) {

        this.servicioId = servicioId;
    }

    public Long getEstilistaId() {
        return estilistaId;
    }

    public void setEstilistaId(
            Long estilistaId) {

        this.estilistaId = estilistaId;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(
            LocalDateTime inicio) {

        this.inicio = inicio;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(
            String nota) {

        this.nota = nota;
    }
}