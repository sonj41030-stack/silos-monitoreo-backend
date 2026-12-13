package com.sonj.msauth.entity;

/**
 * Roles del sistema.
 * SUPERVISOR es de solo lectura: consulta silos, alertas e historial,
 * pero no registra movimientos ni modifica silos.
 */
public enum RolUsuario {
    OPERADOR,
    ADMINISTRADOR,
    JEFATURA,
    SUPERVISOR
}
