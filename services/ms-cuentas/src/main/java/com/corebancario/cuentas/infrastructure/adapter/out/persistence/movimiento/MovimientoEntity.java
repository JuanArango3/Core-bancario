package com.corebancario.cuentas.infrastructure.adapter.out.persistence.movimiento;

import com.corebancario.cuentas.infrastructure.adapter.out.persistence.cuenta.CuentaEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movimiento")
@Getter
@Setter
@NoArgsConstructor
public class MovimientoEntity {
    @Id
    private UUID id;

    @Column(name = "numero_cuenta", nullable = false)
    private String numeroCuenta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "numero_cuenta", referencedColumnName = "numero_cuenta", insertable = false, updatable = false)
    private CuentaEntity cuenta;

    @Column(nullable = false)
    private Instant fecha;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoInicial;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldoDisponible;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal movimiento;
}
