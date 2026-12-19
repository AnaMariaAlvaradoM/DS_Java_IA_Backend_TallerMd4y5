package com.salonia.controller;

import com.salonia.dto.request.OnlineBookingRequest;
import com.salonia.dto.response.CitaResponse;
import com.salonia.service.CitaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Tag(name = "Reservas públicas", description = "Reservas online sin autenticación")
public class PublicReservationController {

    private final CitaService citaService;

    @Operation(summary = "Crear reserva online")
    @PostMapping("/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    public CitaResponse reservar(@Valid @RequestBody OnlineBookingRequest request) {
        return citaService.createOnlineReservation(request);
    }
}
