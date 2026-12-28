package com.devsenior.sillon.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.ConfiguracionSalon;
import com.devsenior.sillon.salon.GeneradorSlug;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.devsenior.sillon.seguridad.ServicioJwt;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepositorio;

@Service
public class AuthServicio {

    private final UsuarioRepositorio usuarios;
    private final SalonRepositorio salones;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder codificador;
    private final ServicioJwt servicioJwt;
    private final int creditosRegistro;

    public AuthServicio(UsuarioRepositorio usuarios, SalonRepositorio salones, GeneradorSlug generadorSlug,
                        PasswordEncoder codificador, ServicioJwt servicioJwt,
                        @Value("${sillon.creditos-registro}") int creditosRegistro) {
        this.usuarios = usuarios;
        this.salones = salones;
        this.generadorSlug = generadorSlug;
        this.codificador = codificador;
        this.servicioJwt = servicioJwt;
        this.creditosRegistro = creditosRegistro;
    }

    @Transactional
    public AuthRespuesta registrar(RegistroSolicitud solicitud) {
        String email = normalizar(solicitud.email());
        if (usuarios.existsByEmail(email)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo");
        }

        Salon salon = new Salon();
        salon.setNombre(solicitud.salonNombre().trim());
        salon.setSlug(generadorSlug.generar(solicitud.salonNombre()));
        salon.setCiudad(solicitud.ciudad().trim());
        salon.setDireccion(solicitud.direccion().trim());
        salon.setTelefono(solicitud.telefono().trim());
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(creditosRegistro);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        salones.save(salon);

        Usuario dueno = new Usuario();
        dueno.setNombre(solicitud.nombre().trim());
        dueno.setEmail(email);
        dueno.setPassword(codificador.encode(solicitud.password()));
        dueno.setRol(Rol.DUENO);
        dueno.setActivo(true);
        dueno.setSalon(salon);
        usuarios.save(dueno);

        return respuesta(dueno);
    }

    @Transactional(readOnly = true)
    public AuthRespuesta iniciarSesion(LoginSolicitud solicitud) {
        Usuario usuario = usuarios.findByEmail(normalizar(solicitud.email()))
                .filter(Usuario::isActivo)
                .filter(u -> codificador.matches(solicitud.password(), u.getPassword()))
                .orElseThrow(() -> new CredencialesInvalidasException("Credenciales inválidas"));
        return respuesta(usuario);
    }

    private AuthRespuesta respuesta(Usuario u) {
        String token = servicioJwt.generar(u.getId(), u.getSalon().getId(), u.getEmail(), u.getRol());
        return new AuthRespuesta(token, "Bearer", servicioJwt.getExpiracionMinutos(), u.getId(), u.getNombre(),
                u.getRol(), u.getSalon().getId(), u.getSalon().getSlug());
    }

    private String normalizar(String email) {
        return email.trim().toLowerCase();
    }
}