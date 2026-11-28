package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.dto.ReprogramacionCita;
import com.huellitas.veterinaria.entity.Cita;
import com.huellitas.veterinaria.repository.CitaRepository;
import com.huellitas.veterinaria.repository.UsuarioRepository;
import com.huellitas.veterinaria.service.CitaService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
public class AgendaController {
    private final CitaRepository citas;
    private final UsuarioRepository usuarios;
    private final CitaService agenda;

    public AgendaController(CitaRepository citas, UsuarioRepository usuarios, CitaService agenda) {
        this.citas = citas;
        this.usuarios = usuarios;
        this.agenda = agenda;
    }

    @GetMapping("/agenda")
    @RequiereSesion({Acceso.ADMIN, Acceso.RECEPCIONISTA})
    public String listar(@RequestParam(defaultValue = "") String estado,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         @RequestParam(defaultValue = "") String q,
                         @SessionAttribute("rol") Acceso rol,
                         Model modelo) {
        String estadoLimpio = estado.trim();
        String textoLimpio = q.trim();
        modelo.addAttribute("gestionar", true);
        modelo.addAttribute("esAdmin", rol == Acceso.ADMIN);
        modelo.addAttribute("estadoFiltro", estadoLimpio);
        modelo.addAttribute("fechaFiltro", fecha);
        modelo.addAttribute("q", textoLimpio);
        modelo.addAttribute("rutaListado", "/agenda");
        modelo.addAttribute("citas", citas.buscarAgenda(null, estadoLimpio, fecha, textoLimpio));
        return "agenda/lista";
    }

    @GetMapping("/veterinario/citas")
    @RequiereSesion(Acceso.VETERINARIO)
    public String listarAsignadas(@SessionAttribute("usuarioId") Integer usuarioId,
                                  @RequestParam(defaultValue = "") String estado,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                  @RequestParam(defaultValue = "") String q,
                                  Model modelo) {
        String estadoLimpio = estado.trim();
        String textoLimpio = q.trim();
        modelo.addAttribute("gestionar", false);
        modelo.addAttribute("esAdmin", false);
        modelo.addAttribute("estadoFiltro", estadoLimpio);
        modelo.addAttribute("fechaFiltro", fecha);
        modelo.addAttribute("q", textoLimpio);
        modelo.addAttribute("rutaListado", "/veterinario/citas");
        modelo.addAttribute("citas", citas.buscarAgenda(usuarioId, estadoLimpio, fecha, textoLimpio));
        return "agenda/lista";
    }

    @GetMapping("/agenda/{id}/reprogramar")
    @RequiereSesion({Acceso.ADMIN, Acceso.RECEPCIONISTA})
    public String editar(@PathVariable Integer id, Model modelo, RedirectAttributes mensajes) {
        Cita cita = buscar(id);
        if (!"Pendiente".equals(cita.getEstado())) {
            mensajes.addFlashAttribute("error", "La cita ya no está pendiente.");
            return "redirect:/agenda";
        }
        modelo.addAttribute("reprogramacion", new ReprogramacionCita(cita.getIdVeterinario(),
                cita.getFecha(), cita.getHora(), cita.getDuracionMinutos()));
        return formulario(cita, modelo);
    }

    @PostMapping("/agenda/{id}/reprogramar")
    @RequiereSesion({Acceso.ADMIN, Acceso.RECEPCIONISTA})
    public String reprogramar(@PathVariable Integer id,
                              @Valid @ModelAttribute("reprogramacion") ReprogramacionCita reprogramacion,
                              BindingResult errores, Model modelo, RedirectAttributes mensajes,
                              HttpServletResponse respuesta) {
        if (errores.hasErrors()) {
            respuesta.setStatus(HttpStatus.BAD_REQUEST.value());
            modelo.addAttribute("error", "Selecciona un veterinario y un horario válidos. La duración debe ser de 1 a 1440 minutos.");
            return formulario(buscar(id), modelo);
        }
        try {
            agenda.reprogramar(id, reprogramacion);
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw ex;
            }
            respuesta.setStatus(ex.getStatusCode().value());
            modelo.addAttribute("error", ex.getReason());
            return formulario(buscar(id), modelo);
        } catch (PessimisticLockingFailureException ex) {
            respuesta.setStatus(HttpStatus.CONFLICT.value());
            modelo.addAttribute("error", "La agenda cambió mientras editabas. Revisa el horario y vuelve a intentarlo.");
            return formulario(buscar(id), modelo);
        }
        mensajes.addFlashAttribute("mensaje", "Cita reprogramada.");
        return "redirect:/agenda";
    }

    @PostMapping("/agenda/{id}/cancelar")
    @RequiereSesion({Acceso.ADMIN, Acceso.RECEPCIONISTA})
    public String cancelar(@PathVariable Integer id, RedirectAttributes mensajes) {
        try {
            agenda.cancelar(id);
            mensajes.addFlashAttribute("mensaje", "Cita cancelada.");
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw ex;
            }
            mensajes.addFlashAttribute("error", ex.getReason());
        } catch (PessimisticLockingFailureException ex) {
            mensajes.addFlashAttribute("error", "Otra persona está actualizando esta cita. Revisa su estado e inténtalo de nuevo.");
        }
        return "redirect:/agenda";
    }

    @PostMapping("/agenda/{id}/atender")
    @RequiereSesion(Acceso.ADMIN)
    public String atenderPorAdmin(@PathVariable Integer id, RedirectAttributes mensajes) {
        try {
            agenda.atenderComoAdmin(id);
            mensajes.addFlashAttribute("mensaje", "Cita marcada como atendida.");
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw ex;
            }
            mensajes.addFlashAttribute("error", ex.getReason());
        } catch (PessimisticLockingFailureException ex) {
            mensajes.addFlashAttribute("error", "Otra persona está actualizando esta cita. Revisa su estado e inténtalo de nuevo.");
        }
        return "redirect:/agenda";
    }

    @PostMapping("/veterinario/citas/{id}/atender")
    @RequiereSesion(Acceso.VETERINARIO)
    public String atender(@PathVariable Integer id, @SessionAttribute("usuarioId") Integer usuarioId,
                          RedirectAttributes mensajes) {
        try {
            agenda.atender(id, usuarioId);
            mensajes.addFlashAttribute("mensaje", "Cita marcada como atendida.");
        } catch (ResponseStatusException ex) {
            if (ex.getStatusCode().equals(HttpStatus.NOT_FOUND)) {
                throw ex;
            }
            mensajes.addFlashAttribute("error", ex.getReason());
        } catch (PessimisticLockingFailureException ex) {
            mensajes.addFlashAttribute("error", "Otra persona está actualizando esta cita. Revisa su estado e inténtalo de nuevo.");
        }
        return "redirect:/veterinario/citas";
    }

    private Cita buscar(Integer id) {
        return citas.findOneByIdCita(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la cita."));
    }

    private String formulario(Cita cita, Model modelo) {
        modelo.addAttribute("cita", cita);
        modelo.addAttribute("veterinarios", usuarios.findByActivoTrueAndRolNombre("Veterinario"));
        return "agenda/reprogramar";
    }
}
