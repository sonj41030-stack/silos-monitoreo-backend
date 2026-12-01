package com.sonj.mssilos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record SiloRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        String nombre,

        @NotBlank(message = "El producto es obligatorio.")
        String producto,

        @NotNull(message = "La capacidad es obligatoria.")
        @Positive(message = "La capacidad debe ser mayor a 0.")
        Double capacidadTn,

        @NotNull(message = "Las toneladas actuales son obligatorias.")
        @PositiveOrZero(message = "Las toneladas actuales no pueden ser negativas.")
        Double toneladasActuales,

        @NotBlank(message = "La granja es obligatoria.")
        String granjaId
) {
}
