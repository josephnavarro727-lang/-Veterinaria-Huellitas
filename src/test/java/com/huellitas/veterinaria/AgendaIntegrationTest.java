package com.huellitas.veterinaria;

import com.huellitas.veterinaria.config.Acceso;
import com.huellitas.veterinaria.entity.Cita;
import com.huellitas.veterinaria.entity.Mascota;
import com.huellitas.veterinaria.entity.Propietario;
import com.huellitas.veterinaria.entity.Rol;
import com.huellitas.veterinaria.entity.Servicio;
import com.huellitas.veterinaria.entity.Usuario;
import com.huellitas.veterinaria.repository.CitaRepository;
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
class AgendaIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired CitaRepository citas;
    @Autowired MascotaRepository mascotas;
    @Autowired PropietarioRepository propietarios;
    @Autowired ServicioRepository servicios;
    @Autowired UsuarioRepository usuarios;
    @Autowired RolRepository roles;

    private Usuario veterinario;
    private Usuario suplente;
    private Servicio servicio;
    private Mascota mascota;
    private LocalDate fecha;

    @BeforeEach
    void preparar() {
        citas.deleteAll();
        mascotas.deleteAll();
        propietarios.deleteAll();
        usuarios.deleteAll();
        roles.deleteAll();
        servicios.deleteAll();

        Rol rol = new Rol();
        rol.setNombre("Veterinario");
        rol = roles.save(rol);
        veterinario = veterinario("vet_agenda", rol);
        suplente = veterinario("vet_suplente", rol);

        Propietario propietario = new Propietario();
        propietario.setCedula("PRUEBA-AGENDA");
        propietario.setNombre("Responsable de Luna");
        propietario.setCorreo("agenda@example.com");
        propietario.setTelefono("88990011");
        propietario = propietarios.save(propietario);
        mascota = new Mascota();
        mascota.setIdPropietario(propietario.getIdPropietario());
        mascota.setTipo("Gato");
        mascota.setNombre("Luna");
        mascota = mascotas.save(mascota);
        servicio = new Servicio();
        servicio.setNombre("Consulta de prueba");
        servicio.setActivo(true);
        servicio = servicios.save(servicio);
        fecha = LocalDate.now().plusDays(10);
    }

    @Test
    void reprogramaSoloCuandoNoHayTraslapeYConservaLasCitasCanceladas() throws Exception {
        Cita inicial = cita(veterinario, 9, "Control");
        cita(suplente, 10, "Consulta reservada");
        var recepcion = sesion(Acceso.RECEPCIONISTA, null);
        mvc.perform(get("/agenda/" + inicial.getIdCita() + "/reprogramar").session(recepcion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Consulta de prueba")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));

        mvc.perform(reprogramar(recepcion, inicial, "10:15"))
                .andExpect(status().isConflict());
        assertThat(citas.findById(inicial.getIdCita()).orElseThrow().getIdVeterinario())
                .isEqualTo(veterinario.getIdUsuario());

        mvc.perform(reprogramar(recepcion, inicial, "10:30"))
                .andExpect(redirectedUrl("/agenda"));
        Cita reprogramada = citas.findById(inicial.getIdCita()).orElseThrow();
        assertThat(reprogramada.getIdVeterinario()).isEqualTo(suplente.getIdUsuario());
        assertThat(reprogramada.getHora()).isEqualTo(LocalTime.of(10, 30));
        assertThat(reprogramada.getDuracionMinutos()).isEqualTo(45);

        mvc.perform(publicar(recepcion, "/agenda/" + inicial.getIdCita() + "/cancelar"))
                .andExpect(redirectedUrl("/agenda"));
        assertThat(citas.findById(inicial.getIdCita()).orElseThrow().getEstado()).isEqualTo("Cancelada");
    }

    @Test
    void elVeterinarioSoloConsultaYAtiendeLasCitasAsignadasASuCuenta() throws Exception {
        Cita propia = cita(veterinario, 9, "Motivo propio");
        Cita ajena = cita(suplente, 9, "Motivo confidencial ajeno");
        var sesionVet = sesion(Acceso.VETERINARIO, veterinario.getIdUsuario());

        mvc.perform(get("/veterinario/citas").session(sesionVet))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Motivo propio")))
                .andExpect(content().string(not(containsString("Motivo confidencial ajeno"))));
        mvc.perform(get("/agenda").session(sesionVet)).andExpect(status().isForbidden());
        mvc.perform(get("/veterinario/citas")).andExpect(redirectedUrl("/login"));

        mvc.perform(publicar(sesionVet, "/veterinario/citas/" + ajena.getIdCita() + "/atender"))
                .andExpect(status().isNotFound());
        mvc.perform(publicar(sesionVet, "/veterinario/citas/" + propia.getIdCita() + "/atender"))
                .andExpect(redirectedUrl("/veterinario/citas"));
        assertThat(citas.findById(ajena.getIdCita()).orElseThrow().getEstado()).isEqualTo("Pendiente");
        assertThat(citas.findById(propia.getIdCita()).orElseThrow().getEstado()).isEqualTo("Atendida");
    }

    private Usuario veterinario(String nombre, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setUsuario(nombre);
        usuario.setNombreCompleto(nombre);
        usuario.setRol(rol);
        usuario.setPasswordHash("no utilizable");
        return usuarios.save(usuario);
    }

    private Cita cita(Usuario usuario, int hora, String motivo) {
        Cita cita = new Cita();
        cita.setIdVeterinario(usuario.getIdUsuario());
        cita.setIdMascota(mascota.getIdMascota());
        cita.setIdServicio(servicio.getIdServicio());
        cita.setFecha(fecha);
        cita.setHora(LocalTime.of(hora, 0));
        cita.setMotivoConsulta(motivo);
        return citas.save(cita);
    }

    private MockHttpSession sesion(Acceso acceso, Integer id) {
        var sesion = new MockHttpSession();
        sesion.setAttribute("usuario", "persona_de_prueba");
        sesion.setAttribute("usuarioId", id);
        sesion.setAttribute("rol", acceso);
        sesion.setAttribute("csrfToken", "token-de-prueba");
        return sesion;
    }

    private MockHttpServletRequestBuilder reprogramar(MockHttpSession sesion, Cita cita, String hora) {
        return publicar(sesion, "/agenda/" + cita.getIdCita() + "/reprogramar")
                .param("idVeterinario", suplente.getIdUsuario().toString())
                .param("fecha", fecha.toString())
                .param("hora", hora)
                .param("duracionMinutos", "45");
    }

    private MockHttpServletRequestBuilder publicar(MockHttpSession sesion, String ruta) {
        return post(ruta).session(sesion).param("_csrf", (String) sesion.getAttribute("csrfToken"));
    }
}
