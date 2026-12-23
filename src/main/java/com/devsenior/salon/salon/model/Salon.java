package com.devsenior.salon.salon.model;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "salones")
public class Salon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(nullable = false, length = 60)
    private String ciudad;

    @Column(nullable = false, length = 150)
    private String direccion;

    /*
     * Temporalmente permite null para no afectar los salones
     * que ya existen en la base de datos.
     */
    @Column(length = 30)
    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoPlan plan = TipoPlan.GRATIS;

    @Column(name = "creditos_ia", nullable = false)
    private Integer creditosIa = 10;

    @Column(
            name = "intervalo_agenda_minutos",
            nullable = false
    )
    private Integer intervaloAgendaMinutos = 30;

    @Column(
            name = "hora_apertura",
            nullable = false
    )
    private LocalTime horaApertura =
            LocalTime.of(8, 0);

    @Column(
            name = "hora_cierre",
            nullable = false
    )
    private LocalTime horaCierre =
            LocalTime.of(19, 0);

    @Column(
            name = "abre_domingos",
            nullable = false
    )
    private Boolean abreDomingos = false;

    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false
    )
    private LocalDateTime fechaCreacion;

    public Salon() {
    }

    @PrePersist
    private void antesDeCrear() {

        validarHorario();

        if (plan == null) {
            plan = TipoPlan.GRATIS;
        }
        if (fechaCreacion == null) {
            fechaCreacion = LocalDateTime.now();
        }


        if (creditosIa == null) {
            creditosIa = 10;
        }

        if (abreDomingos == null) {
            abreDomingos = false;
        }

    }

    @PreUpdate
    private void antesDeActualizar() {
        validarHorario();
    }

    private void validarHorario() {

        if (horaApertura == null
                || horaCierre == null) {

            throw new IllegalStateException(
                    "Las horas de apertura y cierre son obligatorias");
        }

        if (!horaApertura.isBefore(horaCierre)) {
            throw new IllegalStateException(
                    "La hora de apertura debe ser anterior "
                            + "a la hora de cierre");
        }

        if (intervaloAgendaMinutos == null
                || intervaloAgendaMinutos < 15
                || intervaloAgendaMinutos > 60) {

            throw new IllegalStateException(
                    "El intervalo de agenda debe estar "
                            + "entre 15 y 60 minutos");
        }
    }

    public static String generarSlugBase(
            String nombre) {

        if (nombre == null
                || nombre.isBlank()) {

            return "salon";
        }

        String normalizado =
                Normalizer.normalize(
                                nombre,
                                Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "")
                        .toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9]+", "-")
                        .replaceAll("(^-+|-+$)", "");

        String base =
                normalizado.isBlank()
                        ? "salon"
                        : normalizado;

        return base
                .substring(
                        0,
                        Math.min(base.length(), 100))
                .replaceAll("-+$", "");
    }

    public Long getId() {
        return id;
    }

    public void setId(
            Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(
            String nombre) {
        this.nombre = nombre;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(
            String slug) {
        this.slug = slug;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(
            String ciudad) {
        this.ciudad = ciudad;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(
            String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(
            String telefono) {
        this.telefono = telefono;
    }

    public TipoPlan getPlan() {
        return plan;
    }

    public void setPlan(
            TipoPlan plan) {
        this.plan = plan;
    }

    public Integer getCreditosIa() {
        return creditosIa;
    }

    public void setCreditosIa(
            Integer creditosIa) {
        this.creditosIa = creditosIa;
    }

    public Integer getIntervaloAgendaMinutos() {
        return intervaloAgendaMinutos;
    }

    public void setIntervaloAgendaMinutos(
            Integer intervaloAgendaMinutos) {

        this.intervaloAgendaMinutos =
                intervaloAgendaMinutos;
    }

    public LocalTime getHoraApertura() {
        return horaApertura;
    }

    public void setHoraApertura(
            LocalTime horaApertura) {

        this.horaApertura =
                horaApertura;
    }

    public LocalTime getHoraCierre() {
        return horaCierre;
    }

    public void setHoraCierre(
            LocalTime horaCierre) {

        this.horaCierre =
                horaCierre;
    }

    public Boolean getAbreDomingos() {
        return abreDomingos;
    }

    public void setAbreDomingos(
            Boolean abreDomingos) {

        this.abreDomingos =
                abreDomingos;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(
            LocalDateTime fechaCreacion) {

        this.fechaCreacion =
                fechaCreacion;
    }
}