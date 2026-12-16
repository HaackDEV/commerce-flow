package com.haackdev.commercial_management.resource;

import com.haackdev.commercial_management.dto.filtro.ClienteFiltro;
import com.haackdev.commercial_management.dto.request.ClienteRequest;
import com.haackdev.commercial_management.dto.request.TransferenciaClienteRequest;
import com.haackdev.commercial_management.dto.response.ClienteResponse;
import com.haackdev.commercial_management.service.ClienteService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.data.web.SortDefault;

import java.net.URI;

@RestController
@RequestMapping(value = "/clientes")
@Tag(name = "Clientes", description = "Endpoints para gerenciamento de clientes")
public class ClienteResource {

    // Injeção de dependência via construtor
    private final ClienteService service;

    public ClienteResource(ClienteService service) {
        this.service = service;
    }

    @Operation(summary = "Busca todos os clientes", description = "Retorna os clientes visíveis para quem está logado: o ADMIN vê todos, o representante só a carteira dele. Aceita busca por nome ou CNPJ e filtro por cidade.")
    @GetMapping
    public ResponseEntity<PagedModel<ClienteResponse>> findAll(@ParameterObject ClienteFiltro filtro,
                                                               @ParameterObject @SortDefault(sort = "id") Pageable pageable) {
        Page<ClienteResponse> clientes = service.findAll(filtro, pageable);
        return ResponseEntity.ok().body(new PagedModel<>(clientes));
    }

    @Operation(summary = "Busca um cliente por ID", description = "Recupera os detalhes de um cliente em específico filtrando pelo seu ID único.")
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> findById(@PathVariable Long id) {
        ClienteResponse response = service.findById(id);
        return ResponseEntity.ok().body(response);
    }

    @Operation(summary = "Insere um novo cliente", description = "Cadastra um novo cliente na base de dados com as informações fornecidas e retorna o cliente criado. Quem cadastra vira o representante do cliente.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Recurso criado com sucesso")
    @PostMapping
    public ResponseEntity<ClienteResponse> insert(@Valid @RequestBody ClienteRequest request) {
        ClienteResponse response = service.insert(request);
        URI uri = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(uri).body(response);
    }

    @Operation(summary = "Deleta um cliente por ID", description = "Remove um cliente do sistema com base no ID fornecido.")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Recurso deletado com sucesso")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Atualiza um cliente por ID", description = "Modifica as informações de um cliente existente na base de dados.")
    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> update(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        ClienteResponse response = service.update(id, request);
        return ResponseEntity.ok().body(response);
    }

    @Operation(summary = "Transfere um cliente para outro representante", description = "Passa o cliente, com seus pedidos e desenvolvimentos, para a carteira de outro usuário.")
    @PutMapping("/{id}/representante")
    public ResponseEntity<ClienteResponse> transferir(@PathVariable Long id, @Valid @RequestBody TransferenciaClienteRequest request) {
        ClienteResponse response = service.transferir(id, request);
        return ResponseEntity.ok().body(response);
    }
}
