package com.devsenior.sillon.seguridad;

import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Usuario no encontrado"));

        if (usuario.getRol() == null || usuario.getPassword() == null) {
            throw new UsernameNotFoundException(
                    "Usuario sin credenciales completas");
        }

        return new UsuarioPrincipal(
                usuario.getId(),
                usuario.getSalon().getId(),
                usuario.getEmail(),
                usuario.getPassword(),
                usuario.getRol(),
                usuario.isActivo()
        );
    }
}