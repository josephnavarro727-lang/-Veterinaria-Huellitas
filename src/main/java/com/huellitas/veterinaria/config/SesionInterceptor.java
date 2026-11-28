package com.huellitas.veterinaria.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.ModelAndViewDefiningException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

import static com.huellitas.veterinaria.config.SesionConfig.ATRIBUTO_CSRF;

class SesionInterceptor implements HandlerInterceptor {
    static final String CAMPO_CSRF = "_csrf";
    private static final String CABECERA_CSRF = "X-CSRF-TOKEN";
    private static final Set<String> METODOS_SEGUROS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private final SecureRandom random = new SecureRandom();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod metodo)) {
            return true;
        }

        HttpSession sesion = request.getSession(false);
        Acceso rol = rolDe(sesion);
        boolean api = metodo.getBeanType().isAnnotationPresent(RestController.class);
        RequiereSesion acceso = metodo.getMethodAnnotation(RequiereSesion.class);
        if (acceso == null) {
            acceso = metodo.getBeanType().getAnnotation(RequiereSesion.class);
        }
        if (!api || acceso != null) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        }
        if (acceso != null && rol == null) {
            return rechazar(request, response, api, HttpStatus.UNAUTHORIZED, "Inicia sesión para continuar.");
        }
        if (acceso != null && acceso.value().length > 0 && !Arrays.asList(acceso.value()).contains(rol)) {
            return rechazar(request, response, api, HttpStatus.FORBIDDEN, "Tu rol no tiene permiso para esta acción.");
        }

        if (METODOS_SEGUROS.contains(request.getMethod())) {
            if (!api && ("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))) {
                request.setAttribute(ATRIBUTO_CSRF, tokenSesion(request.getSession()));
            }
            return true;
        }

        String esperado = sesion == null ? null : (String) sesion.getAttribute(ATRIBUTO_CSRF);
        String recibido = request.getHeader(CABECERA_CSRF);
        if (recibido == null) {
            recibido = request.getParameter(CAMPO_CSRF);
        }
        if (esperado == null || recibido == null || !MessageDigest.isEqual(
                esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8))) {
            return rechazar(request, response, api, HttpStatus.FORBIDDEN,
                    "La sesión del formulario venció. Recarga la página e inténtalo de nuevo.");
        }
        request.setAttribute(ATRIBUTO_CSRF, esperado);
        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
                           ModelAndView vista) {
        if (vista == null || (vista.getViewName() != null && vista.getViewName().startsWith("redirect:"))) {
            return;
        }
        Acceso rol = rolDe(request.getSession(false));
        vista.addObject("sesionActiva", rol != null);
        vista.addObject("puedeGestionarCatalogo", rol == Acceso.ADMIN);
        vista.addObject("puedeGestionarRecepcion", rol != null && rol.puedeGestionarRecepcion());
        vista.addObject("esVeterinario", rol == Acceso.VETERINARIO);
        Object token = request.getAttribute(ATRIBUTO_CSRF);
        if (token != null) {
            vista.addObject("_csrf", Map.of("token", token, "headerName", CABECERA_CSRF));
        }
    }

    private String tokenSesion(HttpSession sesion) {
        synchronized (sesion) {
            String token = (String) sesion.getAttribute(ATRIBUTO_CSRF);
            if (token == null) {
                byte[] datos = new byte[32];
                random.nextBytes(datos);
                token = Base64.getUrlEncoder().withoutPadding().encodeToString(datos);
                sesion.setAttribute(ATRIBUTO_CSRF, token);
            }
            return token;
        }
    }

    private Acceso rolDe(HttpSession sesion) {
        return sesion == null ? null : (Acceso) sesion.getAttribute("rol");
    }

    private boolean rechazar(HttpServletRequest request, HttpServletResponse response, boolean api,
                             HttpStatus estado, String mensaje) throws IOException, ModelAndViewDefiningException {
        if (api) {
            throw new ResponseStatusException(estado, mensaje);
        }
        if (estado == HttpStatus.UNAUTHORIZED) {
            response.sendRedirect(request.getContextPath() + "/login");
            return false;
        }
        throw new ModelAndViewDefiningException(new ModelAndView("acceso-denegado", Map.of("detalle", mensaje), estado));
    }
}
