package com.sonj.msauth.dto;

/**
 * Respuesta de la solicitud de recuperacion. El campo codigo solo viene informado
 * cuando app.recuperacion.exponer-codigo=true (modo academico, sin envio de correo).
 */
public record RecuperarResponse(
        boolean exito,
        String mensaje,
        String codigo
) {
}
