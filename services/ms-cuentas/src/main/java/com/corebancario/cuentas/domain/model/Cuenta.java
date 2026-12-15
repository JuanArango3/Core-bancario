package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

/**
 * Cuenta bancaria. Solo se instancia mediante {@link #abrir} (cuenta nueva, aplica las reglas de negocio)
 * o {@link #reconstruir} (cuenta ya existente, ej. leída de la base de datos).
 * <p>
 * El número de cuenta es su identificador: lo asigna el negocio y no cambia.
 * {@code clienteId} referencia a un cliente de ms-clientes.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Cuenta {

    public static final int DECIMALES = 2;

    private final String numeroCuenta;
    private final TipoCuenta tipo;
    private final BigDecimal saldoInicial;
    private final BigDecimal saldo;
    private final EstadoCuenta estado;
    private final UUID clienteId;

    public Cuenta cambiarEstado(EstadoCuenta nuevoEstado) {
        if (estado == nuevoEstado) {
            return this;
        }

        if (estado == EstadoCuenta.CONGELADA) {
            throw new ReglaNegocioException("No se puede cambiar el estado de una cuenta congelada");
        }

        return new Cuenta(numeroCuenta, tipo, saldoInicial, saldo, nuevoEstado, clienteId);
    }

    public static Cuenta abrir(String numeroCuenta, TipoCuenta tipo, BigDecimal saldoInicial, UUID clienteId) {
        if (numeroCuenta == null || numeroCuenta.isBlank()) {
            throw new ReglaNegocioException("El número de cuenta es obligatorio");
        }
        if (tipo == null) {
            throw new ReglaNegocioException("El tipo de cuenta es obligatorio");
        }
        if (clienteId == null) {
            throw new ReglaNegocioException("La cuenta debe pertenecer a un cliente");
        }
        BigDecimal saldo = validarSaldoInicial(saldoInicial);
        return new Cuenta(numeroCuenta.trim(), tipo, saldo, saldo,
                EstadoCuenta.ACTIVA, clienteId);
    }

    public static Cuenta reconstruir(String numeroCuenta, TipoCuenta tipo, BigDecimal saldo, BigDecimal saldoInicial, EstadoCuenta estado,
                                     UUID clienteId) {
        return new Cuenta(numeroCuenta, tipo, saldoInicial, saldo, estado, clienteId);
    }

    private static BigDecimal validarSaldoInicial(BigDecimal saldoInicial) {
        if (saldoInicial == null || saldoInicial.signum() < 0) {
            throw new ReglaNegocioException("El saldo inicial no puede ser negativo");
        }
        if (saldoInicial.stripTrailingZeros().scale() > DECIMALES) {
            throw new ReglaNegocioException("El saldo admite como máximo " + DECIMALES + " decimales");
        }
        return saldoInicial.setScale(DECIMALES, RoundingMode.UNNECESSARY);
    }
}
