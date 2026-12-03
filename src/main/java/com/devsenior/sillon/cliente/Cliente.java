package com.devsenior.sillon.cliente;

import com.devsenior.sillon.salon.Salon;
import jakarta.persistence.*;

@Entity
@Table(
        name = "clientes",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"salon_id", "telefono"}
        )
)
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

    public Cliente() {
    }

    public Cliente(String nombre, String telefono, Salon salon) {
        this.nombre = nombre;
        this.telefono = telefono;
        this.salon = salon;
    }

    // Getters y Setters


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public Salon getSalon() {
        return salon;
    }

    public void setSalon(Salon salon) {
        this.salon = salon;
    }
}