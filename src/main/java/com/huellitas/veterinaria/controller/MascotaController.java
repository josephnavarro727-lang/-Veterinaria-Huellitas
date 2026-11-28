package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.entity.Mascota;
import com.huellitas.veterinaria.entity.Propietario;
import com.huellitas.veterinaria.repository.CitaRepository;
import com.huellitas.veterinaria.repository.MascotaRepository;
import com.huellitas.veterinaria.repository.PropietarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/mascotas")
@RequiereSesion({Acceso.ADMIN, Acceso.RECEPCIONISTA})
public class MascotaController {

    private final MascotaRepository mascotas;
    private final PropietarioRepository propietarios;
    private final CitaRepository citas;

    public MascotaController(MascotaRepository mascotas, PropietarioRepository propietarios, CitaRepository citas) {
        this.mascotas = mascotas;
        this.propietarios = propietarios;
        this.citas = citas;
    }

    @InitBinder("formulario")
    void prepararFormulario(WebDataBinder datos) {
        datos.setDeclarativeBinding(true);
        datos.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer propietarioId,
                         @RequestParam(defaultValue = "") String q, Model model) {
        Propietario filtro = null;
        if (propietarioId != null) {
            filtro = propietarios.findById(propietarioId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propietario no encontrado."));
        }
        model.addAttribute("formulario", new Formulario(null, null, null, null, null, propietarioId));
        return mostrar(model, null, filtro, q.trim());
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Mascota mascota = buscar(id);
        model.addAttribute("formulario", new Formulario(mascota.getNombre(), mascota.getTipo(),
                mascota.getRaza(), mascota.getEdad(), mascota.getObservaciones(), mascota.getIdPropietario()));
        return mostrar(model, id, null, "");
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("formulario") Formulario datos, BindingResult errores,
                          Model model, RedirectAttributes aviso) {
        return persistir(new Mascota(), datos, errores, model, aviso);
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Integer id, @Valid @ModelAttribute("formulario") Formulario datos,
                             BindingResult errores, Model model, RedirectAttributes aviso) {
        return persistir(buscar(id), datos, errores, model, aviso);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes aviso) {
        Mascota mascota = buscar(id);
        String error = "Esta mascota tiene citas registradas.";
        if (citas.existsByIdMascota(id)) {
            aviso.addFlashAttribute("error", error);
            return "redirect:/mascotas";
        }
        try {
            mascotas.delete(mascota);
            aviso.addFlashAttribute("mensaje", "Mascota eliminada.");
        } catch (DataIntegrityViolationException ex) {
            aviso.addFlashAttribute("error", error);
        }
        return "redirect:/mascotas";
    }

    private String persistir(Mascota mascota, Formulario datos, BindingResult errores,
                             Model model, RedirectAttributes aviso) {
        Integer id = mascota.getIdMascota();
        if (errores.hasErrors()) {
            return mostrar(model, id, null, "");
        }
        if (!propietarios.existsById(datos.idPropietario())) {
            errores.rejectValue("idPropietario", "propietario.Invalido", "El propietario seleccionado no existe.");
            return mostrar(model, id, null, "");
        }
        mascota.setNombre(datos.nombre());
        mascota.setTipo(datos.tipo());
        mascota.setRaza(datos.raza());
        mascota.setEdad(datos.edad());
        mascota.setObservaciones(datos.observaciones());
        mascota.setIdPropietario(datos.idPropietario());
        try {
            mascotas.saveAndFlush(mascota);
        } catch (DataIntegrityViolationException ex) {
            errores.rejectValue("idPropietario", "propietario.Invalido", "El propietario seleccionado no existe.");
            return mostrar(model, id, null, "");
        }
        aviso.addFlashAttribute("mensaje", id == null ? "Mascota registrada." : "Mascota actualizada.");
        return "redirect:/mascotas";
    }

    private Mascota buscar(Integer id) {
        return mascotas.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Mascota no encontrada."));
    }

    private String mostrar(Model model, Integer editarId, Propietario filtro, String texto) {
        model.addAttribute("editarId", editarId);
        model.addAttribute("filtro", filtro);
        model.addAttribute("q", texto);
        model.addAttribute("propietarios", propietarios.findAll(Sort.by("nombre", "idPropietario")));
        model.addAttribute("mascotas", mascotas.buscar(filtro == null ? null : filtro.getIdPropietario(), texto));
        return "pacientes/mascotas";
    }

    public record Formulario(
            @NotBlank(message = "Escribe el nombre.")
            @Size(max = 100, message = "El nombre admite hasta 100 caracteres.") String nombre,
            @NotBlank(message = "Escribe el tipo de mascota.")
            @Size(max = 50, message = "El tipo admite hasta 50 caracteres.") String tipo,
            @Size(max = 100, message = "La raza admite hasta 100 caracteres.") String raza,
            @PositiveOrZero(message = "La edad debe ser cero o mayor.") Integer edad,
            @Size(max = 5000, message = "Las observaciones admiten hasta 5000 caracteres.") String observaciones,
            @NotNull(message = "Selecciona un propietario.") Integer idPropietario) {
    }
}
