package com.corebancario.clientes.infrastructure.adapter.in.rest;

import com.corebancario.clientes.application.port.in.ActualizarDatosPersonalesUseCase;
import com.corebancario.clientes.application.port.in.ConsultarClienteUseCase;
import com.corebancario.clientes.application.port.in.CrearClienteUseCase;
import com.corebancario.clientes.application.port.in.EliminarClienteUseCase;
import com.corebancario.clientes.domain.model.Cliente;
import com.corebancario.clientes.infrastructure.adapter.in.rest.request.ActualizarDatosPersonalesRequest;
import com.corebancario.clientes.infrastructure.adapter.in.rest.request.CrearClienteRequest;
import com.corebancario.clientes.infrastructure.adapter.in.rest.response.ClienteResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
class ClienteController {

    private final CrearClienteUseCase crearClienteUseCase;
    private final ConsultarClienteUseCase consultarClienteUseCase;
    private final ActualizarDatosPersonalesUseCase actualizarDatosPersonalesUseCase;
    private final EliminarClienteUseCase eliminarClienteUseCase;

    @PostMapping
    ResponseEntity<ClienteResponse> crear(@Valid @RequestBody CrearClienteRequest request) {
        Cliente cliente = crearClienteUseCase.crear(ClienteRestMapper.toCrearClienteCommand(request));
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

    @PutMapping("/{clienteId}")
    ClienteResponse actualizarDatosPersonales(@PathVariable UUID clienteId,
                                              @Valid @RequestBody ActualizarDatosPersonalesRequest request) {
        Cliente cliente = actualizarDatosPersonalesUseCase
                .actualizarDatosPersonales(ClienteRestMapper.toActualizarDatosPersonalesCommand(clienteId, request));
        return ClienteRestMapper.toResponse(cliente);
    }

    @DeleteMapping("/{clienteId}")
    ResponseEntity<Void> eliminar(@PathVariable UUID clienteId) {
        eliminarClienteUseCase.eliminarCliente(clienteId);
        return ResponseEntity.noContent().build();
    }

}
