package com.salonia.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "eventos_stripe")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoStripe {

    @Id
    private String id;

    private String tipo;

    private LocalDateTime fechaProcesado;
}
