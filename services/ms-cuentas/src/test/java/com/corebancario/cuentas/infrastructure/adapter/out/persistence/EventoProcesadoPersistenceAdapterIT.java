package com.corebancario.cuentas.infrastructure.adapter.out.persistence;

import com.corebancario.cuentas.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Slice de persistencia contra Postgres real. */
@DataJpaTest
@Import({TestcontainersConfiguration.class, EventoProcesadoPersistenceAdapter.class})
class EventoProcesadoPersistenceAdapterIT {

    @Autowired
    EventoProcesadoPersistenceAdapter eventosProcesados;

    @Test
    void registrarSiEsNuevo_soloLaPrimeraVez() {
        UUID eventoId = UUID.randomUUID();

        assertThat(eventosProcesados.registrarSiEsNuevo(eventoId)).isTrue();
        assertThat(eventosProcesados.registrarSiEsNuevo(eventoId)).isFalse();
    }
}
