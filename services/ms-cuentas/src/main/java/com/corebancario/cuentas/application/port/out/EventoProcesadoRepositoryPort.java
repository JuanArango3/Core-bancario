package com.corebancario.cuentas.application.port.out;

import java.util.UUID;

/**
 * Registro de los eventos ya procesados, para descartar los que llegan repetidos (entrega al menos una vez).
 */
public interface EventoProcesadoRepositoryPort {

    /**
     * Marca el evento como procesado dentro de la transacción en curso.
     *
     * @return {@code true} si es la primera vez que se ve; {@code false} si ya se había procesado y hay que ignorarlo
     */
    boolean registrarSiEsNuevo(UUID eventoId);
}
