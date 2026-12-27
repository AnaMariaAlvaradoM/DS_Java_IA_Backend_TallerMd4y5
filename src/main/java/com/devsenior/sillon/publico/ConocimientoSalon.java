package com.devsenior.sillon.publico;

/** Lo único que el chatbot sabe del salón. Los textos los arma Java con la base de datos. */
public record ConocimientoSalon(Long salonId, String nombre, String direccion, String horario, String catalogo) {
}
