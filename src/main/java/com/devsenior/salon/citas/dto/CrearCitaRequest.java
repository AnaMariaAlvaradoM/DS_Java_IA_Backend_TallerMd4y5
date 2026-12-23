package com.devsenior.salon.citas.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CrearCitaRequest {

    // Opcional: el salon se obtiene del usuario autenticado.
    private Long salonId;

    @NotBlank
    @Size(min = 7, max = 30)
    private String clienteTelefono;

    @NotBlank
    @Size(max = 100)
    private String clienteNombre;

    private String clienteApellido;

    @NotNull
    private Long estilistaId;

    private List<Long> servicioIds;

    private LocalDate fecha;

    private LocalTime horaInicio;

    @Size(max = 300)
    private String nota;

    public CrearCitaRequest() {
    }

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

    @JsonProperty("servicioId")
    public void setServicioId(Long servicioId) {
        this.servicioIds = servicioId == null
                ? null
                : List.of(servicioId);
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

    @JsonProperty("inicio")
    public void setInicio(LocalDateTime inicio) {
        if (inicio == null) {
            this.fecha = null;
            this.horaInicio = null;
            return;
        }

        this.fecha = inicio.toLocalDate();
        this.horaInicio = inicio.toLocalTime();
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }
}