package com.devsenior.salon.ia.service;

import com.devsenior.salon.ia.exception.CreditosIaInsuficientesException;
import com.devsenior.salon.salon.model.Salon;
import com.devsenior.salon.salon.repository.SalonRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServicioCreditosIa {

    private final SalonRepository salonRepository;

    public ServicioCreditosIa(
            SalonRepository salonRepository) {

        this.salonRepository = salonRepository;
    }

    @Transactional(readOnly = true)
    public void verificar(
            Long salonId) {

        Salon salon =
                buscarSalon(salonId);

        Integer creditos =
                salon.getCreditosIa();

        if (creditos == null
                || creditos <= 0) {

            throw new CreditosIaInsuficientesException();
        }
    }

    @Transactional
    public int consumir(
            Long salonId) {

        validarSalonId(salonId);

        int filasActualizadas =
                salonRepository.consumirCreditoIa(
                        salonId);

        if (filasActualizadas == 0) {

            if (!salonRepository.existsById(salonId)) {
                throw new IllegalArgumentException(
                        "No existe el salón con id "
                                + salonId);
            }

            throw new CreditosIaInsuficientesException();
        }

        return salonRepository
                .findById(salonId)
                .map(Salon::getCreditosIa)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No existe el salón con id "
                                        + salonId));
    }

    private Salon buscarSalon(
            Long salonId) {

        validarSalonId(salonId);

        return salonRepository
                .findById(salonId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "No existe el salón con id "
                                        + salonId));
    }

    private void validarSalonId(
            Long salonId) {

        if (salonId == null
                || salonId <= 0) {

            throw new IllegalArgumentException(
                    "El id del salón es obligatorio");
        }
    }
}