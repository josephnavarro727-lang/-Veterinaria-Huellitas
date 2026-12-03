package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.entity.Cita;
import com.huellitas.veterinaria.repository.CitaRepository;
import com.huellitas.veterinaria.repository.ConsultaContactoRepository;
import com.huellitas.veterinaria.repository.MascotaRepository;
import com.huellitas.veterinaria.repository.PropietarioRepository;
import com.huellitas.veterinaria.repository.ServicioRepository;
import com.huellitas.veterinaria.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reporte básico de citas por estado, servicio y veterinario para el perfil Administrador.
 */
@Controller
@RequestMapping("/admin/reportes")
@RequiereSesion(Acceso.ADMIN)
public class ReporteController {

    private final CitaRepository citas;
    private final PropietarioRepository propietarios;
    private final MascotaRepository mascotas;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;
    private final ConsultaContactoRepository consultas;

    public ReporteController(CitaRepository citas,
                             PropietarioRepository propietarios,
                             MascotaRepository mascotas,
                             ServicioRepository servicios,
                             UsuarioRepository usuarios,
                             ConsultaContactoRepository consultas) {
        this.citas = citas;
        this.propietarios = propietarios;
        this.mascotas = mascotas;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.consultas = consultas;
    }

    @GetMapping
    public String verReporte(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            Model model) {

        boolean rangoInvalido = desde != null && hasta != null && desde.isAfter(hasta);
        List<Cita> todas = citas.findAllByOrderByFechaDescHoraDescIdCitaDesc();
        List<Cita> filtradas = rangoInvalido ? List.of() : todas.stream()
                .filter(c -> desde == null || !c.getFecha().isBefore(desde))
                .filter(c -> hasta == null || !c.getFecha().isAfter(hasta))
                .toList();

        long pendientes = filtradas.stream().filter(c -> "Pendiente".equals(c.getEstado())).count();
        long atendidas = filtradas.stream().filter(c -> "Atendida".equals(c.getEstado())).count();
        long canceladas = filtradas.stream().filter(c -> "Cancelada".equals(c.getEstado())).count();

        if (rangoInvalido) {
            model.addAttribute("error", "La fecha inicial no puede ser posterior a la fecha final.");
        }

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("totalCitas", filtradas.size());
        model.addAttribute("pendientes", pendientes);
        model.addAttribute("atendidas", atendidas);
        model.addAttribute("canceladas", canceladas);
        model.addAttribute("resumenServicios", agrupar(filtradas, c -> c.getServicio().getNombre()));
        model.addAttribute("resumenVeterinarios", agrupar(filtradas,
                c -> c.getVeterinario() != null ? c.getVeterinario().getNombreCompleto() : "Sin asignar"));

        model.addAttribute("totalPropietarios", propietarios.count());
        model.addAttribute("totalMascotas", mascotas.count());
        model.addAttribute("totalServiciosActivos", servicios.countByActivoTrue());
        model.addAttribute("totalUsuariosActivos", usuarios.countByActivoTrue());
        model.addAttribute("consultas", consultas.findAll(Sort.by(Sort.Direction.DESC, "idConsulta")));

        return "admin/reportes";
    }

    private List<FilaResumen> agrupar(List<Cita> lista, java.util.function.Function<Cita, String> extractor) {
        Map<String, long[]> conteo = new LinkedHashMap<>();
        for (Cita c : lista) {
            String clave = extractor.apply(c);
            long[] datos = conteo.computeIfAbsent(clave, k -> new long[4]);
            datos[0]++;
            if ("Pendiente".equals(c.getEstado())) datos[1]++;
            else if ("Atendida".equals(c.getEstado())) datos[2]++;
            else if ("Cancelada".equals(c.getEstado())) datos[3]++;
        }
        return conteo.entrySet().stream()
                .map(e -> new FilaResumen(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2], e.getValue()[3]))
                .sorted(Comparator.comparingLong(FilaResumen::total).reversed().thenComparing(FilaResumen::nombre))
                .toList();
    }

    public record FilaResumen(String nombre, long total, long pendientes, long atendidas, long canceladas) {
    }
}
