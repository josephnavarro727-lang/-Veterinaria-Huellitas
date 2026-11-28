package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.entity.Rol;
import com.huellitas.veterinaria.entity.Usuario;
import com.huellitas.veterinaria.repository.RolRepository;
import com.huellitas.veterinaria.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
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
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Administración de cuentas de usuario y asignación de roles para el personal interno.
 */
@Controller
@RequestMapping("/admin/usuarios")
@RequiereSesion(Acceso.ADMIN)
public class UsuarioAdminController {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder encoder;

    public UsuarioAdminController(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.encoder = encoder;
    }

    @InitBinder("formulario")
    void prepararFormulario(WebDataBinder datos) {
        datos.setDeclarativeBinding(true);
        datos.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @GetMapping
    public String listar(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("formulario", new Formulario(null, null, null, null, null, true));
        return mostrar(model, null, q.trim());
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Usuario usuario = buscar(id);
        Integer idRol = usuario.getRol() == null ? null : usuario.getRol().getIdRol();
        model.addAttribute("formulario", new Formulario(
                usuario.getNombreCompleto(),
                usuario.getUsuario(),
                usuario.getCorreo(),
                null,
                idRol,
                Boolean.TRUE.equals(usuario.getActivo())
        ));
        return mostrar(model, id, "");
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("formulario") Formulario datos,
                          BindingResult errores,
                          Model model,
                          RedirectAttributes aviso) {
        return persistir(new Usuario(), datos, errores, null, model, aviso);
    }

    @PostMapping("/{id}/actualizar")
    public String actualizar(@PathVariable Integer id,
                             @Valid @ModelAttribute("formulario") Formulario datos,
                             BindingResult errores,
                             @SessionAttribute(name = "usuarioId", required = false) Integer sesionUsuarioId,
                             Model model,
                             RedirectAttributes aviso) {
        return persistir(buscar(id), datos, errores, sesionUsuarioId, model, aviso);
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
                                @SessionAttribute(name = "usuarioId", required = false) Integer sesionUsuarioId,
                                RedirectAttributes aviso) {
        Usuario cuenta = buscar(id);
        boolean nuevoEstado = !Boolean.TRUE.equals(cuenta.getActivo());
        if (!nuevoEstado && Objects.equals(sesionUsuarioId, cuenta.getIdUsuario())) {
            aviso.addFlashAttribute("error", "No puedes desactivar tu propia cuenta mientras tienes la sesión activa.");
            return "redirect:/admin/usuarios";
        }
        cuenta.setActivo(nuevoEstado);
        usuarios.saveAndFlush(cuenta);
        aviso.addFlashAttribute("mensaje", nuevoEstado ? "Usuario activado." : "Usuario desactivado.");
        return "redirect:/admin/usuarios";
    }

    private String persistir(Usuario cuenta,
                             Formulario datos,
                             BindingResult errores,
                             Integer sesionUsuarioId,
                             Model model,
                             RedirectAttributes aviso) {
        Integer id = cuenta.getIdUsuario();
        boolean nuevo = (id == null);

        if (nuevo && (datos.password() == null || datos.password().isBlank())) {
            errores.rejectValue("password", "password.Requerida", "Escribe una contraseña inicial.");
        } else if (datos.password() != null && !datos.password().isBlank()) {
            String clave = datos.password();
            if (clave.length() < 8 || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
                errores.rejectValue("password", "password.Longitud",
                        "La contraseña debe tener al menos 8 caracteres y hasta 72 bytes.");
            }
        }

        if (!nuevo && !datos.activo() && Objects.equals(sesionUsuarioId, id)) {
            errores.rejectValue("activo", "activo.Propio",
                    "No puedes desactivar tu propia cuenta mientras tienes la sesión activa.");
        }

        if (errores.hasErrors()) {
            return mostrar(model, id, "");
        }

        boolean usuarioOcupado = usuarios.findByUsuarioIgnoreCase(datos.usuario())
                .filter(otro -> !otro.getIdUsuario().equals(id))
                .isPresent();
        if (usuarioOcupado) {
            errores.rejectValue("usuario", "usuario.Duplicado", "Ese nombre de usuario ya está registrado.");
            return mostrar(model, id, "");
        }

        Rol rol = roles.findById(datos.idRol()).orElse(null);
        if (rol == null) {
            errores.rejectValue("idRol", "rol.Invalido", "Selecciona un rol válido.");
            return mostrar(model, id, "");
        }

        cuenta.setNombreCompleto(datos.nombreCompleto());
        cuenta.setUsuario(datos.usuario());
        cuenta.setCorreo(datos.correo());
        cuenta.setRol(rol);
        cuenta.setActivo(datos.activo());
        if (datos.password() != null && !datos.password().isBlank()) {
            cuenta.setPasswordHash(encoder.encode(datos.password()));
        }

        try {
            usuarios.saveAndFlush(cuenta);
        } catch (DataIntegrityViolationException ex) {
            errores.rejectValue("usuario", "usuario.Duplicado", "Ese nombre de usuario ya está registrado.");
            return mostrar(model, id, "");
        }

        aviso.addFlashAttribute("mensaje", nuevo ? "Usuario registrado." : "Usuario actualizado.");
        return "redirect:/admin/usuarios";
    }

    private Usuario buscar(Integer id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
    }

    private String mostrar(Model model, Integer editarId, String texto) {
        model.addAttribute("editarId", editarId);
        model.addAttribute("q", texto);
        model.addAttribute("roles", roles.findAll(Sort.by("idRol")));
        model.addAttribute("usuarios", usuarios.buscar(texto));
        return "admin/usuarios";
    }

    public record Formulario(
            @NotBlank(message = "Escribe el nombre completo.")
            @Size(max = 100, message = "El nombre admite hasta 100 caracteres.") String nombreCompleto,
            @NotBlank(message = "Escribe el nombre de usuario.")
            @Size(max = 50, message = "El usuario admite hasta 50 caracteres.") String usuario,
            @Email(message = "Escribe un correo válido.")
            @Size(max = 120, message = "El correo admite hasta 120 caracteres.") String correo,
            String password,
            @NotNull(message = "Selecciona un rol.") Integer idRol,
            boolean activo) {
    }
}
