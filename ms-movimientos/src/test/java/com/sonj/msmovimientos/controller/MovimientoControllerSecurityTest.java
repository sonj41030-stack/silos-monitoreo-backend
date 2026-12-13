package com.sonj.msmovimientos.controller;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de seguridad de punta a punta (filtro JWT + roles) sobre el controlador.
 * Usa el contexto real, por eso necesita MySQL arriba (igual que contextLoads).
 */
@SpringBootTest
@AutoConfigureMockMvc
class MovimientoControllerSecurityTest {

    private static final String BODY = "{\"siloId\":\"s1\",\"tipo\":\"ENTRADA\",\"cantidadKg\":10}";

    @Autowired
    private MockMvc mvc;

    @Value("${app.jwt.secret}")
    private String secreto;

    private String bearer(String rol) {
        Date ahora = new Date();
        String token = Jwts.builder()
                .subject(rol.toLowerCase() + "@silos.com")
                .claim("rol", rol)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + 60_000))
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)))
                .compact();
        return "Bearer " + token;
    }

    @Test
    void sinToken_devuelve401() throws Exception {
        mvc.perform(get("/api/movimientos")).andExpect(status().isUnauthorized());
    }

    @Test
    void jefatura_puedeListar() throws Exception {
        mvc.perform(get("/api/movimientos").header("Authorization", bearer("JEFATURA")))
                .andExpect(status().isOk());
    }

    @Test
    void jefatura_noPuedeRegistrar_devuelve403() throws Exception {
        mvc.perform(post("/api/movimientos")
                        .header("Authorization", bearer("JEFATURA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void operador_noPuedeEliminar_devuelve403() throws Exception {
        mvc.perform(delete("/api/movimientos/no-existe").header("Authorization", bearer("OPERADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void administrador_eliminarInexistente_devuelve404() throws Exception {
        mvc.perform(delete("/api/movimientos/no-existe").header("Authorization", bearer("ADMINISTRADOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void administrador_actualizarInexistente_devuelve404() throws Exception {
        mvc.perform(put("/api/movimientos/no-existe")
                        .header("Authorization", bearer("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void filtroConTipoInvalido_devuelve400() throws Exception {
        mvc.perform(get("/api/movimientos").param("tipo", "OTRO").header("Authorization", bearer("ADMINISTRADOR")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void supervisor_puedeListar() throws Exception {
        mvc.perform(get("/api/movimientos").header("Authorization", bearer("SUPERVISOR")))
                .andExpect(status().isOk());
    }

    @Test
    void supervisor_noPuedeRegistrar_devuelve403() throws Exception {
        mvc.perform(post("/api/movimientos")
                        .header("Authorization", bearer("SUPERVISOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisor_noPuedeEliminar_devuelve403() throws Exception {
        mvc.perform(delete("/api/movimientos/no-existe").header("Authorization", bearer("SUPERVISOR")))
                .andExpect(status().isForbidden());
    }
}
