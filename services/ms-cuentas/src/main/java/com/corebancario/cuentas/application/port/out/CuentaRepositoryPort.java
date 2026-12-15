package com.corebancario.cuentas.application.port.out;

import com.corebancario.cuentas.domain.model.Cuenta;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CuentaRepositoryPort {

    /**
     * Inserta una cuenta nueva. Nunca sobrescribe: si ya existe una cuenta con ese número (p. ej. dos aperturas
     * simultáneas), falla por la clave primaria.
     */
    Cuenta crear(Cuenta cuenta);

    /**
     * Guarda los cambios de una cuenta que ya existe.
     */
    Cuenta actualizar(Cuenta cuenta);

    Optional<Cuenta> buscarPorNumeroCuenta(String numeroCuenta);

    Cuenta buscarPorNumeroCuentaParaActualizar(String numeroCuenta);

    boolean existePorNumeroCuenta(String numeroCuenta);

    List<Cuenta> buscarPorClienteId(UUID clienteId);
}
