package com.devsenior.sillon.pago;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "eventos_stripe")
public class EventoStripe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false, unique = true, length = 255)
    private String eventoId;

    @Column(nullable = false, length = 100)
    private String tipo;

    @Column(name = "fecha_recepcion", nullable = false, updatable = false)
    private LocalDateTime fechaRecepcion;

    protected EventoStripe() {
    }

    public EventoStripe(String eventoId, String tipo, LocalDateTime fechaRecepcion) {
        this.eventoId = eventoId;
        this.tipo = tipo;
        this.fechaRecepcion = fechaRecepcion;
    }

    public Long getId() {
        return id;
    }

    public String getEventoId() {
        return eventoId;
    }

    public String getTipo() {
        return tipo;
    }

    public LocalDateTime getFechaRecepcion() {
        return fechaRecepcion;
    }
}
