package com.devsenior.sillon.pago;

import org.springframework.stereotype.Service;

import com.devsenior.sillon.compartido.NoEncontradoException;
import com.devsenior.sillon.compartido.ReglaNegocioException;
import com.devsenior.sillon.salon.Plan;
import com.devsenior.sillon.salon.Salon;
import com.devsenior.sillon.salon.SalonRepository;
import com.devsenior.sillon.seguridad.UsuarioPrincipal;

/** Crea los pagos. No abre transacción: la llamada a Stripe no debe retener la base de datos. */
@Service
public class PagoServicio {

    private final SalonRepository salonRepository;
    private final PasarelaStripe pasarelaStripe;

    public PagoServicio(SalonRepository salonRepository, PasarelaStripe pasarelaStripe) {
        this.salonRepository = salonRepository;
        this.pasarelaStripe = pasarelaStripe;
    }

    /** Si el salón ya es PRO responde 409 antes de llamar a Stripe, para no cobrarle dos veces. */
    public SesionPagoRespuesta pagarSuscripcion(UsuarioPrincipal dueno) {
        Salon salon = salonRepository.findById(dueno.getSalonId())
                .orElseThrow(() -> new NoEncontradoException("El salón no existe"));
        if (salon.getPlan() == Plan.PRO) {
            throw new ReglaNegocioException("El salón ya tiene el plan PRO");
        }
        return pasarelaStripe.crearSesion(TipoCompra.SUSCRIPCION_PRO, dueno.getSalonId(), dueno.getUsername());
    }

    public SesionPagoRespuesta pagarCreditos(UsuarioPrincipal dueno) {
        return pasarelaStripe.crearSesion(TipoCompra.PAQUETE_CREDITOS, dueno.getSalonId(), dueno.getUsername());
    }
}
