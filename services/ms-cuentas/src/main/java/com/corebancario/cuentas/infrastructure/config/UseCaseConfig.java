package com.corebancario.cuentas.infrastructure.config;

import com.corebancario.cuentas.application.port.out.ClienteReferenciaRepositoryPort;
import com.corebancario.cuentas.application.port.out.ConsultaClientesPort;
import com.corebancario.cuentas.application.port.out.CuentaRepositoryPort;
import com.corebancario.cuentas.application.port.out.EventoProcesadoRepositoryPort;
import com.corebancario.cuentas.application.service.CuentaService;
import com.corebancario.cuentas.application.service.ReplicaClienteService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class UseCaseConfig {

    @Bean
    CuentaService cuentaService(CuentaRepositoryPort cuentaRepositoryPort, ConsultaClientesPort consultaClientesPort) {
        return new CuentaService(cuentaRepositoryPort, consultaClientesPort);
    }

    @Bean
    ReplicaClienteService replicaClienteService(ClienteReferenciaRepositoryPort clienteReferenciaRepositoryPort,
                                                EventoProcesadoRepositoryPort eventoProcesadoRepositoryPort) {
        return new ReplicaClienteService(clienteReferenciaRepositoryPort, eventoProcesadoRepositoryPort);
    }
}
