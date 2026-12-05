package com.devsenior.sillon.auth.service;

import com.devsenior.sillon.auth.dto.RespuestaAuth;
import com.devsenior.sillon.auth.dto.SolicitudLogin;
import com.devsenior.sillon.auth.dto.SolicitudRegistro;
import com.devsenior.sillon.compartido.excepcion.CredencialesInvalidasException;
import com.devsenior.sillon.compartido.excepcion.ReglaDeNegocioException;
import com.devsenior.sillon.salon.model.ConfiguracionSalon;
import com.devsenior.sillon.salon.model.Plan;
import com.devsenior.sillon.salon.model.Salon;
import com.devsenior.sillon.salon.repository.SalonRepository;
import com.devsenior.sillon.salon.service.GeneradorSlug;
import com.devsenior.sillon.seguridad.ServicioJwt;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;
import com.devsenior.sillon.usuario.model.Rol;
import com.devsenior.sillon.usuario.model.Usuario;
import com.devsenior.sillon.usuario.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Casos de uso de registro de salones y autenticación de usuarios.
 */
@Service
public class ServicioAuth {

    private static final String TIPO_TOKEN = "Bearer";
    private static final String MENSAJE_CREDENCIALES_INVALIDAS = "Credenciales inválidas";

    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeneradorSlug generadorSlug;
    private final PasswordEncoder passwordEncoder;
    private final ServicioJwt servicioJwt;
    private final int creditosRegistro;

    public ServicioAuth(
            SalonRepository salonRepository,
            UsuarioRepository usuarioRepository,
            GeneradorSlug generadorSlug,
            PasswordEncoder passwordEncoder,
            ServicioJwt servicioJwt,
            @Value("${sillon.negocio.creditos-registro:10}") int creditosRegistro
    ) {
        this.salonRepository = salonRepository;
        this.usuarioRepository = usuarioRepository;
        this.generadorSlug = generadorSlug;
        this.passwordEncoder = passwordEncoder;
        this.servicioJwt = servicioJwt;
        this.creditosRegistro = creditosRegistro;
    }

    /**
     * Registra un nuevo salón con su dueño en una sola transacción y emite su token JWT.
     */
    @Transactional
    public RespuestaAuth registrar(SolicitudRegistro solicitud) {
        String correoNormalizado = normalizarCorreo(solicitud.email());
        if (usuarioRepository.existsByEmail(correoNormalizado)) {
            throw new ReglaDeNegocioException("El correo electrónico ya está registrado");
        }

        Salon salon = new Salon();
        salon.setNombre(solicitud.salonNombre().trim());
        salon.setSlug(generadorSlug.generarUnico(solicitud.salonNombre()));
        salon.setCiudad(solicitud.ciudad().trim());
        salon.setDireccion(solicitud.direccion().trim());
        salon.setTelefono(solicitud.telefono().trim());
        salon.setPlan(Plan.GRATIS);
        salon.setCreditosIa(creditosRegistro);
        salon.setConfiguracion(ConfiguracionSalon.porDefecto());
        Salon salonGuardado = salonRepository.save(salon);

        Usuario dueno = new Usuario();
        dueno.setNombre(solicitud.nombre().trim());
        dueno.setEmail(correoNormalizado);
        dueno.setPasswordHash(passwordEncoder.encode(solicitud.password()));
        dueno.setRol(Rol.DUENO);
        dueno.setActivo(true);
        dueno.setSalon(salonGuardado);
        Usuario duenoGuardado = usuarioRepository.save(dueno);

        return construirRespuesta(duenoGuardado, salonGuardado);
    }

    /**
     * Autentica un usuario por correo y contraseña devolviendo su token JWT.
     */
    @Transactional(readOnly = true)
    public RespuestaAuth login(SolicitudLogin solicitud) {
        String correoNormalizado = normalizarCorreo(solicitud.email());
        Usuario usuario = usuarioRepository.findByEmail(correoNormalizado)
                .orElseThrow(() -> new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS));

        if (!usuario.isActivo() || !passwordEncoder.matches(solicitud.password(), usuario.getPasswordHash())) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        return construirRespuesta(usuario, usuario.getSalon());
    }

    private RespuestaAuth construirRespuesta(Usuario usuario, Salon salon) {
        UsuarioPrincipal principal = UsuarioPrincipal.desde(usuario);
        String token = servicioJwt.generarToken(principal);
        Long salonId = salon != null ? salon.getId() : null;
        String salonSlug = salon != null ? salon.getSlug() : null;

        return new RespuestaAuth(
                token,
                TIPO_TOKEN,
                servicioJwt.getExpiracionMinutos(),
                usuario.getId(),
                usuario.getNombre(),
                usuario.getRol(),
                salonId,
                salonSlug
        );
    }

    private String normalizarCorreo(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
