package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.entity.Propietario;
import com.huellitas.veterinaria.repository.MascotaRepository;
import com.huellitas.veterinaria.repository.PropietarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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
@RequestMapping("/propietarios")
@RequiereSesion({Acceso.ADMIN, Acceso.RECEPCIONISTA})
public class PropietarioController {

    private final PropietarioRepository propietarios;
    private final MascotaRepository mascotas;

    public PropietarioController(PropietarioRepository propietarios, MascotaRepository mascotas) {
        this.propietarios = propietarios;
        this.mascotas = mascotas;
    }

    @InitBinder("formulario")
    void prepararFormulario(WebDataBinder datos) {
        datos.setDeclarativeBinding(true);
        datos.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("formulario", new Formulario(null, null, null, null));
        return mostrar(model, null, q.trim());
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Propietario propietario = buscar(id);
        model.addAttribute("formulario", new Formulario(propietario.getNombre(), propietario.getCedula(),
                propietario.getTelefono(), propietario.getCorreo()));
        return mostrar(model, id, "");
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("formulario") Formulario datos, BindingResult errores,
                          Model model, RedirectAttributes aviso) {
        return persistir(new Propietario(), datos, errores, model, aviso);
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Integer id, @Valid @ModelAttribute("formulario") Formulario datos,
                             BindingResult errores, Model model, RedirectAttributes aviso) {
        return persistir(buscar(id), datos, errores, model, aviso);
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, RedirectAttributes aviso) {
        Propietario propietario = buscar(id);
        String error = "Este propietario tiene mascotas registradas.";
        if (mascotas.existsByIdPropietario(id)) {
            aviso.addFlashAttribute("error", error);
            return "redirect:/propietarios";
        }
        try {
            propietarios.delete(propietario);
            aviso.addFlashAttribute("mensaje", "Propietario eliminado.");
        } catch (DataIntegrityViolationException ex) {
            aviso.addFlashAttribute("error", error);
        }
        return "redirect:/propietarios";
    }

    private String persistir(Propietario propietario, Formulario datos, BindingResult errores,
                             Model model, RedirectAttributes aviso) {
        Integer id = propietario.getIdPropietario();
        if (errores.hasErrors()) {
            return mostrar(model, id, "");
        }
        boolean cedulaOcupada = propietarios.findByCedula(datos.cedula())
                .filter(otro -> !otro.getIdPropietario().equals(id))
                .isPresent();
        if (cedulaOcupada) {
            errores.rejectValue("cedula", "cedula.Duplicada", "La cédula ya está registrada.");
            return mostrar(model, id, "");
        }
        propietario.setNombre(datos.nombre());
        propietario.setCedula(datos.cedula());
        propietario.setTelefono(datos.telefono());
        propietario.setCorreo(datos.correo());
        try {
            propietarios.saveAndFlush(propietario);
        } catch (DataIntegrityViolationException ex) {
            errores.rejectValue("cedula", "cedula.Duplicada", "La cédula ya está registrada.");
            return mostrar(model, id, "");
        }
        aviso.addFlashAttribute("mensaje", id == null ? "Propietario registrado." : "Propietario actualizado.");
        return "redirect:/propietarios";
    }

    private Propietario buscar(Integer id) {
        return propietarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Propietario no encontrado."));
    }

    private String mostrar(Model model, Integer editarId, String texto) {
        model.addAttribute("editarId", editarId);
        model.addAttribute("q", texto);
        model.addAttribute("propietarios", texto.isEmpty()
                ? propietarios.findAll(Sort.by("nombre", "idPropietario"))
                : propietarios.findByNombreContainingIgnoreCaseOrCedulaContainingIgnoreCaseOrderByNombreAscIdPropietarioAsc(
                        texto, texto));
        return "pacientes/propietarios";
    }

    public record Formulario(
            @NotBlank(message = "Escribe el nombre.")
            @Size(max = 100, message = "El nombre admite hasta 100 caracteres.") String nombre,
            @NotBlank(message = "Escribe la cédula.")
            @Size(max = 30, message = "La cédula admite hasta 30 caracteres.") String cedula,
            @Size(max = 20, message = "El teléfono admite hasta 20 caracteres.") String telefono,
            @Email(message = "Escribe un correo válido.")
            @Size(max = 100, message = "El correo admite hasta 100 caracteres.") String correo) {
    }
}
