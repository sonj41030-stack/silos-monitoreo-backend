package com.sonj.msauth.service;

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
import com.sonj.msauth.entity.RolUsuario;
import com.sonj.msauth.entity.Usuario;
import com.sonj.msauth.exception.ApiException;
import com.sonj.msauth.repository.UsuarioRepository;
import com.sonj.msauth.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository repo;
    @Mock
    private PasswordEncoder encoder;
    @Mock
    private JwtService jwtService;
    @InjectMocks
    private AuthService service;

    private RegisterRequest registro(String email, String clave, LocalDate nacimiento) {
        return new RegisterRequest("Juan Pérez", email, clave, nacimiento, RolUsuario.OPERADOR);
    }

    private Usuario usuario() {
        return Usuario.builder()
                .id("1")
                .nombre("Carlos Operador")
                .email("operador@silos.com")
                .passwordHash("HASH")
                .fechaNacimiento(LocalDate.of(1990, 1, 1))
                .rol(RolUsuario.OPERADOR)
                .build();
    }

    @Test
    void registrarUsuarioValidoDevuelveToken() {
        when(repo.existsByEmailIgnoreCase("juan@silos.com")).thenReturn(false);
        when(encoder.encode("secreto1")).thenReturn("HASH");
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("TOKEN");

        LoginResponse r = service.registrar(registro("juan@silos.com", "secreto1", LocalDate.of(1995, 5, 5)));

        assertTrue(r.exito());
        assertEquals("TOKEN", r.token());
        assertEquals("OPERADOR", r.rol());
        verify(repo).save(any(Usuario.class));
    }

    @Test
    void registrarConEmailInvalidoLanza400() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.registrar(registro("correo-malo", "secreto1", LocalDate.of(1995, 5, 5))));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(repo, never()).save(any());
    }

    @Test
    void registrarConClaveCortaLanza400() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.registrar(registro("juan@silos.com", "123", LocalDate.of(1995, 5, 5))));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void registrarMenorDeEdadLanza400() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.registrar(registro("juan@silos.com", "secreto1", LocalDate.now().minusYears(15))));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertTrue(ex.getMessage().contains("mayor de 18"));
    }

    @Test
    void registrarEmailDuplicadoLanza409() {
        when(repo.existsByEmailIgnoreCase("juan@silos.com")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.registrar(registro("juan@silos.com", "secreto1", LocalDate.of(1995, 5, 5))));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void loginCorrectoDevuelveToken() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches("operador123", "HASH")).thenReturn(true);
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("TOKEN");

        LoginResponse r = service.login(new LoginRequest("operador@silos.com", "operador123", RolUsuario.OPERADOR));

        assertTrue(r.exito());
        assertEquals("TOKEN", r.token());
        assertEquals("Carlos Operador", r.usuarioNombre());
    }

    @Test
    void loginConUsuarioInexistenteLanza401() {
        when(repo.findByEmailIgnoreCase("nadie@silos.com")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("nadie@silos.com", "x", RolUsuario.OPERADOR)));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void loginConClaveIncorrectaLanza401() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches("mala", "HASH")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("operador@silos.com", "mala", RolUsuario.OPERADOR)));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        verify(jwtService, never()).generarToken(any());
    }

    @Test
    void loginConRolDistintoLanza401() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches("operador123", "HASH")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.login(new LoginRequest("operador@silos.com", "operador123", RolUsuario.ADMINISTRADOR)));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
        assertTrue(ex.getMessage().contains("OPERADOR"));
    }

    // ───────────── Rol SUPERVISOR ─────────────

    @Test
    void registrarSupervisorDevuelveRolSupervisor() {
        when(repo.existsByEmailIgnoreCase("sofia@silos.com")).thenReturn(false);
        when(encoder.encode("secreto1")).thenReturn("HASH");
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("TOKEN");

        LoginResponse r = service.registrar(new RegisterRequest(
                "Sofía Supervisora", "sofia@silos.com", "secreto1", LocalDate.of(1992, 3, 3), RolUsuario.SUPERVISOR));

        assertEquals("SUPERVISOR", r.rol());
    }

    // ───────────── Editar perfil ─────────────

    @Test
    void actualizarPerfilCambiaNombreYFecha() {
        Usuario u = usuario();
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(u));

        UsuarioResponse r = service.actualizarPerfil("operador@silos.com",
                new ActualizarPerfilRequest("  Carlos Nuevo  ", LocalDate.of(1991, 2, 2)));

        assertEquals("Carlos Nuevo", r.nombre());
        assertEquals(LocalDate.of(1991, 2, 2), r.fechaNacimiento());
        assertEquals("Carlos Nuevo", u.getNombre());
        verify(repo).save(u);
    }

    @Test
    void actualizarPerfilMenorDeEdadLanza400() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));

        ApiException ex = assertThrows(ApiException.class, () -> service.actualizarPerfil("operador@silos.com",
                new ActualizarPerfilRequest("Carlos", LocalDate.now().minusYears(10))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(repo, never()).save(any());
    }

    @Test
    void actualizarPerfilUsuarioInexistenteLanza404() {
        when(repo.findByEmailIgnoreCase("nadie@silos.com")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.actualizarPerfil("nadie@silos.com",
                new ActualizarPerfilRequest("Nadie", LocalDate.of(1990, 1, 1))));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    // ───────────── Cambiar contraseña ─────────────

    @Test
    void cambiarContrasenaCorrectaGuardaNuevoHash() {
        Usuario u = usuario();
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(u));
        when(encoder.matches("operador123", "HASH")).thenReturn(true);
        when(encoder.encode("nueva1234")).thenReturn("NUEVOHASH");

        MensajeResponse r = service.cambiarContrasena("operador@silos.com",
                new CambiarContrasenaRequest("operador123", "nueva1234"));

        assertTrue(r.exito());
        assertEquals("NUEVOHASH", u.getPasswordHash());
        verify(repo).save(u);
    }

    @Test
    void cambiarContrasenaConActualIncorrectaLanza400() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches("mala", "HASH")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarContrasena("operador@silos.com",
                new CambiarContrasenaRequest("mala", "nueva1234")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(repo, never()).save(any());
    }

    @Test
    void cambiarContrasenaNuevaCortaLanza400() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches("operador123", "HASH")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarContrasena("operador@silos.com",
                new CambiarContrasenaRequest("operador123", "123")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertTrue(ex.getMessage().contains("6 caracteres"));
    }

    @Test
    void cambiarContrasenaIgualALaActualLanza400() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.matches("misma123", "HASH")).thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> service.cambiarContrasena("operador@silos.com",
                new CambiarContrasenaRequest("misma123", "misma123")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertTrue(ex.getMessage().contains("distinta"));
    }

    // ───────────── Recuperar contraseña ─────────────

    @Test
    void solicitarRecuperacionConCorreoRegistradoGeneraCodigoDeSeisDigitos() {
        ReflectionTestUtils.setField(service, "exponerCodigo", true);
        Usuario u = usuario();
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(u));
        when(encoder.encode(anyString())).thenReturn("HASHCODIGO");

        RecuperarResponse r = service.solicitarRecuperacion(new RecuperarRequest("operador@silos.com"));

        assertTrue(r.exito());
        assertNotNull(r.codigo());
        assertTrue(r.codigo().matches("\\d{6}"));
        assertEquals("HASHCODIGO", u.getResetCodigoHash());
        assertTrue(u.getResetCodigoExpira().isAfter(LocalDateTime.now()));
        verify(repo).save(u);
    }

    @Test
    void solicitarRecuperacionSinExponerCodigoNoLoDevuelve() {
        ReflectionTestUtils.setField(service, "exponerCodigo", false);
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));
        when(encoder.encode(anyString())).thenReturn("HASHCODIGO");

        RecuperarResponse r = service.solicitarRecuperacion(new RecuperarRequest("operador@silos.com"));

        assertTrue(r.exito());
        assertNull(r.codigo());
    }

    @Test
    void solicitarRecuperacionConCorreoDesconocidoRespondeIgualSinGuardarNada() {
        when(repo.findByEmailIgnoreCase("nadie@silos.com")).thenReturn(Optional.empty());

        RecuperarResponse r = service.solicitarRecuperacion(new RecuperarRequest("nadie@silos.com"));

        assertTrue(r.exito());
        assertNull(r.codigo());
        verify(repo, never()).save(any());
    }

    @Test
    void solicitarRecuperacionConCorreoInvalidoLanza400() {
        ApiException ex = assertThrows(ApiException.class,
                () -> service.solicitarRecuperacion(new RecuperarRequest("correo-malo")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    private Usuario usuarioConCodigo(LocalDateTime expira) {
        Usuario u = usuario();
        u.setResetCodigoHash("HASHCODIGO");
        u.setResetCodigoExpira(expira);
        return u;
    }

    @Test
    void restablecerConCodigoVigenteCambiaLaClaveYBorraElCodigo() {
        Usuario u = usuarioConCodigo(LocalDateTime.now().plusMinutes(5));
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(u));
        when(encoder.matches("123456", "HASHCODIGO")).thenReturn(true);
        when(encoder.encode("nueva1234")).thenReturn("NUEVOHASH");

        MensajeResponse r = service.restablecerContrasena(
                new RestablecerRequest("operador@silos.com", "123456", "nueva1234"));

        assertTrue(r.exito());
        assertEquals("NUEVOHASH", u.getPasswordHash());
        assertNull(u.getResetCodigoHash());
        assertNull(u.getResetCodigoExpira());
        verify(repo).save(u);
    }

    @Test
    void restablecerConCodigoExpiradoLanza400() {
        Usuario u = usuarioConCodigo(LocalDateTime.now().minusMinutes(1));
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(u));

        ApiException ex = assertThrows(ApiException.class, () -> service.restablecerContrasena(
                new RestablecerRequest("operador@silos.com", "123456", "nueva1234")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(repo, never()).save(any());
    }

    @Test
    void restablecerConCodigoIncorrectoLanza400() {
        Usuario u = usuarioConCodigo(LocalDateTime.now().plusMinutes(5));
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(u));
        when(encoder.matches("000000", "HASHCODIGO")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> service.restablecerContrasena(
                new RestablecerRequest("operador@silos.com", "000000", "nueva1234")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("HASH", u.getPasswordHash());
    }

    @Test
    void restablecerSinSolicitudPreviaLanza400() {
        when(repo.findByEmailIgnoreCase("operador@silos.com")).thenReturn(Optional.of(usuario()));

        ApiException ex = assertThrows(ApiException.class, () -> service.restablecerContrasena(
                new RestablecerRequest("operador@silos.com", "123456", "nueva1234")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void restablecerConClaveNuevaCortaLanza400() {
        ApiException ex = assertThrows(ApiException.class, () -> service.restablecerContrasena(
                new RestablecerRequest("operador@silos.com", "123456", "123")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verify(repo, never()).save(any());
    }
}
