package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.exception.CuentaNoEncontradaException;
import com.corebancario.cuentas.domain.model.Cuenta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class CuentaPersistenceAdapter implements CuentaRepositoryPort {

    private final CuentaJpaRepository repository;

    @Override
    public Cuenta crear(Cuenta cuenta) {
        // Entidad nueva (@Version nula): Spring Data hace persist, nunca merge. Si el número de cuenta ya existe,
        // falla por la clave primaria en lugar de sobrescribir la cuenta existente.
        CuentaEntity creada = repository.saveAndFlush(CuentaPersistenceMapper.toEntity(cuenta, new CuentaEntity()));
        return CuentaPersistenceMapper.toDomain(creada);
    }

    @Override
    public Cuenta actualizar(Cuenta cuenta) {
        // Se actualiza la entidad gestionada: conserva su @Version (bloqueo optimista)
        CuentaEntity entity = repository.findById(cuenta.getNumeroCuenta())
                .orElseThrow(() -> new CuentaNoEncontradaException(cuenta.getNumeroCuenta()));
        CuentaEntity actualizada = repository.save(CuentaPersistenceMapper.toEntity(cuenta, entity));
        return CuentaPersistenceMapper.toDomain(actualizada);
    }

    @Override
    public Optional<Cuenta> buscarPorNumeroCuenta(String numeroCuenta) {
        return repository.findById(numeroCuenta).map(CuentaPersistenceMapper::toDomain);
    }

    /**
     * Busca una cuenta para actualizarla. Bloquea la fila en la base de datos (pessimistic write) para evitar
     * que otra transacción la modifique mientras se procesa el movimiento. Debe llamarse dentro de una transacción.
     */
    @Override
    public Cuenta buscarPorNumeroCuentaParaActualizar(String numeroCuenta) {
        CuentaEntity entity = repository.buscarParaActualizar(numeroCuenta)
                .orElseThrow(() -> new CuentaNoEncontradaException(numeroCuenta));
        return CuentaPersistenceMapper.toDomain(entity);
    }

    @Override
    public boolean existePorNumeroCuenta(String numeroCuenta) {
        return repository.existsById(numeroCuenta);
    }

    @Override
    public List<Cuenta> buscarPorClienteId(UUID clienteId) {
        return repository.findByClienteId(clienteId).stream()
                .map(CuentaPersistenceMapper::toDomain)
                .toList();
    }
}
