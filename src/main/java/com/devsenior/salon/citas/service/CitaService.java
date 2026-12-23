package com.devsenior.salon.citas.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.devsenior.salon.citas.model.DetalleCita;
import com.devsenior.salon.citas.dto.CrearCitaRequest;
import com.devsenior.salon.citas.dto.ActualizarEstadoCitaRequest;
import com.devsenior.salon.citas.model.Cita;
import com.devsenior.salon.citas.model.EstadoCita;
import com.devsenior.salon.citas.model.OrigenCita;
import com.devsenior.salon.security.UsuarioAutenticado;
import com.devsenior.salon.citas.repository.CitaRepository;
import com.devsenior.salon.salon.repository.SalonRepository;
import com.devsenior.salon.servicios.repository.ServicioRepository;
import com.devsenior.salon.usuarios.model.RolUsuario;
import com.devsenior.salon.usuarios.repository.UsuarioRepository;
import com.devsenior.salon.clientes.model.Cliente;
import com.devsenior.salon.clientes.repository.ClienteRepository;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

import com.devsenior.salon.publico.dto.ReservaPublicaRequest;
import com.devsenior.salon.citas.dto.DatosRecordatorioCita;

@Service
public class CitaService {


    private final CitaRepository citaRepository;
    private final SalonRepository salonRepository;
    private final UsuarioRepository usuarioRepository;
    private final ServicioRepository servicioRepository;
    private final ClienteRepository clienteRepository;

    public CitaService(
            CitaRepository citaRepository,
            SalonRepository salonRepository,
            UsuarioRepository usuarioRepository,
            ServicioRepository servicioRepository,
            ClienteRepository clienteRepository) {

        this.citaRepository = citaRepository;
        this.salonRepository = salonRepository;
        this.usuarioRepository = usuarioRepository;
        this.servicioRepository = servicioRepository;
        this.clienteRepository = clienteRepository;
    }


    @Transactional
    public Cita crearEnLinea(CrearCitaRequest request) {
        return crear(request, OrigenCita.EN_LINEA);
    }

    @Transactional
    public Cita crearReservaPublica(
            String slug,
            ReservaPublicaRequest request) {

        var salon =
                salonRepository
                        .findBySlug(slug)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Salón no encontrado"));

        CrearCitaRequest citaRequest =
                new CrearCitaRequest();

        citaRequest.setSalonId(
                salon.getId());

        citaRequest.setClienteNombre(
                request.getClienteNombre());

        citaRequest.setClienteTelefono(
                request.getClienteTelefono());

        citaRequest.setEstilistaId(
                request.getEstilistaId());

        citaRequest.setServicioIds(
                List.of(
                        request.getServicioId()));

        citaRequest.setFecha(
                request.getInicio().toLocalDate());

        citaRequest.setHoraInicio(
                request.getInicio().toLocalTime());

        citaRequest.setNota(
                request.getNota());

        return crearEnSalon(
                salon,
                citaRequest,
                OrigenCita.EN_LINEA);
    }

