package com.sonj.msmovimientos.controller;

import com.sonj.msmovimientos.dto.MovimientoRequest;
import com.sonj.msmovimientos.dto.MovimientoResponse;
import com.sonj.msmovimientos.service.MovimientoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
@Tag(name = "Movimientos")
@SecurityRequirement(name = "bearerAuth")
public class MovimientoController {

    private final MovimientoService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','OPERADOR')")
    @Operation(summary = "Registra una ENTRADA o SALIDA (administrador u operador)")
    public MovimientoResponse registrar(@Valid @RequestBody MovimientoRequest req, Authentication auth) {
        return service.registrar(req, auth.getName());
    }

    @GetMapping
    @Operation(summary = "Lista movimientos, con filtros opcionales por siloId y tipo (ENTRADA o SALIDA)")
    public List<MovimientoResponse> listar(@RequestParam(required = false) String siloId,
                                           @RequestParam(required = false) String tipo) {
        return service.listar(siloId, tipo);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un movimiento")
    public MovimientoResponse obtener(@PathVariable String id) {
        return service.obtener(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','OPERADOR')")
    @Operation(summary = "Corrige un movimiento (administrador u operador)")
    public MovimientoResponse actualizar(@PathVariable String id, @Valid @RequestBody MovimientoRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Elimina un movimiento (solo administrador)")
    public void eliminar(@PathVariable String id) {
        service.eliminar(id);
    }
}
