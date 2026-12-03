package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.entity.Categoria;
import com.huellitas.veterinaria.entity.Servicio;
import com.huellitas.veterinaria.repository.CategoriaRepository;
import com.huellitas.veterinaria.repository.ServicioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/servicios")
@RequiereSesion(Acceso.ADMIN)
public class ServicioAdminController {

    private final ServicioRepository servicios;
    private final CategoriaRepository categorias;

    public ServicioAdminController(ServicioRepository servicios, CategoriaRepository categorias) {
        this.servicios = servicios;
        this.categorias = categorias;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("servicio", new ServicioFormulario(null, "", "", null, true, null));
        return mostrarListado(model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Servicio servicio = buscar(id);
        Categoria categoria = servicio.getCategoria();
        Long categoriaId = categoria == null ? null : categoria.getId();
        model.addAttribute("servicio", new ServicioFormulario(id, servicio.getNombre(), servicio.getDescripcion(),
                servicio.getPrecio(), Boolean.TRUE.equals(servicio.getActivo()), categoriaId));
        return mostrarListado(model);
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("servicio") ServicioFormulario formulario,
                          BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            return mostrarListado(model);
        }

        Categoria categoria = categorias.findById(formulario.categoriaId()).orElse(null);
        if (categoria == null) {
            errores.rejectValue("categoriaId", "inexistente", "Selecciona una categoría vigente.");
            return mostrarListado(model);
        }

        Servicio servicio = formulario.id() == null ? new Servicio() : buscar(formulario.id());
        servicio.setNombre(formulario.nombre().strip());
        servicio.setDescripcion(formulario.descripcion() == null ? null : formulario.descripcion().strip());
        servicio.setPrecio(formulario.precio());
        servicio.setActivo(formulario.activo());
        servicio.setCategoria(categoria);
        try {
            servicios.saveAndFlush(servicio);
        } catch (DataIntegrityViolationException ex) {
            errores.reject("integridad", "No se pudo guardar el servicio. Comprueba sus datos y la categoría elegida.");
            return mostrarListado(model);
        }

        redirect.addFlashAttribute("mensaje", "Servicio guardado.");
        return "redirect:/admin/servicios";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes redirect) {
        Servicio servicio = buscar(id);
        try {
            servicios.delete(servicio);
            redirect.addFlashAttribute("mensaje", "Servicio eliminado.");
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "Hay citas asociadas al servicio. Puedes desactivarlo desde Editar.");
        }
        return "redirect:/admin/servicios";
    }

    private Servicio buscar(Integer id) {
        return servicios.findByIdServicio(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Servicio inexistente."));
    }

    private String mostrarListado(Model model) {
        model.addAttribute("servicios", servicios.findAllByOrderByNombreAsc());
        model.addAttribute("categorias", categorias.findAllByOrderByNombreAsc());
        return "catalogo/servicios";
    }

    public record ServicioFormulario(
            Integer id,
            @NotBlank(message = "Escribe el nombre del servicio.")
            @Size(max = 255, message = "Usa hasta 255 caracteres.") String nombre,
            @Size(max = 255, message = "Usa hasta 255 caracteres.") String descripcion,
            @DecimalMin(value = "0", message = "El precio debe ser cero o mayor.")
            @Digits(integer = 10, fraction = 2, message = "Usa hasta 10 dígitos enteros y 2 decimales.") BigDecimal precio,
            boolean activo,
            @NotNull(message = "Selecciona una categoría.") Long categoriaId) {
    }
}
