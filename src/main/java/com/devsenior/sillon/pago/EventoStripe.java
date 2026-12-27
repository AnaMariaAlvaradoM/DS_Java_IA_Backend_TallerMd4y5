package com.devsenior.sillon.pago;

import java.time.LocalDateTime;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Aviso de Stripe ya procesado. Su id es el de Stripe, para reconocer los repetidos. */
@Entity
@Table(name = "eventos_stripe")
public class EventoStripe implements Persistable<String> {

    @Id
    private String id;

    @Column(nullable = false, length = 100)
    private String tipo;

    @Column(nullable = false)
    private LocalDateTime fechaProcesado;

    protected EventoStripe() {
        // Lo necesita JPA
    }

    public EventoStripe(String id, String tipo, LocalDateTime fechaProcesado) {
        this.id = id;
        this.tipo = tipo;
        this.fechaProcesado = fechaProcesado;
    }

    @Override
    public String getId() {
        return id;
    }

    /** Un evento nunca se edita: guardar siempre es insertar, y un id repetido falla. */
    @Override
    public boolean isNew() {
        return true;
    }

    public String getTipo() {
        return tipo;
    }

    public LocalDateTime getFechaProcesado() {
        return fechaProcesado;
    }
}
