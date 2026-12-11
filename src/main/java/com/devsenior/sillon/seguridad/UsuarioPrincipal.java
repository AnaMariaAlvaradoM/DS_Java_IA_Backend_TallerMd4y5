package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.Rol;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UsuarioPrincipal implements UserDetails {

    private final Long id;
    private final Long salonId;
    private final String email;
    private final String password;
    private final Rol rol;
    private final boolean activo;

    public UsuarioPrincipal(Long id, Long salonId, String email, String password, Rol rol, boolean activo) {
        this.id = id;
        this.salonId = salonId;
        this.email = email;
        this.password = password;
        this.rol = rol;
        this.activo = activo;
    }

    // Getters

    public Long getId() {
        return id;
    }

    public Long getSalonId() {
        return salonId;
    }

    public String getEmail() {
        return email;
    }

    public Rol getRol() {
        return rol;
    }

    // Metodos de UserDetails

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public boolean isEnabled() {
        return activo;
    }

    @Override
    public String getUsername() {
        return email;
    }

    // Implementación de getAuthorities() y otros métodos de UserDetails si es necesario
    // Convierte el enum Rol en una autoridad reconocida por Spring Security

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority("ROLE_" + rol.name())
        );
    }


    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
}