package com.devsenior.sillon.salon;

import java.time.LocalTime;

import jakarta.persistence.Embeddable;

@Embeddable
public class ConfiguracionSalon {

    private LocalTime HoraApertura;
    private LocalTime HoraCierre;
    private boolean abreDomingos;
    private int intervaloMinutos;

     public ConfiguracionSalon() {
    }
    

    public ConfiguracionSalon(LocalTime horaApertura, LocalTime horaCierre, boolean abreDomingos, int intervaloMinutos) {
        this.HoraApertura = horaApertura;
        this.HoraCierre = horaCierre;
        this.abreDomingos = abreDomingos;
        this.intervaloMinutos = intervaloMinutos;
    }

public static ConfiguracionSalon porDefecto() {
    return new ConfiguracionSalon(LocalTime.of(8, 0), LocalTime.of(19, 0), false, 30);
}

    public LocalTime getHoraApertura() {
        return HoraApertura;
    }

    public void setHoraApertura(LocalTime HoraApertura) {
        this.HoraApertura = HoraApertura;
    }

    public LocalTime getHoraCierre() {
        return HoraCierre;
    }

    public void setHoraCierre(LocalTime HoraCierre) {
        this.HoraCierre = HoraCierre;
    }

    public boolean isAbreDomingos() {
        return abreDomingos;
    }

    public void setAbreDomingos(boolean abreDomingos) {
        this.abreDomingos = abreDomingos;
    }

    public int getIntervaloMinutos() {
        return intervaloMinutos;
    }

    public void setIntervaloMinutos(int intervaloMinutos) {
        this.intervaloMinutos = intervaloMinutos;
    }



}
