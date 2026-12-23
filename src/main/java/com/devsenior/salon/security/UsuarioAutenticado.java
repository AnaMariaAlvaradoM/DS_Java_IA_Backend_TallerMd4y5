package com.devsenior.salon.security;

import com.devsenior.salon.usuarios.model.RolUsuario;

public record UsuarioAutenticado(Long id, String email, RolUsuario rol, Long salonId) {
}
