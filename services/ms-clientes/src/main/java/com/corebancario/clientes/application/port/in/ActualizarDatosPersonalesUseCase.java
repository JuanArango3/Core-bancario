package com.corebancario.clientes.application.port.in;

import com.corebancario.clientes.domain.model.Cliente;

public interface ActualizarDatosPersonalesUseCase {
    Cliente actualizarDatosPersonales(ActualizarDatosPersonalesCommand command);
}
