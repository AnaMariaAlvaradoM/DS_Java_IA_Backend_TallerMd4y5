package com.devsenior.salon.citas.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.devsenior.salon.clientes.model.Cliente;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.usuarios.model.Usuario;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "citas")
public class Cita {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "salon_id",
            nullable = false
    )
    private Salon salon;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "cliente_id",
            nullable = false
    )
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(
            name = "estilista_id",
            nullable = false
    )
    private Usuario estilista;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(
            name = "hora_inicio",
            nullable = false
    )
    private LocalTime horaInicio;

    @Column(
            name = "hora_fin",
            nullable = false
    )
    private LocalTime horaFin;

    @Column(
            name = "precio_acordado",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal precioAcordado;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCita estado;

    @Enumerated(EnumType.STRING)
    @Column(
            nullable = false,
            length = 20
    )
    private OrigenCita origen;

    @Column(length = 300)
    private String nota;

    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaCreacion;

    @Column(
            name = "fecha_actualizacion",
            nullable = false
    )
    private LocalDateTime fechaActualizacion;

    @OneToMany(
            mappedBy = "cita",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<DetalleCita> detalles =
            new ArrayList<>();

    public Cita() {
    }

    @PrePersist
    private void antesDeCrear() {

        LocalDateTime ahora =
                LocalDateTime.now();

        if (fechaCreacion == null) {
            fechaCreacion = ahora;
        }

        fechaActualizacion = ahora;
    }

    @PreUpdate
    private void antesDeActualizar() {
        fechaActualizacion =
                LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(
            Long id) {

        this.id = id;
    }

    public Salon getSalon() {
        return salon;
    }

    public void setSalon(
            Salon salon) {

        this.salon = salon;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(
            Cliente cliente) {

        this.cliente = cliente;
    }

    public Usuario getEstilista() {
        return estilista;
    }

    public void setEstilista(
            Usuario estilista) {

        this.estilista = estilista;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(
            LocalDate fecha) {

        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(
            LocalTime horaInicio) {

        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(
            LocalTime horaFin) {

        this.horaFin = horaFin;
    }

    public BigDecimal getPrecioAcordado() {
        return precioAcordado;
    }

    public void setPrecioAcordado(
            BigDecimal precioAcordado) {

        this.precioAcordado =
                precioAcordado;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(
            EstadoCita estado) {

        this.estado = estado;
    }

    public OrigenCita getOrigen() {
        return origen;
    }

    public void setOrigen(
            OrigenCita origen) {

        this.origen = origen;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(
            String nota) {

        this.nota = nota;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(
            LocalDateTime fechaCreacion) {

        this.fechaCreacion =
                fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(
            LocalDateTime fechaActualizacion) {

        this.fechaActualizacion =
                fechaActualizacion;
    }

    public List<DetalleCita> getDetalles() {
        return detalles;
    }

    public void setDetalles(
            List<DetalleCita> detalles) {

        this.detalles = detalles;
    }
}