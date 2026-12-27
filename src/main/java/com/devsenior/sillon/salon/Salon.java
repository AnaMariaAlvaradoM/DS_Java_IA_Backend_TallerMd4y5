package com.devsenior.sillon.salon;

import java.time.LocalDateTime;

import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Un salón es un inquilino de Sillón: todo dato privado pertenece a uno. DynamicUpdate guarda solo las columnas que
 * cambiaron: así, configurar el horario no pisa un crédito que se consumió al mismo tiempo.
 */
@Entity
@DynamicUpdate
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

    @Column(nullable = false, length = 30)
    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Plan plan;

    @Column(nullable = false)
    private int creditosIa;

    private String stripeSuscripcionId;

    @Embedded
    private ConfiguracionSalon configuracion;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    protected Salon() {
        // Lo necesita JPA
    }

    /** Crea un salón nuevo: empieza en plan GRATIS y con el horario por defecto. */
    public Salon(String nombre, String slug, String ciudad, String direccion, String telefono, int creditosIa,
            LocalDateTime fechaCreacion) {
        this.nombre = nombre;
        this.slug = slug;
        this.ciudad = ciudad;
        this.direccion = direccion;
        this.telefono = telefono;
        this.creditosIa = creditosIa;
        this.fechaCreacion = fechaCreacion;
        this.plan = Plan.GRATIS;
        this.configuracion = ConfiguracionSalon.porDefecto();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan) {
        this.plan = plan;
    }

    public int getCreditosIa() {
        return creditosIa;
    }

    public void setCreditosIa(int creditosIa) {
        this.creditosIa = creditosIa;
    }

    public String getStripeSuscripcionId() {
        return stripeSuscripcionId;
    }

    public void setStripeSuscripcionId(String stripeSuscripcionId) {
        this.stripeSuscripcionId = stripeSuscripcionId;
    }

    public ConfiguracionSalon getConfiguracion() {
        return configuracion;
    }

    public void setConfiguracion(ConfiguracionSalon configuracion) {
        this.configuracion = configuracion;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
