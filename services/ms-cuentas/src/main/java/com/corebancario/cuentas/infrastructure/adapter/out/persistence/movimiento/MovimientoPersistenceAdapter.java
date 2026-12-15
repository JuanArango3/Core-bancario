package com.corebancario.cuentas.infrastructure.adapter.out.persistence.movimiento;

import com.corebancario.cuentas.application.port.out.MovimientoRepositoryPort;
import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import com.corebancario.cuentas.domain.model.Movimiento;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class MovimientoPersistenceAdapter implements MovimientoRepositoryPort {

    private final MovimientoJpaRepository repository;

    @Override
    public Movimiento guardar(Movimiento movimiento) {
        if (repository.existsById(movimiento.getId())) {
            // No se pueden editar movimientos
            throw new ReglaNegocioException("El movimiento con ID " + movimiento.getId() + " ya existe");
        }
        MovimientoEntity guardada = repository.save(MovimientoPersistenceMapper.toEntity(movimiento));
        return MovimientoPersistenceMapper.toDomain(guardada);
    }

    @Override
    public Optional<Movimiento> consultarUltimoMovimientoPorId(UUID movimientoId) {
        return repository.findById(movimientoId).map(MovimientoPersistenceMapper::toDomain);
    }
}