    private Cita crear(CrearCitaRequest request, OrigenCita origen) {
        var salon = salonRepository.findById(request.getSalonId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salón no encontrado"));
        return crearEnSalon(salon, request, origen);
    }

    @Transactional
    public Cita crearDesdeSalon(CrearCitaRequest request, UsuarioAutenticado actor) {
        boolean personalDelSalon = actor.rol() == RolUsuario.DUENO
                || actor.rol() == RolUsuario.ESTILISTA
                || actor.rol() == RolUsuario.BARBERO;
        if (!personalDelSalon && actor.rol() != RolUsuario.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes crear citas desde el salón");
        }
        if (actor.rol() == RolUsuario.ADMIN && request.getSalonId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debes indicar el salón");
        }
        if (actor.rol() != RolUsuario.ADMIN
                && actor.salonId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Salón no encontrado");
        }
        Long salonId = actor.rol() == RolUsuario.ADMIN ? request.getSalonId() : actor.salonId();
        var salon = salonRepository.findById(salonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Salón no encontrado"));
        return crearEnSalon(salon, request, OrigenCita.SALON);
    }

    private Cita crearEnSalon(com.devsenior.salon.salon.model.Salon salon,
                              CrearCitaRequest request, OrigenCita origen) {
        String telefono = normalizarTelefono(request.getClienteTelefono());
        Cliente cliente = clienteRepository
                .findBySalonIdAndTelefono(
                        salon.getId(),
                        telefono)
                .orElseGet(() -> crearCliente(
                        salon,
                        request,
                        telefono));
        var estilista = usuarioRepository.findByIdForUpdate(request.getEstilistaId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Estilista no encontrado"));

        var servicios = servicioRepository.findAllById(
                request.getServicioIds());

        if (servicios.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No se encontraron servicios");
        }

        if (servicios.size() != request.getServicioIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Uno o más servicios no existen");
        }

        if (!sameShop(
                salon.getId(),
                estilista.getSalon() == null
                        ? null
                        : estilista.getSalon().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Profesional no encontrado");
        }

        for (var servicio : servicios) {

            if (!sameShop(
                    salon.getId(),
                    servicio.getSalon() == null
                            ? null
                            : servicio.getSalon().getId())) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Servicio no encontrado");
            }

            if (!estilista.getServicios().contains(servicio)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "El servicio no está asignado al estilista");
            }
        }

        int duration = servicios.stream()
                .mapToInt(s -> s.getDuracionMinutos())
                .sum();
        if (duration < 15 || duration > 480)
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La duración del servicio debe estar entre 15 y 480 minutos");
        boolean precioInvalido = servicios.stream()
                .anyMatch(s -> s.getPrecio() == null || s.getPrecio() < 0);

        if (precioInvalido) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uno de los servicios tiene precio inválido");
        }

        if (request.getFecha().isBefore(
                LocalDate.now(java.time.ZoneId.of("America/Bogota")))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se pueden reservar citas en fechas pasadas");
        }

        if (request.getFecha().getDayOfWeek() == DayOfWeek.SUNDAY
                && !Boolean.TRUE.equals(salon.getAbreDomingos())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El salón está cerrado los domingos");
        }
        if (request.getFecha().isEqual(
                LocalDate.now(java.time.ZoneId.of("America/Bogota")))
                && !request.getHoraInicio().isAfter(
                LocalTime.now(java.time.ZoneId.of("America/Bogota")))) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se pueden reservar horarios pasados");
        }
        long minutosDesdeApertura = java.time.Duration.between(salon.getHoraApertura(), request.getHoraInicio()).toMinutes();
        if (minutosDesdeApertura % salon.getIntervaloAgendaMinutos() != 0
                || request.getHoraInicio().getSecond() != 0
                || request.getHoraInicio().getNano() != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La hora debe coincidir con el intervalo de agenda de " + salon.getIntervaloAgendaMinutos() + " minutos");
        }

        LocalTime fin = request.getHoraInicio().plusMinutes(duration);

        if (request.getHoraInicio().isBefore(salon.getHoraApertura()) || !fin.isAfter(request.getHoraInicio())
                || fin.isAfter(salon.getHoraCierre()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La cita debe estar dentro del horario " + salon.getHoraApertura() + "-" + salon.getHoraCierre());

        if (!citaRepository.findConflicts(estilista.getId(), request.getFecha(),
                request.getHoraInicio(), fin,
                List.of(EstadoCita.PENDIENTE, EstadoCita.CONFIRMADA, EstadoCita.RESERVADA)).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El estilista ya tiene una cita en ese horario");

        Cita cita = new Cita();
        cita.setSalon(salon);
        cita.setCliente(cliente);
        cita.setEstilista(estilista);

        cita.setFecha(request.getFecha());
        cita.setHoraInicio(request.getHoraInicio());
        cita.setHoraFin(fin);
        double precioTotal = servicios.stream()
                .mapToDouble(s -> s.getPrecio())
                .sum();

        cita.setPrecioAcordado(
                BigDecimal.valueOf(precioTotal)
                        .setScale(2, RoundingMode.HALF_UP));
        cita.setOrigen(origen);
        cita.setNota(request.getNota());
        cita.setEstado(origen == OrigenCita.SALON
                ? EstadoCita.CONFIRMADA : EstadoCita.PENDIENTE);

        for (var servicio : servicios) {

            DetalleCita detalle = new DetalleCita();

            detalle.setCita(cita);
            detalle.setServicio(servicio);

            cita.getDetalles().add(detalle);
        }
        return citaRepository.save(cita);
    }

    @Transactional
    public Cita actualizarEstado(
            Long citaId,
            ActualizarEstadoCitaRequest request,
            UsuarioAutenticado actor) {

        if (actor == null || actor.salonId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        boolean esDueno = actor.rol() == RolUsuario.DUENO;
        boolean esEstilista = actor.rol() == RolUsuario.ESTILISTA;

        if (!esDueno && !esEstilista) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permiso para modificar citas");
        }

        Cita cita;

        if (esDueno) {
            cita = citaRepository
                    .findByIdAndSalonId(citaId, actor.salonId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Cita no encontrada"));
        } else {
            cita = citaRepository
                    .findByIdAndSalonIdAndEstilistaId(
                            citaId,
                            actor.salonId(),
                            actor.id())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Cita no encontrada"));
        }

        EstadoCita actual = cita.getEstado();
        EstadoCita nuevo = request.getEstado();

        if (nuevo == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nuevo estado es obligatorio");
        }

        if (esEstilista
                && nuevo != EstadoCita.COMPLETADA
                && nuevo != EstadoCita.NO_ASISTIO) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El estilista solo puede marcar COMPLETADA o NO_ASISTIO");
        }

        boolean transicionValida = switch (actual) {

            case PENDIENTE ->
                    nuevo == EstadoCita.CONFIRMADA
                            || nuevo == EstadoCita.CANCELADA;

            case CONFIRMADA ->
                    nuevo == EstadoCita.COMPLETADA
                            || nuevo == EstadoCita.CANCELADA
                            || nuevo == EstadoCita.NO_ASISTIO;

            case COMPLETADA, CANCELADA, NO_ASISTIO, RESERVADA -> false;
        };

        if (!transicionValida) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transición de estado no permitida: "
                            + actual + " a " + nuevo);
        }

        cita.setEstado(nuevo);

        return citaRepository.saveAndFlush(cita);
    }

    private Cliente crearCliente(
            com.devsenior.salon.salon.model.Salon salon,
            CrearCitaRequest request,
            String telefono) {

        if (request.getClienteNombre() == null
                || request.getClienteNombre().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre es obligatorio para registrar un cliente nuevo");
        }

        Cliente cliente = new Cliente();

        cliente.setNombre(
                request.getClienteNombre().trim());

        cliente.setApellido(
                request.getClienteApellido() == null
                        ? null
                        : request.getClienteApellido().trim());

        cliente.setTelefono(telefono);

        cliente.setSalon(salon);

        try {
            return clienteRepository.save(cliente);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un cliente con ese teléfono en el salón");
        }
    }


    private String normalizarTelefono(String telefonoIngresado) {
        if (telefonoIngresado == null || telefonoIngresado.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El teléfono del cliente es obligatorio");
        }
        String telefono = telefonoIngresado.trim();
        String digitos = telefono.replaceAll("\\D", "");
        if (digitos.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El teléfono debe contener dígitos");
        }
        return (telefono.startsWith("+") ? "+" : "") + digitos;
    }

    public List<Cita> listar(UsuarioAutenticado actor) {

        if (actor.rol() == RolUsuario.DUENO) {

            return citaRepository.findBySalonId(
                    actor.salonId());
        }

        if (actor.rol() == RolUsuario.ESTILISTA) {

            return citaRepository.findBySalonIdAndEstilistaId(
                    actor.salonId(),
                    actor.id());
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No autorizado");
    }

    @Transactional(readOnly = true)
    public DatosRecordatorioCita prepararDatosRecordatorio(
            Long citaId,
            UsuarioAutenticado actor) {

        if (actor == null
                || actor.salonId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario no autenticado");
        }

        if (actor.rol() != RolUsuario.DUENO) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo el dueño puede generar recordatorios");
        }

        Cita cita =
                citaRepository
                        .buscarParaRecordatorio(
                                citaId,
                                actor.salonId())
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Cita no encontrada"));

        if (cita.getEstado() != EstadoCita.PENDIENTE
                && cita.getEstado() != EstadoCita.CONFIRMADA) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Solo se generan recordatorios para citas "
                            + "PENDIENTE o CONFIRMADA");
        }

