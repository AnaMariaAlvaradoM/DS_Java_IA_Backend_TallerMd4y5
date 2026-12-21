package com.devsenior.salon.auth.dto;

public record TokenResponse(
        String token,
        String tipo,
        long expiraEnMinutos,
        Long usuarioId,
        String nombre,
        String rol,
        Long salonId,
        String salonSlug
) {

    public TokenResponse(String token) {
        this(
                token,
                "Bearer",
                720,
                null,
                null,
                null,
                null,
                null
        );
    }

    public TokenResponse(
            String token,
            String tipo,
            String salonSlug) {

        this(
                token,
                tipo,
                720,
                null,
                null,
                null,
                null,
                salonSlug
        );
    }
}