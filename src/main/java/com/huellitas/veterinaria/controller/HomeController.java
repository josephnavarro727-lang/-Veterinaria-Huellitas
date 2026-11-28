package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.entity.Categoria;
import com.huellitas.veterinaria.entity.Servicio;
import com.huellitas.veterinaria.repository.ServicioRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Controller
public class HomeController {
    private static final Map<String, String> IMAGENES_SERVICIOS = Map.of(
            "Consulta veterinaria", "/consulta.png",
            "Vacunación", "/vacunacion.png",
            "Baño y cuidado", "/bano.png",
            "Peluquería", "/peluqueria.png",
            "Limpieza dental", "/dental.png",
            "Emergencias", "/emergencias.png"
    );

    private final ServicioRepository servicios;

    public HomeController(ServicioRepository servicios) {
        this.servicios = servicios;
    }

    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("serviciosDestacados", servicios.findTop3ByActivoTrueOrderByNombreAsc());
        model.addAttribute("totalServicios", servicios.countByActivoTrue());
        model.addAttribute("imagenesServicios", IMAGENES_SERVICIOS);
        return "index";
    }

    @GetMapping("/servicios")
    public String servicios(Model model) {
        List<Servicio> activos = servicios.findByActivoTrueOrderByNombreAsc();
        List<Categoria> categorias = activos.stream()
                .map(Servicio::getCategoria)
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.comparing(Categoria::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
        model.addAttribute("serviciosActivos", activos);
        model.addAttribute("categoriasActivas", categorias);
        model.addAttribute("hayServiciosSinCategoria", activos.stream().anyMatch(s -> s.getCategoria() == null));
        model.addAttribute("imagenesServicios", IMAGENES_SERVICIOS);
        return "servicios";
    }

    @GetMapping("/registro")
    public String registro() {
        return "registro";
    }

    @GetMapping("/citas")
    public String citas() {
        return "citas";
    }

    @GetMapping("/contacto")
    public String contacto() {
        return "contacto";
    }
}
