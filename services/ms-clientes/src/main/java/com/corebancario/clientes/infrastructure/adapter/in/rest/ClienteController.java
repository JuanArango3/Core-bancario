package com.corebancario.clientes.infrastructure.adapter.in.rest;

import com.corebancario.clientes.application.port.in.ConsultarClienteUseCase;
import com.corebancario.clientes.application.port.in.CrearClienteUseCase;
import com.corebancario.clientes.domain.model.Cliente;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
class ClienteController {

    private final CrearClienteUseCase crearClienteUseCase;
    private final ConsultarClienteUseCase consultarClienteUseCase;

    @PostMapping
    ResponseEntity<ClienteResponse> crear(@Valid @RequestBody CrearClienteRequest request) {
        Cliente cliente = crearClienteUseCase.crear(ClienteRestMapper.toCommand(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{clienteId}")
                .buildAndExpand(cliente.getClienteId())
                .toUri();
        return ResponseEntity.created(location).body(ClienteRestMapper.toResponse(cliente));
    }

    @GetMapping("/{clienteId}")
    ClienteResponse consultar(@PathVariable UUID clienteId) {
        return ClienteRestMapper.toResponse(consultarClienteUseCase.consultarPorClienteId(clienteId));
    }
}