        if (cita.getDetalles() == null
                || cita.getDetalles().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La cita no tiene servicios asociados");
        }

        String nombreCliente =
                formarNombreCompleto(
                        cita.getCliente().getNombre(),
                        cita.getCliente().getApellido());

        String nombreEstilista =
                formarNombreCompleto(
                        cita.getEstilista().getNombre(),
                        cita.getEstilista().getApellido());

        String servicios =
                cita.getDetalles()
                        .stream()
                        .map(DetalleCita::getServicio)
                        .map(servicio ->
                                "Servicio: "
                                        + servicio.getNombre()
                                        + " ("
                                        + servicio.getDuracionMinutos()
                                        + " minutos)")
                        .collect(
                                Collectors.joining("\n"));

        Locale colombia =
                Locale.forLanguageTag("es-CO");

        DateTimeFormatter formatoFecha =
                DateTimeFormatter.ofPattern(
                        "EEEE d 'de' MMMM",
                        colombia);

        DateTimeFormatter formatoHora =
                DateTimeFormatter.ofPattern(
                        "h:mm a",
                        colombia);

        String fecha =
                cita.getFecha()
                        .format(formatoFecha);

        String hora =
                normalizarEspaciosHora(
                        cita.getHoraInicio()
                                .format(formatoHora)
                                .toLowerCase(colombia));

