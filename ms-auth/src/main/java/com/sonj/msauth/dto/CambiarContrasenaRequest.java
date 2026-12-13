package com.sonj.msauth.dto;

import jakarta.validation.constraints.NotBlank;

public record CambiarContrasenaRequest(
        @NotBlank(message = "Ingresa tu contraseña actual.") String contrasenaActual,
        @NotBlank(message = "Ingresa la nueva contraseña.") String nuevaContrasena
) {
}
