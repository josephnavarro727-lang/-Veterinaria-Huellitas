package com.huellitas.veterinaria;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.config.SesionConfig;
import com.huellitas.veterinaria.entity.Cita;
import com.huellitas.veterinaria.entity.Mascota;
import com.huellitas.veterinaria.entity.Propietario;
import com.huellitas.veterinaria.entity.Rol;
import com.huellitas.veterinaria.entity.Servicio;
import com.huellitas.veterinaria.entity.Usuario;
import com.huellitas.veterinaria.repository.CategoriaRepository;
import com.huellitas.veterinaria.repository.CitaRepository;
import com.huellitas.veterinaria.repository.ConsultaContactoRepository;
import com.huellitas.veterinaria.repository.MascotaRepository;
import com.huellitas.veterinaria.repository.PropietarioRepository;
import com.huellitas.veterinaria.repository.RolRepository;
import com.huellitas.veterinaria.repository.ServicioRepository;
import com.huellitas.veterinaria.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdministracionYReportesIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired RolRepository roles;
    @Autowired UsuarioRepository usuarios;
    @Autowired PropietarioRepository propietarios;
    @Autowired MascotaRepository mascotas;
    @Autowired ServicioRepository servicios;
    @Autowired CategoriaRepository categorias;
    @Autowired CitaRepository citas;
    @Autowired ConsultaContactoRepository contactos;
    @Autowired PasswordEncoder encoder;

    private Rol rolAdmin;
    private Rol rolRecepcion;
    private Rol rolVet;
    private Usuario admin;
    private Usuario vet;
    private Mascota mascota;
    private Servicio servicio;

    @BeforeEach
    void preparar() {
        citas.deleteAll();
        contactos.deleteAll();
        mascotas.deleteAll();
        propietarios.deleteAll();
        usuarios.deleteAll();
        roles.deleteAll();
        servicios.deleteAll();
        categorias.deleteAll();

        rolAdmin = crearRol("Administrador");
        rolRecepcion = crearRol("Recepcionista");
        rolVet = crearRol("Veterinario");

        admin = crearUsuario("admin_panel", "Administrador Principal", rolAdmin);
        vet = crearUsuario("vet_panel", "Doctora Sofía", rolVet);

        Propietario prop = new Propietario();
        prop.setNombre("Carlos Méndez");
        prop.setCedula("ADMIN-TEST-1");
        prop = propietarios.save(prop);

        mascota = new Mascota();
        mascota.setNombre("Max");
        mascota.setTipo("Perro");
        mascota.setIdPropietario(prop.getIdPropietario());
        mascota = mascotas.save(mascota);

        servicio = new Servicio();
        servicio.setNombre("Consulta general");
        servicio.setActivo(true);
        servicio = servicios.save(servicio);
    }

    @Test
    void soloAdministradorGestionaUsuariosYReportes() throws Exception {
        for (String ruta : new String[]{"/admin/usuarios", "/admin/reportes"}) {
            mvc.perform(get(ruta)).andExpect(redirectedUrl("/login"));
            mvc.perform(get(ruta).session(sesion(Acceso.RECEPCIONISTA, 99))).andExpect(status().isForbidden());
            mvc.perform(get(ruta).session(sesion(Acceso.VETERINARIO, vet.getIdUsuario()))).andExpect(status().isForbidden());
            mvc.perform(get(ruta).session(sesion(Acceso.ADMIN, admin.getIdUsuario()))).andExpect(status().isOk());
        }
    }

    @Test
    void administradorCreaEditaBuscaYDesactivaUsuarios() throws Exception {
        var sesionAdmin = sesion(Acceso.ADMIN, admin.getIdUsuario());

        mvc.perform(publicar(sesionAdmin, "/admin/usuarios/guardar")
                        .param("nombreCompleto", "Laura Jiménez")
                        .param("usuario", "laura_recep")
                        .param("correo", "laura@example.com")
                        .param("password", "ClaveSegura123")
                        .param("idRol", rolRecepcion.getIdRol().toString())
                        .param("activo", "true"))
                .andExpect(redirectedUrl("/admin/usuarios"));

        Usuario creada = usuarios.findByUsuario("laura_recep").orElseThrow();
        assertThat(encoder.matches("ClaveSegura123", creada.getPasswordHash())).isTrue();
        assertThat(creada.getRol().getNombre()).isEqualTo("Recepcionista");

        // Rechaza nombre de usuario duplicado (insensible a mayúsculas).
        mvc.perform(publicar(sesionAdmin, "/admin/usuarios/guardar")
                        .param("nombreCompleto", "Otra Persona")
                        .param("usuario", "LAURA_RECEP")
                        .param("password", "ClaveSegura123")
                        .param("idRol", rolRecepcion.getIdRol().toString())
                        .param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ese nombre de usuario ya está registrado.")));

        // Actualiza sin cambiar la contraseña si el campo se deja vacío.
        mvc.perform(publicar(sesionAdmin, "/admin/usuarios/" + creada.getIdUsuario() + "/actualizar")
                        .param("nombreCompleto", "Laura Jiménez Mora")
                        .param("usuario", "laura_recep")
                        .param("correo", "laura.mora@example.com")
                        .param("password", "")
                        .param("idRol", rolVet.getIdRol().toString())
                        .param("activo", "true"))
                .andExpect(redirectedUrl("/admin/usuarios"));

        Usuario editada = usuarios.findById(creada.getIdUsuario()).orElseThrow();
        assertThat(editada.getNombreCompleto()).isEqualTo("Laura Jiménez Mora");
        assertThat(editada.getRol().getNombre()).isEqualTo("Veterinario");
        assertThat(encoder.matches("ClaveSegura123", editada.getPasswordHash())).isTrue();

        // Búsqueda por texto y desactivación.
        mvc.perform(get("/admin/usuarios").param("q", "laura").session(sesionAdmin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Laura Jiménez Mora")));

        mvc.perform(publicar(sesionAdmin, "/admin/usuarios/" + creada.getIdUsuario() + "/estado"))
                .andExpect(redirectedUrl("/admin/usuarios"));
        assertThat(usuarios.findById(creada.getIdUsuario()).orElseThrow().getActivo()).isFalse();

        // El administrador no puede desactivar su propia cuenta en sesión.
        mvc.perform(publicar(sesionAdmin, "/admin/usuarios/" + admin.getIdUsuario() + "/estado"))
                .andExpect(redirectedUrl("/admin/usuarios"));
        assertThat(usuarios.findById(admin.getIdUsuario()).orElseThrow().getActivo()).isTrue();
    }

    @Test
    void agendaFiltraCitasYPermiteAAdminMarcarAtendida() throws Exception {
        LocalDate hoy = LocalDate.now().plusDays(3);
        Cita pendiente = crearCita(hoy, LocalTime.of(9, 0), "Pendiente", "Control anual");
        crearCita(hoy.plusDays(1), LocalTime.of(10, 0), "Cancelada", "Baño cancelado");

        var sesionAdmin = sesion(Acceso.ADMIN, admin.getIdUsuario());
        var sesionRecep = sesion(Acceso.RECEPCIONISTA, 50);

        mvc.perform(get("/agenda").param("estado", "Pendiente").session(sesionRecep))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Control anual")))
                .andExpect(content().string(not(containsString("Baño cancelado"))));

        // Recepción no puede marcar como atendida; Admin sí.
        mvc.perform(publicar(sesionRecep, "/agenda/" + pendiente.getIdCita() + "/atender"))
                .andExpect(status().isForbidden());
        mvc.perform(publicar(sesionAdmin, "/agenda/" + pendiente.getIdCita() + "/atender"))
                .andExpect(redirectedUrl("/agenda"));
        assertThat(citas.findById(pendiente.getIdCita()).orElseThrow().getEstado()).isEqualTo("Atendida");
    }

    @Test
    void reporteMuestraConteosPorEstadoYValidaRangoFechas() throws Exception {
        LocalDate base = LocalDate.now().plusDays(5);
        crearCita(base, LocalTime.of(8, 0), "Pendiente", "Vacuna");
        crearCita(base, LocalTime.of(9, 0), "Atendida", "Chequeo");
        crearCita(base.plusDays(10), LocalTime.of(10, 0), "Cancelada", "Revisión");

        var sesionAdmin = sesion(Acceso.ADMIN, admin.getIdUsuario());
        mvc.perform(get("/admin/reportes").session(sesionAdmin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Reporte general y control de citas")))
                .andExpect(content().string(containsString("Doctora Sofía")));

        mvc.perform(get("/admin/reportes")
                        .param("desde", base.plusDays(5).toString())
                        .param("hasta", base.toString())
                        .session(sesionAdmin))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La fecha inicial no puede ser posterior a la fecha final.")));
    }

    private Rol crearRol(String nombre) {
        Rol r = new Rol();
        r.setNombre(nombre);
        return roles.save(r);
    }

    private Usuario crearUsuario(String user, String nombre, Rol rol) {
        Usuario u = new Usuario();
        u.setUsuario(user);
        u.setNombreCompleto(nombre);
        u.setRol(rol);
        u.setActivo(true);
        u.setPasswordHash(encoder.encode("ClaveInicial123"));
        return usuarios.save(u);
    }

    private Cita crearCita(LocalDate fecha, LocalTime hora, String estado, String motivo) {
        Cita c = new Cita();
        c.setIdMascota(mascota.getIdMascota());
        c.setIdServicio(servicio.getIdServicio());
        c.setIdVeterinario(vet.getIdUsuario());
        c.setFecha(fecha);
        c.setHora(hora);
        c.setDuracionMinutos(30);
        c.setEstado(estado);
        c.setMotivoConsulta(motivo);
        return citas.save(c);
    }

    private MockHttpSession sesion(Acceso rol, Integer usuarioId) {
        var sesion = new MockHttpSession();
        sesion.setAttribute("usuario", "usuario_test");
        sesion.setAttribute("usuarioId", usuarioId);
        sesion.setAttribute("rol", rol);
        sesion.setAttribute(SesionConfig.ATRIBUTO_CSRF, "csrf-admin-test");
        return sesion;
    }

    private MockHttpServletRequestBuilder publicar(MockHttpSession sesion, String ruta) {
        return post(ruta).session(sesion).param("_csrf", (String) sesion.getAttribute(SesionConfig.ATRIBUTO_CSRF));
    }
}
