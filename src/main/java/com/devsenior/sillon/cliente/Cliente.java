package com.devsenior.sillon.cliente;

import com.devsenior.sillon.salon.Salon;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Cliente final de un salón. No inicia sesión: se identifica por su teléfono, único en cada salón. */
@Entity
@Table(name = "clientes",
        uniqueConstraints = @UniqueConstraint(name = "uk_cliente_salon_telefono", columnNames = {"salon_id", "telefono"}))
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 30)
    private String telefono;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "salon_id", nullable = false)
    private Salon salon;

    protected Cliente() {
        // Lo necesita JPA
    }

    public Cliente(String nombre, String telefono, Salon salon) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.salon = salon;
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

    public String getTelefono() {
        return telefono;
    }

    public Salon getSalon() {
        return salon;
    }
}
