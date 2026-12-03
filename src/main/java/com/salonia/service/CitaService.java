package com.salonia.service;

import com.salonia.dto.request.CreateCitaRequest;
import com.salonia.dto.request.OnlineBookingRequest;
import com.salonia.dto.request.UpdateCitaRequest;
import com.salonia.dto.response.AvailabilityResponse;
import com.salonia.dto.response.CitaResponse;
import com.salonia.enums.EstadoCita;

import java.util.List;

import java.time.LocalDate;

public interface CitaService {

    CitaResponse createCita(CreateCitaRequest request, Long salonId);

    CitaResponse createOnlineReservation(OnlineBookingRequest request);

    List<CitaResponse> getAllCitas(Long salonId);

    List<CitaResponse> getAllCitas(Long salonId, LocalDate fecha);

    AvailabilityResponse getDisponibilidad(
            Long estilistaId,
            Long servicioId,
            LocalDate fecha,
            Long salonId
    );

    CitaResponse getCitaById(Long id, Long salonId);

    CitaResponse updateCita(Long id, UpdateCitaRequest request, Long salonId);

    void deleteCita(Long id, Long salonId);

    CitaResponse confirmarCita(Long id, Long salonId);

    CitaResponse cancelarCita(Long id, Long salonId);

    CitaResponse completarCita(Long id, Long salonId);

    CitaResponse noAsistioCita(Long id, Long salonId);

    CitaResponse cambiarEstado(
            Long id,
            EstadoCita nuevoEstado,
            Long salonId
    );
}