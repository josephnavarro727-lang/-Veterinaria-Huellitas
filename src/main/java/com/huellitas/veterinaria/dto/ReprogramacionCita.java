package com.huellitas.veterinaria.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record ReprogramacionCita(
        @NotNull @Positive Integer idVeterinario,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora,
        @NotNull @Min(1) @Max(1440) Integer duracionMinutos) {
}
