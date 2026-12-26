package com.devsenior.sillon.publico;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsenior.sillon.cita.ReglasAgenda;
import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.servicio.ServicioRepository;
import com.devsenior.sillon.usuario.Rol;
import com.devsenior.sillon.usuario.Usuario;
import com.devsenior.sillon.usuario.UsuarioRepository;

/** Datos del salón que puede ver cualquier persona, sin iniciar sesión. */
@Service
public class CatalogoPublicoServicio {

    private final SalonRepository salonRepository;
    private final ServicioRepository servicioRepository;
    private final UsuarioRepository usuarioRepository;
    private final ReglasAgenda reglasAgenda;

    public CatalogoPublicoServicio(SalonRepository salonRepository, ServicioRepository servicioRepository,
            UsuarioRepository usuarioRepository, ReglasAgenda reglasAgenda) {
        this.salonRepository = salonRepository;
        this.servicioRepository = servicioRepository;
        this.usuarioRepository = usuarioRepository;
        this.reglasAgenda = reglasAgenda;
    }

    @Transactional(readOnly = true)
    public SalonPublicoRespuesta ver(String slug) {
        Salon salon = salonRepository.findBySlug(slug)
                .orElseThrow(() -> new NoEncontradoException("El salón no existe"));
        List<ServicioPublico> servicios = servicioRepository.findBySalonIdAndActivoTrueOrderById(salon.getId())
                .stream()
                .map(ServicioPublico::de)
                .toList();
        List<EstilistaPublico> estilistas = usuarioRepository
                .findBySalonIdAndRolOrderById(salon.getId(), Rol.ESTILISTA)
                .stream()
                .filter(Usuario::isActivo)
                .map(EstilistaPublico::de)
                .toList();
        return new SalonPublicoRespuesta(salon.getNombre(), salon.getSlug(), salon.getCiudad(), salon.getDireccion(),
                salon.getTelefono(), reglasAgenda.describirHorario(salon.getConfiguracion()), servicios, estilistas);
    }
}
