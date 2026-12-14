package com.corebancario.clientes.application.port.out;

import com.corebancario.clientes.domain.event.EventoCliente;

public interface PublicadorEventosPort {

    void publicar(EventoCliente evento);
}
