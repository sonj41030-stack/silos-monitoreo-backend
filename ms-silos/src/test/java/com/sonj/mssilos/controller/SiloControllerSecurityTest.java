package com.sonj.mssilos.controller;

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
 * Prueba de seguridad y validacion de punta a punta (filtro JWT, roles y @Valid).
 * Usa el contexto real, por eso necesita MySQL arriba (igual que contextLoads).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SiloControllerSecurityTest {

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
        mvc.perform(get("/api/silos")).andExpect(status().isUnauthorized());
    }

    @Test
    void jefatura_puedeListarGranjas() throws Exception {
        mvc.perform(get("/api/granjas").header("Authorization", bearer("JEFATURA")))
                .andExpect(status().isOk());
    }

    @Test
    void operador_noPuedeEliminarSilo_devuelve403() throws Exception {
        mvc.perform(delete("/api/silos/no-existe").header("Authorization", bearer("OPERADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void jefatura_noPuedeAjustarSilo_devuelve403() throws Exception {
        mvc.perform(post("/api/silos/no-existe/movimientos")
                        .header("Authorization", bearer("JEFATURA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"cantidadKg\":10}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void administrador_crearSiloVacio_devuelve400PorValidacion() throws Exception {
        mvc.perform(post("/api/silos")
                        .header("Authorization", bearer("ADMINISTRADOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void administrador_siloInexistente_devuelve404() throws Exception {
        mvc.perform(get("/api/silos/no-existe").header("Authorization", bearer("ADMINISTRADOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void filtroConEstadoInvalido_devuelve400() throws Exception {
        mvc.perform(get("/api/silos").param("estado", "OTRO").header("Authorization", bearer("ADMINISTRADOR")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void supervisor_puedeListarGranjas() throws Exception {
        mvc.perform(get("/api/granjas").header("Authorization", bearer("SUPERVISOR")))
                .andExpect(status().isOk());
    }

    @Test
    void supervisor_noPuedeEliminarSilo_devuelve403() throws Exception {
        mvc.perform(delete("/api/silos/no-existe").header("Authorization", bearer("SUPERVISOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void supervisor_noPuedeAjustarSilo_devuelve403() throws Exception {
        mvc.perform(post("/api/silos/no-existe/movimientos")
                        .header("Authorization", bearer("SUPERVISOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"ENTRADA\",\"cantidadKg\":10}"))
                .andExpect(status().isForbidden());
    }
}
