package com.devsenior.sillon.chat;

import java.time.LocalDateTime;

import com.devsenior.sillon.salon.Salon;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Caso que el chatbot le pasa a una persona del salón. */
@Entity
@Table(name = "solicitudes_contacto")
public class SolicitudContacto {

    public static final int MAXIMO_MENSAJES = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String clienteNombre;

    @Column(nullable = false, length = 120)
    private String clienteContacto;

    /** Lo que escribió el cliente, un mensaje por línea. */
    @Column(nullable = false, length = MAXIMO_MENSAJES)
    private String mensajes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private MotivoSolicitud motivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salon_id", nullable = false)
    private Salon salon;

    protected SolicitudContacto() {
        // Lo necesita JPA
    }

    /** Toda solicitud nace PENDIENTE. */
    public SolicitudContacto(Salon salon, String clienteNombre, String clienteContacto, String mensajes,
            MotivoSolicitud motivo, LocalDateTime fechaCreacion) {
        this.salon = salon;
        this.clienteNombre = clienteNombre;
        this.clienteContacto = clienteContacto;
        this.mensajes = mensajes;
        this.motivo = motivo;
        this.fechaCreacion = fechaCreacion;
        this.estado = EstadoSolicitud.PENDIENTE;
    }

    public void marcarAtendida() {
        this.estado = EstadoSolicitud.ATENDIDA;
    }

    public Long getId() {
        return id;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public String getClienteContacto() {
        return clienteContacto;
    }

    public String getMensajes() {
        return mensajes;
    }

    public MotivoSolicitud getMotivo() {
        return motivo;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public Salon getSalon() {
        return salon;
    }
}
