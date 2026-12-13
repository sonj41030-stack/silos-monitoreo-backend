package com.sonj.msauth.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Hibernate 6 crea la columna usuarios.rol como ENUM nativo de MySQL, y
 * ddl-auto=update no la modifica al agregar un valor nuevo al enum (SUPERVISOR).
 * Este paso la convierte a VARCHAR(20) en bases ya existentes. Es idempotente.
 */
@Component
@Order(0)
@RequiredArgsConstructor
public class RolColumnMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RolColumnMigration.class);

    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        try {
            jdbc.execute("ALTER TABLE usuarios MODIFY COLUMN rol VARCHAR(20) NOT NULL");
        } catch (Exception e) {
            log.warn("No se pudo ajustar la columna usuarios.rol a VARCHAR: {}", e.getMessage());
        }
    }
}
