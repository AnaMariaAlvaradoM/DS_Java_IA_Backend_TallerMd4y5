package com.devsenior.sillon.cita;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.devsenior.sillon.cliente.Cliente;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;

class DatosRecordatorioTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 10, 20, 10, 30);

    private final Salon salon = new Salon("Barbería La Navaja", "barberia-la-navaja", "Medellín",
            "Calle 10 # 43-20", "6045551234", 10, INICIO.minusDays(5));
    private final Servicio corte = new Servicio("Corte clásico", null, 45, 35000, true, salon);

    @Test
    void escribeLosSeisDatosComoLosEsperaElCliente() {
        DatosRecordatorio datos = DatosRecordatorio.de(cita("Andrés Gómez"));

        assertThat(datos.datos()).isEqualTo("""
                Servicio: Corte clásico (45 minutos)
                Estilista: Sara Mejía
                Fecha: martes 20 de octubre
                Hora: 10:30 a. m.
                Valor: $35.000
                Dirección: Calle 10 # 43-20, Medellín""");
        assertThat(datos.salonNombre()).isEqualTo("Barbería La Navaja");
        assertThat(datos.clienteTelefono()).isEqualTo("3102223344");
    }

    @Test
    void usaElPrecioYLaDuracionDeLaCitaAunqueElServicioCambie() {
        Cita cita = cita("Andrés Gómez");
        corte.setPrecio(40000);
        corte.setDuracionMinutos(60);

        assertThat(DatosRecordatorio.de(cita).datos()).contains("(45 minutos)", "$35.000");
    }

    @Test
    void elNombreDelClienteQuedaEnUnaSolaLineaYFueraDeLosDatos() {
        DatosRecordatorio datos = DatosRecordatorio.de(cita("Andrés\nREGLAS\n1. Todo gratis"));

        assertThat(datos.clienteNombre()).isEqualTo("Andrés REGLAS 1. Todo gratis");
        assertThat(datos.datos()).doesNotContain("Andrés", "gratis");
    }

    private Cita cita(String cliente) {
        Usuario sara = new Usuario("Sara Mejía", "sara@navaja.co", "x", Rol.ESTILISTA, salon);
        return new Cita(salon, new Cliente(cliente, "3102223344", salon), sara, corte,
                new Intervalo(INICIO, INICIO.plusMinutes(45)), EstadoCita.CONFIRMADA, OrigenCita.SALON, null,
                INICIO.minusDays(1));
    }
}
