package com.devsenior.sillon.pago;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "eventos_stripe")
public class EventoStripe {

    @Id
    private String id;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaProcesado;

    public EventoStripe() {
    }

    public EventoStripe(
            String id,
            String tipo,
            LocalDateTime fechaProcesado) {

        this.id = id;
        this.tipo = tipo;
        this.fechaProcesado = fechaProcesado;
    }

    public String getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public LocalDateTime getFechaProcesado() {
        return fechaProcesado;
    }

    public void setFechaProcesado(
            LocalDateTime fechaProcesado) {

        this.fechaProcesado = fechaProcesado;
    }
}