        String valor =
                formatearPesos(
                        cita.getPrecioAcordado());

        String direccion =
                cita.getSalon().getDireccion()
                        + ", "
                        + cita.getSalon().getCiudad();

        String datos =
                servicios
                        + "\nEstilista: "
                        + nombreEstilista
                        + "\nFecha: "
                        + fecha
                        + "\nHora: "
                        + hora
                        + "\nValor: "
                        + valor
                        + "\nDirección: "
                        + direccion;

        return new DatosRecordatorioCita(
                cita.getId(),
                cita.getSalon().getId(),
                cita.getSalon().getNombre(),
                nombreCliente,
                cita.getCliente().getTelefono(),
                datos);
    }

    private String formarNombreCompleto(
            String nombre,
            String apellido) {

        if (apellido == null
                || apellido.isBlank()) {

            return nombre;
        }

        return nombre
                + " "
                + apellido;
    }

    private String normalizarEspaciosHora(
            String hora) {

        return hora
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String formatearPesos(
            BigDecimal valor) {

        DecimalFormatSymbols simbolos =
                new DecimalFormatSymbols(
                        Locale.forLanguageTag("es-CO"));

        simbolos.setGroupingSeparator('.');

        DecimalFormat formato =
                new DecimalFormat(
                        "#,##0",
                        simbolos);

        formato.setGroupingUsed(true);
        formato.setMaximumFractionDigits(0);

        return "$"
                + formato.format(valor);
    }

    private boolean sameShop(Long salonId1, Long salonId2) {
        return salonId1 != null && salonId1.equals(salonId2);
    }

}