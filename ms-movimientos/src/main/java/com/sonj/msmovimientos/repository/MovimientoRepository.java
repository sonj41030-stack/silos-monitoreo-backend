package com.sonj.msmovimientos.repository;

import com.sonj.msmovimientos.entity.Movimiento;
import com.sonj.msmovimientos.entity.TipoMovimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, String> {

    List<Movimiento> findBySiloIdOrderByFechaHoraDesc(String siloId);

    List<Movimiento> findAllByOrderByFechaHoraDesc();

    List<Movimiento> findByTipoOrderByFechaHoraDesc(TipoMovimiento tipo);

    List<Movimiento> findBySiloIdAndTipoOrderByFechaHoraDesc(String siloId, TipoMovimiento tipo);
}
