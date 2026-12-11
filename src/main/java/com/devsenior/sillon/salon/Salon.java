package com.devsenior.sillon.salon;

// Atributos:
// id, nombre, slug (único), ciudad, dirección, teléfono, plan, créditosIa, stripeSuscripcionId, configuración, fechaCreación

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "salones")
public class Salon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String ciudad;

    @Column(nullable = false)
    private String direccion;

    @Column(nullable = false)
    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Plan plan;

    @Column(nullable = false)
    private int creditosIa;

    @Column
    private String stripeSuscripcionId;

    @Embedded
    private ConfiguracionSalon configuracion;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    // Constructor Vacio

    public Salon() {
    }

    // Constructor parametrizado
    public Salon(String nombre, String slug, String ciudad, String direccion, String telefono, Plan plan, int creditosIa, ConfiguracionSalon configuracion, String stripeSuscripcionId, LocalDateTime fechaCreacion) {
        this.nombre = nombre;
        this.slug = slug;
        this.ciudad = ciudad;
        this.direccion = direccion;
        this.telefono = telefono;
        this.plan = plan;
        this.creditosIa = creditosIa;
        this.configuracion = configuracion;
        this.stripeSuscripcionId = stripeSuscripcionId;
        this.fechaCreacion = fechaCreacion;
    }

    // Getters y setters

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

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
