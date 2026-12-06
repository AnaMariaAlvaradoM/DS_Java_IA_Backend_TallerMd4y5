package com.devsenior.sillon.salon;

import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Horario de atención del salón. Vive dentro de la tabla salones (@Embeddable), igual que las
 * preferencias del usuario en CampusFlow.
 */
@Embeddable
public class ConfiguracionSalon {

    private static final LocalTime APERTURA_POR_DEFECTO = LocalTime.of(8, 0);
    private static final LocalTime CIERRE_POR_DEFECTO = LocalTime.of(19, 0);
    private static final int INTERVALO_POR_DEFECTO = 30;

    @Column(name = "hora_apertura", nullable = false)
    private LocalTime horaApertura;

    @Column(name = "hora_cierre", nullable = false)
    private LocalTime horaCierre;

    @Column(name = "abre_domingos", nullable = false)
    private boolean abreDomingos;

    @Column(name = "intervalo_minutos", nullable = false)
    private int intervaloMinutos;

    public ConfiguracionSalon() {
    }

    public ConfiguracionSalon(LocalTime horaApertura, LocalTime horaCierre, boolean abreDomingos,
                              int intervaloMinutos) {
        this.horaApertura = horaApertura;
        this.horaCierre = horaCierre;
        this.abreDomingos = abreDomingos;
        this.intervaloMinutos = intervaloMinutos;
    }

    /**
     * Horario con el que nace todo salón: 8:00 a. m. a 7:00 p. m., sin domingos, cada 30 minutos.
     */
    public static ConfiguracionSalon porDefecto() {
        return new ConfiguracionSalon(APERTURA_POR_DEFECTO, CIERRE_POR_DEFECTO, false, INTERVALO_POR_DEFECTO);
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
