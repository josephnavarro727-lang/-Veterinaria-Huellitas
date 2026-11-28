package com.huellitas.veterinaria.controller;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.RequiereSesion;
import com.huellitas.veterinaria.config.SesionConfig;
import com.huellitas.veterinaria.entity.Usuario;
import com.huellitas.veterinaria.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.nio.charset.StandardCharsets;

@Controller
public class LoginController {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    public LoginController(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.encoder = encoder;
    }

    @GetMapping("/login")
    public String mostrarLogin(@SessionAttribute(name = "rol", required = false) Acceso rol) {
        return rol == null ? "login" : "redirect:/panel";
    }

    @PostMapping("/login")
    public String iniciarSesion(@RequestParam String username, @RequestParam String password,
                               HttpServletRequest request) {
        String nombre = username.trim();
        if (nombre.isEmpty() || nombre.length() > 100 || password.isEmpty()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return "redirect:/login?error";
        }
        Usuario cuenta = usuarios.findByUsuario(nombre).orElse(null);
        if (cuenta == null || !Boolean.TRUE.equals(cuenta.getActivo()) || cuenta.getRol() == null
                || !encoder.matches(password, cuenta.getPasswordHash())) {
            return "redirect:/login?error";
        }
        String nombreRol = cuenta.getRol().getNombre();
        Acceso rol = Acceso.desdeNombre(nombreRol);
        if (rol == null) {
            return "redirect:/login?error";
        }

        HttpSession sesion = request.getSession();
        synchronized (sesion) {
            if (sesion.getAttribute("rol") == null) {
                request.changeSessionId();
                sesion.removeAttribute(SesionConfig.ATRIBUTO_CSRF);
                sesion.setAttribute("usuario", cuenta.getUsuario());
                sesion.setAttribute("usuarioId", cuenta.getIdUsuario());
                sesion.setAttribute("nombreRol", nombreRol);
                sesion.setAttribute("rol", rol);
            }
        }
        return "redirect:/panel";
    }

    @RequiereSesion
    @GetMapping("/panel")
    public String mostrarPanel() {
        return "panel";
    }

    @PostMapping("/logout")
    public String cerrarSesion(HttpServletRequest request) {
        request.getSession().invalidate();
        return "redirect:/login?logout";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "acceso-denegado";
    }
}
