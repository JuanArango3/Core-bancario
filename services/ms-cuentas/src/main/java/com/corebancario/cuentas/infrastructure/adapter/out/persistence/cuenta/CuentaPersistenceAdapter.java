package com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta;

import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.domain.model.Cuenta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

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
                .orElseThrow(() -> new IllegalStateException("No existe la cuenta " + cuenta.getNumeroCuenta()));
        CuentaEntity actualizada = repository.save(CuentaPersistenceMapper.toEntity(cuenta, entity));
        return CuentaPersistenceMapper.toDomain(actualizada);
    }

    @Override
    public Optional<Cuenta> buscarPorNumeroCuenta(String numeroCuenta) {
        return repository.findById(numeroCuenta).map(CuentaPersistenceMapper::toDomain);
    }

    @Override
    public boolean existePorNumeroCuenta(String numeroCuenta) {
        return repository.existsById(numeroCuenta);
    }
}
