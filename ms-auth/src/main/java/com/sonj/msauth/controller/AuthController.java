package com.sonj.msauth.controller;

import com.sonj.msauth.dto.ActualizarPerfilRequest;
import com.sonj.msauth.dto.CambiarContrasenaRequest;
import com.sonj.msauth.dto.LoginRequest;
import com.sonj.msauth.dto.LoginResponse;
import com.sonj.msauth.dto.MensajeResponse;
import com.sonj.msauth.dto.RecuperarRequest;
import com.sonj.msauth.dto.RecuperarResponse;
import com.sonj.msauth.dto.RegisterRequest;
import com.sonj.msauth.dto.RestablecerRequest;
import com.sonj.msauth.dto.UsuarioResponse;
import com.sonj.msauth.service.AuthService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponse me(Authentication authentication) {
        return authService.perfil(authentication.getName());
    }

    @PutMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponse actualizarPerfil(@Valid @RequestBody ActualizarPerfilRequest request,
                                            Authentication authentication) {
        return authService.actualizarPerfil(authentication.getName(), request);
    }

    @PutMapping("/me/contrasena")
    @SecurityRequirement(name = "bearerAuth")
    public MensajeResponse cambiarContrasena(@Valid @RequestBody CambiarContrasenaRequest request,
                                             Authentication authentication) {
        return authService.cambiarContrasena(authentication.getName(), request);
    }

    @PostMapping("/recuperar")
    public RecuperarResponse recuperar(@Valid @RequestBody RecuperarRequest request) {
        return authService.solicitarRecuperacion(request);
    }

    @PostMapping("/restablecer")
    public MensajeResponse restablecer(@Valid @RequestBody RestablecerRequest request) {
        return authService.restablecerContrasena(request);
    }
}
