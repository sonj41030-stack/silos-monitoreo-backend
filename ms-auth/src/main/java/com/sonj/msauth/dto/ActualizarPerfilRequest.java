package com.sonj.msauth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ActualizarPerfilRequest(
        @NotBlank(message = "Por favor ingresa tu nombre completo.")
        @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres.") String nombre,
        @NotNull(message = "La fecha de nacimiento es obligatoria (formato yyyy-MM-dd).") LocalDate fechaNacimiento
) {
}
