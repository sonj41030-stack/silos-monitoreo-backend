package com.sonj.msauth.dto;

import jakarta.validation.constraints.NotBlank;

public record RestablecerRequest(
        @NotBlank(message = "Por favor ingresa tu correo electrónico.") String email,
        @NotBlank(message = "Ingresa el código de recuperación.") String codigo,
        @NotBlank(message = "Ingresa la nueva contraseña.") String nuevaContrasena
) {
}
