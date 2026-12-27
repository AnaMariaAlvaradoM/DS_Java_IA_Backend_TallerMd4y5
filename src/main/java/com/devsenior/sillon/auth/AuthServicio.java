package com.devsenior.sillon.auth;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.JwtServicio;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

@Service
public class AuthServicio {

    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder passwordEncoder;
    private final JwtServicio jwtServicio;
    private final Clock reloj;
    private final int creditosRegistro;

    public AuthServicio(SalonRepository salonRepository, UsuarioRepository usuarioRepository,
            GeneradorSlug generadorSlug, PasswordEncoder passwordEncoder, JwtServicio jwtServicio, Clock reloj,
            @Value("${sillon.creditos.registro}") int creditosRegistro) {
        this.salonRepository = salonRepository;
        this.usuarioRepository = usuarioRepository;
        this.generadorSlug = generadorSlug;
        this.passwordEncoder = passwordEncoder;
        this.jwtServicio = jwtServicio;
        this.reloj = reloj;
        this.creditosRegistro = creditosRegistro;
    }

    /** Crea el salón y su dueño a la vez: si algo falla, no se guarda ninguno de los dos. */
    @Transactional
    public AuthRespuesta registrar(RegistroPeticion peticion) {
        if (usuarioRepository.existsByEmail(peticion.email())) {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
        Salon salon = salonRepository.save(new Salon(
                peticion.salonNombre().strip(),
                generadorSlug.generar(peticion.salonNombre()),
                peticion.ciudad().strip(),
                peticion.direccion().strip(),
                peticion.telefono().strip(),
                creditosRegistro,
                LocalDateTime.now(reloj).truncatedTo(ChronoUnit.SECONDS)));
        Usuario dueno = usuarioRepository.save(new Usuario(
                peticion.nombre().strip(),
                peticion.email(),
                passwordEncoder.encode(peticion.password()),
                Rol.DUENO,
                salon));
        return responder(dueno);
    }

    /** El mensaje es el mismo si falla el correo o la contraseña, para no revelar qué correos existen. */
    @Transactional(readOnly = true)
    public AuthRespuesta iniciarSesion(LoginPeticion peticion) {
        return usuarioRepository.findByEmail(peticion.email())
                .filter(Usuario::isActivo)
                .filter(usuario -> passwordEncoder.matches(peticion.password(), usuario.getPassword()))
                .map(this::responder)
                .orElseThrow(() -> new CredencialesInvalidasException("El correo o la contraseña no son correctos"));
    }

    private AuthRespuesta responder(Usuario usuario) {
        Salon salon = usuario.getSalon();
        return new AuthRespuesta(jwtServicio.crear(usuario), "Bearer", jwtServicio.getMinutosExpiracion(),
                usuario.getId(), usuario.getNombre(), usuario.getRol(), salon.getId(), salon.getSlug());
    }
}
