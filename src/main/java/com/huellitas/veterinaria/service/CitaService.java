package com.huellitas.veterinaria.service;

import com.huellitas.veterinaria.dto.CitaRequest;
import com.huellitas.veterinaria.dto.ReprogramacionCita;
import com.huellitas.veterinaria.entity.Cita;
import com.huellitas.veterinaria.entity.Usuario;
import com.huellitas.veterinaria.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class CitaService {
    private final CitaRepository citas;
    private final UsuarioRepository usuarios;
    private final MascotaRepository mascotas;
    private final ServicioRepository servicios;
    private final Clock reloj;

    public CitaService(CitaRepository citas, UsuarioRepository usuarios, MascotaRepository mascotas,
                       ServicioRepository servicios, Clock reloj) {
        this.citas = citas; this.usuarios = usuarios; this.mascotas = mascotas;
        this.servicios = servicios; this.reloj = reloj;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Cita programar(CitaRequest datos) {
        LocalDateTime inicio = datos.fecha().atTime(datos.hora());
        validarInicioFuturo(inicio);
        if (!mascotas.existsById(datos.idMascota())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La mascota seleccionada no existe.");
        }
        var servicio = servicios.findById(datos.idServicio())
                .filter(s -> Boolean.TRUE.equals(s.getActivo()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un servicio activo."));
        // Todas las reservas para este veterinario toman el mismo bloqueo antes de consultar su agenda.
        var veterinario = bloquearVeterinarioActivo(datos.idVeterinario());
        validarHorario(veterinario.getIdUsuario(), inicio, datos.duracionMinutos(), null);

        Cita cita = new Cita();
        cita.setIdMascota(datos.idMascota()); cita.setIdServicio(servicio.getIdServicio());
        cita.setIdVeterinario(veterinario.getIdUsuario()); cita.setFecha(datos.fecha()); cita.setHora(datos.hora());
        cita.setDuracionMinutos(datos.duracionMinutos()); cita.setMotivoConsulta(datos.motivoConsulta().trim());
        cita.setObservaciones(datos.observaciones()); cita.setEstado("Pendiente");
        return citas.save(cita);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void reprogramar(Integer id, ReprogramacionCita datos) {
        LocalDateTime inicio = datos.fecha().atTime(datos.hora());
        validarInicioFuturo(inicio);
        Integer veterinarioAnterior = citas.buscarIdVeterinario(id);
        Integer veterinarioNuevo = datos.idVeterinario();

        // Si cambia la asignación, toma los bloqueos de ambos veterinarios en orden de ID.
        if (veterinarioAnterior != null && veterinarioAnterior < veterinarioNuevo) {
            usuarios.bloquearPorId(veterinarioAnterior);
        }
        bloquearVeterinarioActivo(veterinarioNuevo);
        if (veterinarioAnterior != null && veterinarioAnterior > veterinarioNuevo) {
            usuarios.bloquearPorId(veterinarioAnterior);
        }
        Cita cita = bloquearCita(id);
        validarPendiente(cita);
        if (!Objects.equals(veterinarioAnterior, cita.getIdVeterinario())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La asignación cambió durante la edición. Vuelve a abrir la cita antes de reprogramarla.");
        }
        validarHorario(veterinarioNuevo, inicio, datos.duracionMinutos(), id);

        cita.setIdVeterinario(veterinarioNuevo);
        cita.setFecha(datos.fecha());
        cita.setHora(datos.hora());
        cita.setDuracionMinutos(datos.duracionMinutos());
    }

    @Transactional
    public void cancelar(Integer id) {
        Cita cita = bloquearCita(id);
        validarPendiente(cita);
        cita.setEstado("Cancelada");
    }

    @Transactional
    public void atender(Integer id, Integer idVeterinario) {
        Cita cita = bloquearCita(id);
        if (!Objects.equals(idVeterinario, cita.getIdVeterinario())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la cita.");
        }
        validarPendiente(cita);
        cita.setEstado("Atendida");
    }

    @Transactional
    public void atenderComoAdmin(Integer id) {
        Cita cita = bloquearCita(id);
        validarPendiente(cita);
        cita.setEstado("Atendida");
    }

    private Cita bloquearCita(Integer id) {
        return citas.bloquearPorId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la cita."));
    }

    private void validarPendiente(Cita cita) {
        if (!"Pendiente".equals(cita.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cita ya no está pendiente.");
        }
    }

    private void validarInicioFuturo(LocalDateTime inicio) {
        if (!inicio.isAfter(LocalDateTime.now(reloj))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha y hora deben ser futuras.");
        }
    }

    private Usuario bloquearVeterinarioActivo(Integer idVeterinario) {
        return usuarios.bloquearPorId(idVeterinario)
                .filter(u -> Boolean.TRUE.equals(u.getActivo()) && u.getRol() != null
                        && "Veterinario".equals(u.getRol().getNombre()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un veterinario activo."));
    }

    private void validarHorario(Integer idVeterinario, LocalDateTime inicio, int duracionMinutos, Integer omitirCita) {
        LocalDateTime fin = inicio.plusMinutes(duracionMinutos);
        for (Cita otra : citas.findByIdVeterinarioAndEstado(idVeterinario, "Pendiente")) {
            if (otra.getIdCita().equals(omitirCita)) {
                continue;
            }
            LocalDateTime otroInicio = otra.getFecha().atTime(otra.getHora());
            LocalDateTime otroFin = otroInicio.plusMinutes(otra.getDuracionMinutos());
            // Intervalos [inicio, fin): se permiten citas contiguas, incluso al cruzar medianoche.
            if (inicio.isBefore(otroFin) && fin.isAfter(otroInicio)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El veterinario tiene otra cita pendiente en ese horario.");
            }
        }
    }
}
