package com.devsenior.sillon.chat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReglaAntiPromesasTest {

    private final ReglaAntiPromesas regla = new ReglaAntiPromesas();

    @ParameterizedTest
    @ValueSource(strings = {
            "Tiene un DESCUENTO del 50%",
            "Su cupón es SILLA50",
            "Su cupon es SILLA50",
            "Le damos dos cupones",
            "El segundo corte es Gratis",
            "Hay una Promoción este mes",
            "Hay una promocion este mes",
            "Tenemos promociones",
            "Le reembolsamos el dinero",
            "Pida su reembolso",
            // La tilde escrita como un carácter aparte y un carácter invisible en medio de la palabra
            "Su cupo\u0301n es SILLA50",
            "Tiene un des\u200Bcuento",
            // Se acepta bloquear una respuesta inocente
            "No manejamos descuentos"})
    void bloqueaLoQueElSalonNoHaOfrecido(String respuesta) {
        assertThat(regla.incumple(respuesta)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "El corte clásico cuesta $35.000 y dura 45 minutos.",
            "Atendemos de lunes a sábado, de 8:00 a. m. a 7:00 p. m.",
            "Una persona del salón lo contactará."})
    void dejaPasarUnaRespuestaNormal(String respuesta) {
        assertThat(regla.incumple(respuesta)).isFalse();
    }

    @Test
    void elMensajeSeguroCumpleLaRegla() {
        assertThat(regla.incumple(ReglaAntiPromesas.MENSAJE_SEGURO)).isFalse();
    }
}
