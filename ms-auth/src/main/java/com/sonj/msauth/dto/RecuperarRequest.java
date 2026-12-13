package com.sonj.msauth.dto;

import jakarta.validation.constraints.NotBlank;

public record RecuperarRequest(
        @NotBlank(message = "Por favor ingresa tu correo electrónico.") String email
) {
}
