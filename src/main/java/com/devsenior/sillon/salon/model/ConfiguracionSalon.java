package com.devsenior.sillon.salon.model;

import jakarta.persistence.Embeddable;

import java.time.LocalTime;

@Embeddable
public class ConfiguracionSalon {

    private LocalTime horaApertura;

    private LocalTime horaCierre;

    private boolean abreDomingo;

    private int intervaloMinutos;

    public static ConfiguracionSalon porDefecto() {
        ConfiguracionSalon configuracion = new ConfiguracionSalon();
        configuracion.setHoraApertura(LocalTime.of(8, 0));
        configuracion.setHoraCierre(LocalTime.of(19, 0));
        configuracion.setAbreDomingo(false);
        configuracion.setIntervaloMinutos(30);
        return configuracion;
    }

    public LocalTime getHoraApertura() {
        return horaApertura;
    }

    public void setHoraApertura(LocalTime horaApertura) {
        this.horaApertura = horaApertura;
    }

    public LocalTime getHoraCierre() {
        return horaCierre;
    }

    public void setHoraCierre(LocalTime horaCierre) {
        this.horaCierre = horaCierre;
    }

    public boolean isAbreDomingo() {
        return abreDomingo;
    }

    public void setAbreDomingo(boolean abreDomingo) {
        this.abreDomingo = abreDomingo;
    }

    public int getIntervaloMinutos() {
        return intervaloMinutos;
    }

    public void setIntervaloMinutos(int intervaloMinutos) {
        this.intervaloMinutos = intervaloMinutos;
    }
}
