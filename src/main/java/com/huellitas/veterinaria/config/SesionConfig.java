package com.huellitas.veterinaria.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.support.RequestDataValueProcessor;

import java.util.Map;

@Configuration
public class SesionConfig implements WebMvcConfigurer {
    public static final String ATRIBUTO_CSRF = "csrfToken";
    private static final String FORMULARIO_POST = SesionConfig.class.getName() + ".formularioPost";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SesionInterceptor());
    }

    @Bean
    public RequestDataValueProcessor requestDataValueProcessor() {
        return new RequestDataValueProcessor() {
            @Override
            public String processAction(HttpServletRequest request, String action, String method) {
                request.setAttribute(FORMULARIO_POST, "POST".equalsIgnoreCase(method));
                return action;
            }

            @Override
            public String processFormFieldValue(HttpServletRequest request, String name, String value, String type) {
                return value;
            }

            @Override
            public Map<String, String> getExtraHiddenFields(HttpServletRequest request) {
                String token = (String) request.getAttribute(ATRIBUTO_CSRF);
                if (token != null && Boolean.TRUE.equals(request.getAttribute(FORMULARIO_POST))) {
                    return Map.of(SesionInterceptor.CAMPO_CSRF, token);
                }
                return Map.of();
            }

            @Override
            public String processUrl(HttpServletRequest request, String url) {
                return url;
            }
        };
    }
}
