package com.corebancario.clientes.infrastructure.adapter.out.persistence;

import com.corebancario.clientes.domain.model.EstadoCliente;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cliente")
@PrimaryKeyJoinColumn(name = "identificacion")
@Getter
@Setter
@NoArgsConstructor
class ClienteEntity extends PersonaEntity {

    /** Identificador público del cliente, generado por el negocio. */
    @Column(nullable = false, unique = true)
    private UUID clienteId;

    /** Hash de la contraseña. */
    @Column(nullable = false, length = 100)
    private String contrasena;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCliente estado;

    private Instant eliminadoEn;
}
