package com.sonj.msmovimientos.service;

import com.sonj.msmovimientos.dto.MovimientoRequest;
import com.sonj.msmovimientos.dto.MovimientoResponse;
import com.sonj.msmovimientos.entity.Movimiento;
import com.sonj.msmovimientos.entity.TipoMovimiento;
import com.sonj.msmovimientos.exception.ApiException;
import com.sonj.msmovimientos.repository.MovimientoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceCrudTest {

    @Mock
    private MovimientoRepository repository;

    @InjectMocks
    private MovimientoService service;

    private Movimiento movimiento(String id, String siloId, TipoMovimiento tipo) {
        return Movimiento.builder().id(id).siloId(siloId).tipo(tipo)
                .cantidadKg(new BigDecimal("500.00")).fechaHora(LocalDateTime.now())
                .usuarioEmail("operador@silos.com").build();
    }

    @Test
    void listar_conTipo_filtraPorTipo() {
        when(repository.findByTipoOrderByFechaHoraDesc(TipoMovimiento.ENTRADA))
                .thenReturn(List.of(movimiento("1", "silo-1", TipoMovimiento.ENTRADA)));

        List<MovimientoResponse> lista = service.listar(null, "entrada");

        assertEquals(1, lista.size());
        assertEquals(TipoMovimiento.ENTRADA, lista.get(0).tipo());
    }

    @Test
    void listar_conSiloYTipo_combinaAmbosFiltros() {
        when(repository.findBySiloIdAndTipoOrderByFechaHoraDesc("silo-1", TipoMovimiento.SALIDA))
                .thenReturn(List.of(movimiento("2", "silo-1", TipoMovimiento.SALIDA)));

        assertEquals(1, service.listar(" silo-1 ", "SALIDA").size());
    }

    @Test
    void listar_tipoVacio_ignoraElFiltro() {
        when(repository.findAllByOrderByFechaHoraDesc())
                .thenReturn(List.of(movimiento("1", "silo-1", TipoMovimiento.ENTRADA)));

        assertEquals(1, service.listar(null, "  ").size());
    }

    @Test
    void listar_tipoInvalido_lanza400() {
        ApiException ex = assertThrows(ApiException.class, () -> service.listar(null, "OTRO"));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void actualizar_existente_cambiaCamposYConservaUsuario() {
        Movimiento original = movimiento("1", "silo-1", TipoMovimiento.ENTRADA);
        when(repository.findById("1")).thenReturn(Optional.of(original));
        when(repository.save(any(Movimiento.class))).thenAnswer(i -> i.getArgument(0));

        MovimientoResponse r = service.actualizar("1",
                new MovimientoRequest(" silo-2 ", TipoMovimiento.SALIDA, new BigDecimal("80.00"), "  corregido "));

        assertEquals("silo-2", r.siloId());
        assertEquals(TipoMovimiento.SALIDA, r.tipo());
        assertEquals(new BigDecimal("80.00"), r.cantidadKg());
        assertEquals("corregido", r.observacion());
        assertEquals("operador@silos.com", r.usuarioEmail());
    }

    @Test
    void actualizar_inexistente_lanza404() {
        when(repository.findById("x")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.actualizar("x",
                new MovimientoRequest("silo-1", TipoMovimiento.ENTRADA, BigDecimal.TEN, null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        verify(repository, never()).save(any(Movimiento.class));
    }

    @Test
    void eliminar_existente_borraElMovimiento() {
        Movimiento m = movimiento("1", "silo-1", TipoMovimiento.ENTRADA);
        when(repository.findById("1")).thenReturn(Optional.of(m));

        service.eliminar("1");

        verify(repository).delete(m);
    }

    @Test
    void eliminar_inexistente_lanza404() {
        when(repository.findById("x")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> service.eliminar("x"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        verify(repository, never()).delete(any(Movimiento.class));
    }
}
