package com.devsenior.sillon.cita;

import java.time.LocalDateTime;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Turno de un cliente con un estilista. */
@Entity
@Table(name = "citas", indexes = {
        @Index(name = "idx_cita_salon_inicio", columnList = "salon_id, inicio"),
        @Index(name = "idx_cita_estilista_inicio", columnList = "estilista_id, inicio")})
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fin;

    /** Copia del precio al agendar: si el servicio cambia de precio, la cita conserva el suyo. */
    @Column(nullable = false, updatable = false)
    private int precio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCita estado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private OrigenCita origen;

    @Column(length = 300)
    private String nota;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(nullable = false)
    private LocalDateTime fechaActualizacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salon_id", nullable = false)
    private Salon salon;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estilista_id", nullable = false)
    private Usuario estilista;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servicio_id", nullable = false)
    private Servicio servicio;

    protected Cita() {
        // Lo necesita JPA
    }

    public Cita(Salon salon, Cliente cliente, Usuario estilista, Servicio servicio, Intervalo horario,
            EstadoCita estado, OrigenCita origen, String nota, LocalDateTime ahora) {
        this.salon = salon;
        this.cliente = cliente;
        this.estilista = estilista;
        this.servicio = servicio;
        this.inicio = horario.inicio();
        this.fin = horario.fin();
        this.precio = servicio.getPrecio();
        this.estado = estado;
        this.origen = origen;
        this.nota = nota;
        this.fechaCreacion = ahora;
        this.fechaActualizacion = ahora;
    }

    public void cambiarEstado(EstadoCita nuevo, LocalDateTime ahora) {
        this.estado = nuevo;
        this.fechaActualizacion = ahora;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public int getPrecio() {
        return precio;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public OrigenCita getOrigen() {
        return origen;
    }

    public String getNota() {
        return nota;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public Salon getSalon() {
        return salon;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Usuario getEstilista() {
        return estilista;
    }

    public Servicio getServicio() {
        return servicio;
    }
}
