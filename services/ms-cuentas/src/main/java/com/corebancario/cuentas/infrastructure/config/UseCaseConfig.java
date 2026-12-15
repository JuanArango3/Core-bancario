package com.corebancario.cuentas.infrastructure.config;

import com.corebancario.cuentas.application.port.out.*;
import com.corebancario.cuentas.application.service.CuentaService;
import com.corebancario.cuentas.application.service.MovimientoService;
import com.corebancario.cuentas.application.service.ReplicaClienteService;
import com.corebancario.cuentas.application.service.ReporteService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
class UseCaseConfig {

    /** Reloj en la zona horaria del negocio, para no depender de la zona del servidor o del contenedor. */
    @Bean
    Clock reloj(@Value("${corebancario.zona-horaria}") ZoneId zonaHoraria) {
        return Clock.system(zonaHoraria);
    }

    @Bean
    CuentaService cuentaService(CuentaRepositoryPort cuentaRepositoryPort, ConsultaClientesPort consultaClientesPort) {
        return new CuentaService(cuentaRepositoryPort, consultaClientesPort);
    }

    @Bean
    ReplicaClienteService replicaClienteService(ClienteReferenciaRepositoryPort clienteReferenciaRepositoryPort,
                                                EventoProcesadoRepositoryPort eventoProcesadoRepositoryPort) {
        return new ReplicaClienteService(clienteReferenciaRepositoryPort, eventoProcesadoRepositoryPort);
    }

    @Bean
    MovimientoService movimientoService(CuentaRepositoryPort cuentaRepositoryPort, MovimientoRepositoryPort movimientoRepositoryPort, Clock clock) {
        return new MovimientoService(cuentaRepositoryPort, movimientoRepositoryPort, clock);
    }

    @Bean
    ReporteService reporteService(ClienteReferenciaRepositoryPort clienteReferenciaRepositoryPort,
                                  CuentaRepositoryPort cuentaRepositoryPort,
                                  MovimientoRepositoryPort movimientoRepositoryPort,
                                  Clock clock) {
        return new ReporteService(clienteReferenciaRepositoryPort, cuentaRepositoryPort, movimientoRepositoryPort, clock);
    }
}
