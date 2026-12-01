package com.sonj.mssilos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AjusteSiloRequest(
        @NotBlank(message = "El tipo es obligatorio (ENTRADA o SALIDA).")
        String tipo,

        @NotNull(message = "La cantidad en kg es obligatoria.")
        @Positive(message = "La cantidad debe ser mayor a 0.")
        Double cantidadKg
) {
}
