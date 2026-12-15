package com.corebancario.cuentas.domain.model;

import com.corebancario.cuentas.domain.exception.ReglaNegocioException;
import com.corebancario.cuentas.domain.exception.SaldoNoDisponibleException;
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

    public Cuenta aplicarMovimiento(BigDecimal monto) {
        if (estado != EstadoCuenta.ACTIVA) {
            throw new ReglaNegocioException("No se puede aplicar un movimiento a una cuenta que no está activa");
        }

        // El monto lleva signo: positivo es un depósito, negativo un retiro
        monto = validarDecimales(monto, "monto del movimiento");
        if (monto.signum() == 0) {
            throw new ReglaNegocioException("El monto del movimiento no puede ser cero");
        }

        BigDecimal nuevoSaldo = saldo.add(monto);
        if (nuevoSaldo.signum() < 0) {
            throw new SaldoNoDisponibleException();
        }
        return new Cuenta(numeroCuenta, tipo, saldoInicial, nuevoSaldo, estado, clienteId);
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
        BigDecimal saldo = validarDecimales(saldoInicial, "saldo inicial");
        if (saldo.signum() < 0) {
            throw new ReglaNegocioException("El saldo inicial no puede ser negativo");
        }
        return new Cuenta(numeroCuenta.trim(), tipo, saldo, saldo,
                EstadoCuenta.ACTIVA, clienteId);
    }

    public static Cuenta reconstruir(String numeroCuenta, TipoCuenta tipo, BigDecimal saldo, BigDecimal saldoInicial, EstadoCuenta estado,
                                     UUID clienteId) {
        return new Cuenta(numeroCuenta, tipo, saldoInicial, saldo, estado, clienteId);
    }

    /**
     * Valida que el monto exista y no tenga más de {@link #DECIMALES} decimales, y lo normaliza a esa escala.
     * No valida el signo: cada operación decide qué signos admite.
     */
    private static BigDecimal validarDecimales(BigDecimal monto, String nombreCampo) {
        if (monto == null) {
            throw new ReglaNegocioException("El " + nombreCampo + " es obligatorio");
        }
        if (monto.stripTrailingZeros().scale() > DECIMALES) {
            throw new ReglaNegocioException("El " + nombreCampo + " admite como máximo " + DECIMALES + " decimales");
        }
        return monto.setScale(DECIMALES, RoundingMode.UNNECESSARY);
    }
}
