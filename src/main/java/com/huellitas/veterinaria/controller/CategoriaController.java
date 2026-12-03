package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.entity.Categoria;
import com.huellitas.veterinaria.repository.CategoriaRepository;
import com.huellitas.veterinaria.repository.ServicioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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

import java.util.Objects;

@Controller
@RequestMapping("/categorias")
@RequiereSesion(Acceso.ADMIN)
public class CategoriaController {

    private final CategoriaRepository categorias;
    private final ServicioRepository servicios;

    public CategoriaController(CategoriaRepository categorias, ServicioRepository servicios) {
        this.categorias = categorias;
        this.servicios = servicios;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("categoria", new CategoriaFormulario(null, ""));
        return mostrarListado(model);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        Categoria categoria = buscar(id);
        model.addAttribute("categoria", new CategoriaFormulario(id, categoria.getNombre()));
        return mostrarListado(model);
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("categoria") CategoriaFormulario formulario,
                          BindingResult errores, Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            return mostrarListado(model);
        }

        String nombre = formulario.nombre().strip();
        if (categorias.findByNombreIgnoreCase(nombre)
                .filter(categoria -> !Objects.equals(formulario.id(), categoria.getId()))
                .isPresent()) {
            errores.rejectValue("nombre", "duplicado", "Ya existe una categoría con ese nombre.");
            return mostrarListado(model);
        }

        Categoria categoria = formulario.id() == null ? new Categoria() : buscar(formulario.id());
        categoria.setNombre(nombre);
        try {
            categorias.saveAndFlush(categoria);
        } catch (DataIntegrityViolationException ex) {
            errores.rejectValue("nombre", "duplicado", "Ya existe una categoría con ese nombre.");
            return mostrarListado(model);
        }

        redirect.addFlashAttribute("mensaje", "Categoría guardada.");
        return "redirect:/categorias";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Long id, RedirectAttributes redirect) {
        Categoria categoria = buscar(id);
        if (servicios.existsByCategoria_Id(id)) {
            redirect.addFlashAttribute("error", "Reasigna los servicios de esta categoría antes de eliminarla.");
            return "redirect:/categorias";
        }

        try {
            categorias.delete(categoria);
            redirect.addFlashAttribute("mensaje", "Categoría eliminada.");
        } catch (DataIntegrityViolationException ex) {
            redirect.addFlashAttribute("error", "Reasigna los servicios de esta categoría antes de eliminarla.");
        }
        return "redirect:/categorias";
    }

    private Categoria buscar(Long id) {
        return categorias.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría inexistente."));
    }

    private String mostrarListado(Model model) {
        model.addAttribute("categorias", categorias.findAllByOrderByNombreAsc());
        return "categorias/lista";
    }

    public record CategoriaFormulario(
            Long id,
            @NotBlank(message = "Escribe el nombre de la categoría.")
            @Size(max = 255, message = "Usa hasta 255 caracteres.") String nombre) {
    }
}
