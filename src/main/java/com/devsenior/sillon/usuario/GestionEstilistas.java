package com.devsenior.sillon.usuario;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.compartido.PagoRequeridoException;
import com.devsenior.sillon.compartido.RecursoNoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepositorio;
import com.devsenior.sillon.servicio.Servicio;
import com.devsenior.sillon.servicio.ServicioRepositorio;

@Service
public class GestionEstilistas {

    private final UsuarioRepositorio usuarios;
    private final SalonRepositorio salones;
    private final ServicioRepositorio servicios;
    private final PasswordEncoder codificador;
    private final int limiteGratis;

    public GestionEstilistas(UsuarioRepositorio usuarios, SalonRepositorio salones, ServicioRepositorio servicios,
                             PasswordEncoder codificador, @Value("${sillon.limite-estilistas-gratis}") int limiteGratis) {
        this.usuarios = usuarios;
        this.salones = salones;
        this.servicios = servicios;
        this.codificador = codificador;
        this.limiteGratis = limiteGratis;
    }

    @Transactional
    public EstilistaRespuesta crear(Long salonId, EstilistaSolicitud solicitud) {
        Salon salon = salones.findById(salonId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Salón no encontrado"));

        // 1. Límite del plan (402)
        if (salon.getPlan() == Plan.GRATIS
                && usuarios.countBySalonIdAndRol(salonId, Rol.ESTILISTA) >= limiteGratis) {
            throw new PagoRequeridoException("El plan GRATIS permite hasta " + limiteGratis
                    + " estilistas. Pasa al plan PRO para agregar más");
        }

        // 2. Correo único en toda la plataforma (409)
        String email = solicitud.email().trim().toLowerCase();
        if (usuarios.existsByEmail(email)) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo");
        }

        // 3. Servicios del mismo salón (404)
        Set<Long> ids = new LinkedHashSet<>(solicitud.servicioIds());
        List<Servicio> encontrados = servicios.findByIdInAndSalonId(ids, salonId);
        if (encontrados.size() != ids.size()) {
            throw new RecursoNoEncontradoException("Alguno de los servicios no existe");
        }

        Usuario estilista = new Usuario();
        estilista.setNombre(solicitud.nombre().trim());
        estilista.setEmail(email);
        estilista.setPassword(codificador.encode(solicitud.password()));
        estilista.setRol(Rol.ESTILISTA);
        estilista.setActivo(true);
        estilista.setSalon(salon);
        estilista.getServicios().addAll(encontrados);
        usuarios.save(estilista);

        return aRespuesta(estilista);
    }

    @Transactional(readOnly = true)
    public List<EstilistaRespuesta> listar(Long salonId) {
        return usuarios.findBySalonIdAndRolOrderById(salonId, Rol.ESTILISTA).stream()
                .map(this::aRespuesta).toList();
    }

    private EstilistaRespuesta aRespuesta(Usuario u) {
        List<String> nombres = u.getServicios().stream().map(Servicio::getNombre).sorted().toList();
        return new EstilistaRespuesta(u.getId(), u.getNombre(), u.getEmail(), u.isActivo(), nombres);
    }
}
