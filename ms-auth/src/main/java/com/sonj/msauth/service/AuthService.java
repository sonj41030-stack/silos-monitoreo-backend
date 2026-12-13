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
import com.sonj.msauth.entity.Usuario;
import com.sonj.msauth.exception.ApiException;
import com.sonj.msauth.repository.UsuarioRepository;
import com.sonj.msauth.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$");
    private static final int CODIGO_VALIDEZ_MINUTOS = 15;
    private static final String MSG_CODIGO_INVALIDO = "El código de recuperación es inválido o ya expiró. Solicita uno nuevo.";

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final SecureRandom random = new SecureRandom();

    /**
     * Modo academico: no hay servidor de correo, asi que el codigo de recuperacion
     * se devuelve en la respuesta. En produccion debe ir en false y enviarse por correo.
     */
    @Value("${app.recuperacion.exponer-codigo:true}")
    private boolean exponerCodigo = true;

    public LoginResponse registrar(RegisterRequest req) {
        String email = req.email().trim();

        if (!EMAIL.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Por favor ingresa un correo electrónico válido.");
        }
        validarContrasena(req.contrasena());
        int edad = calcularEdad(req.fechaNacimiento());
        if (edad < 18) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Debes ser mayor de 18 años para registrarte (Edad actual: " + edad + " años).");
        }
        if (repo.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Ya existe una cuenta registrada con el correo " + email + ".");
        }

        Usuario usuario = Usuario.builder()
                .id(UUID.randomUUID().toString())
                .nombre(req.nombre().trim())
                .email(email)
                .passwordHash(encoder.encode(req.contrasena()))
                .fechaNacimiento(req.fechaNacimiento())
                .rol(req.rol())
                .build();
        repo.save(usuario);

        return new LoginResponse(true, "Cuenta creada exitosamente.",
                jwtService.generarToken(usuario), usuario.getNombre(), usuario.getRol().name());
    }

    public LoginResponse login(LoginRequest req) {
        String email = req.email().trim();

        if (!EMAIL.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El formato de correo electrónico no es válido.");
        }

        Usuario usuario = repo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "El correo no está registrado en el sistema. Regístrate primero."));

        if (!encoder.matches(req.contrasena(), usuario.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Contraseña incorrecta. Revisa tus datos.");
        }
        if (usuario.getRol() != req.rol()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "El correo registrado pertenece al rol " + usuario.getRol().name()
                            + ", no a " + req.rol().name() + ".");
        }
        if (!usuario.isActivo() || calcularEdad(usuario.getFechaNacimiento()) < 18) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Acceso denegado: El usuario debe estar activo y ser mayor de 18 años.");
        }

        return new LoginResponse(true, "Inicio de sesión exitoso.",
                jwtService.generarToken(usuario), usuario.getNombre(), usuario.getRol().name());
    }

    public UsuarioResponse perfil(String email) {
        return aDto(buscarPorEmail(email));
    }

    // ───────────────────────── Perfil ─────────────────────────

    @Transactional
    public UsuarioResponse actualizarPerfil(String email, ActualizarPerfilRequest req) {
        Usuario usuario = buscarPorEmail(email);

        int edad = calcularEdad(req.fechaNacimiento());
        if (edad < 18) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Debes ser mayor de 18 años (Edad indicada: " + edad + " años).");
        }

        usuario.setNombre(req.nombre().trim());
        usuario.setFechaNacimiento(req.fechaNacimiento());
        repo.save(usuario);
        return aDto(usuario);
    }

    @Transactional
    public MensajeResponse cambiarContrasena(String email, CambiarContrasenaRequest req) {
        Usuario usuario = buscarPorEmail(email);

        if (!encoder.matches(req.contrasenaActual(), usuario.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña actual es incorrecta.");
        }
        validarContrasena(req.nuevaContrasena());
        if (req.nuevaContrasena().equals(req.contrasenaActual())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La nueva contraseña debe ser distinta a la actual.");
        }

        usuario.setPasswordHash(encoder.encode(req.nuevaContrasena()));
        repo.save(usuario);
        return new MensajeResponse(true, "Contraseña actualizada correctamente.");
    }

    // ───────────────────── Recuperar contraseña ─────────────────────

    /**
     * Genera un codigo numerico de 6 digitos valido por 15 minutos. Responde igual exista
     * o no el correo, para no revelar que cuentas estan registradas.
     */
    @Transactional
    public RecuperarResponse solicitarRecuperacion(RecuperarRequest req) {
        String email = req.email().trim();
        if (!EMAIL.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Por favor ingresa un correo electrónico válido.");
        }

        String mensaje = "Si el correo está registrado, se generó un código de recuperación válido por "
                + CODIGO_VALIDEZ_MINUTOS + " minutos.";

        Optional<Usuario> encontrado = repo.findByEmailIgnoreCase(email);
        if (encontrado.isEmpty() || !encontrado.get().isActivo()) {
            return new RecuperarResponse(true, mensaje, null);
        }

        Usuario usuario = encontrado.get();
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        usuario.setResetCodigoHash(encoder.encode(codigo));
        usuario.setResetCodigoExpira(LocalDateTime.now().plusMinutes(CODIGO_VALIDEZ_MINUTOS));
        repo.save(usuario);

        return new RecuperarResponse(true, mensaje, exponerCodigo ? codigo : null);
    }

    @Transactional
    public MensajeResponse restablecerContrasena(RestablecerRequest req) {
        validarContrasena(req.nuevaContrasena());

        Usuario usuario = repo.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, MSG_CODIGO_INVALIDO));

        boolean vigente = usuario.getResetCodigoHash() != null
                && usuario.getResetCodigoExpira() != null
                && !usuario.getResetCodigoExpira().isBefore(LocalDateTime.now());
        if (!vigente || !encoder.matches(req.codigo().trim(), usuario.getResetCodigoHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, MSG_CODIGO_INVALIDO);
        }

        usuario.setPasswordHash(encoder.encode(req.nuevaContrasena()));
        usuario.setResetCodigoHash(null);
        usuario.setResetCodigoExpira(null);
        repo.save(usuario);
        return new MensajeResponse(true, "Contraseña restablecida. Ya puedes iniciar sesión.");
    }

    // ───────────────────────── Helpers ─────────────────────────

    private Usuario buscarPorEmail(String email) {
        return repo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));
    }

    private UsuarioResponse aDto(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getFechaNacimiento(), u.getRol().name());
    }

    private void validarContrasena(String contrasena) {
        if (contrasena.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña debe tener al menos 6 caracteres.");
        }
    }

    private int calcularEdad(LocalDate fechaNacimiento) {
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }
}
