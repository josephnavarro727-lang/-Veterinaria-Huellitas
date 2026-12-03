package com.huellitas.veterinaria.config;

public enum Acceso {
    ADMIN("Administrador"),
    RECEPCIONISTA("Recepcionista"),
    VETERINARIO("Veterinario");

    private final String nombre;

    Acceso(String nombre) {
        this.nombre = nombre;
    }

    public static Acceso desdeNombre(String nombre) {
        for (Acceso rol : values()) {
            if (rol.nombre.equals(nombre)) {
                return rol;
            }
        }
        return null;
    }

    public boolean puedeGestionarRecepcion() {
        return this == ADMIN || this == RECEPCIONISTA;
    }
}
