package com.devsenior.salon.citas.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public class CrearCitaRequest {

    @NotNull
    private Long salonId;

    @jakarta.validation.constraints.NotBlank
    private String clienteTelefono;

    private String clienteNombre;

    private String clienteApellido;

    @NotNull
    private Long estilistaId;

    @NotNull
    private List<Long> servicioIds;

    @NotNull
    private LocalDate fecha;

    @NotNull
    private LocalTime horaInicio;

    @jakarta.validation.constraints.Size(
            max = 300,
            message = "La nota no puede superar 300 caracteres"
    )
    private String nota;

    public Long getSalonId() {
        return salonId;
    }

    public void setSalonId(Long salonId) {
        this.salonId = salonId;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(String clienteTelefono) {
        this.clienteTelefono = clienteTelefono;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteApellido() {
        return clienteApellido;
    }

    public void setClienteApellido(String clienteApellido) {
        this.clienteApellido = clienteApellido;
    }

    public Long getEstilistaId() {
        return estilistaId;
    }

    public void setEstilistaId(Long estilistaId) {
        this.estilistaId = estilistaId;
    }

    public List<Long> getServicioIds() {
        return servicioIds;
    }

    public void setServicioIds(List<Long> servicioIds) {
        this.servicioIds = servicioIds;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }
}