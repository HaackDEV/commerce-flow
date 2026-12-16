package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.filtro.ClienteFiltro;
import com.haackdev.commercial_management.dto.request.ClienteRequest;
import com.haackdev.commercial_management.dto.request.TransferenciaClienteRequest;
import com.haackdev.commercial_management.dto.response.ClienteResponse;
import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.mapper.ClienteMapper;
import com.haackdev.commercial_management.repository.ClienteRepository;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.haackdev.commercial_management.repository.specs.ClienteSpecs;
import com.haackdev.commercial_management.security.UsuarioLogado;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Optional;

@Service
public class ClienteService {

    // Injeção de dependência via construtor
    private final ClienteRepository clienteRepository;
    private final ClienteMapper clienteMapper;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioLogado usuarioLogado;

    public ClienteService(ClienteRepository clienteRepository, ClienteMapper clienteMapper,
                          UsuarioRepository usuarioRepository, UsuarioLogado usuarioLogado) {
        this.clienteRepository = clienteRepository;
        this.clienteMapper = clienteMapper;
        this.usuarioRepository = usuarioRepository;
        this.usuarioLogado = usuarioLogado;
    }
    
    // Busca os clientes com os filtros preenchidos: o ADMIN vê todos, o representante só a carteira dele
    public Page<ClienteResponse> findAll(ClienteFiltro filtro, Pageable pageable) {
        Specification<Cliente> spec = ClienteSpecs.comFiltro(filtro);
        if (!usuarioLogado.isAdmin()) {
            spec = spec.and(ClienteSpecs.daCarteira(usuarioLogado.get()));
        }
        return clienteRepository.findAll(spec, pageable).map(clienteMapper::clienteToClienteResponse); // O banco já devolve só a página pedida (LIMIT/OFFSET)
    }

    // Busca um cliente pelo ID
    public ClienteResponse findById(Long id) {
        return clienteMapper.clienteToClienteResponse(buscarVisivel(id));
    }

    // Cliente que o usuário logado pode ver. Cliente de outro representante dá 404,
    // como se não existisse (igual ao GitHub com repositório privado).
    // Pedidos e desenvolvimentos também passam por aqui para validar o cliente.
    public Cliente buscarVisivel(Long id) {
        Optional<Cliente> cliente = usuarioLogado.isAdmin()
                ? clienteRepository.findById(id)
                : clienteRepository.findByIdAndRepresentante(id, usuarioLogado.get());
        return cliente.orElseThrow(() -> new ResourceNotFoundException(id));
    }

    // Insere um novo cliente
    public ClienteResponse insert(ClienteRequest request) {
        Cliente cliente = clienteMapper.requestToCliente(request); // Converte um ClienteRequest para Cliente
        cliente.setId(null); // Define o ID como null para que o banco de dados gere um novo ID
        cliente.setRepresentante(usuarioLogado.get()); // Quem cadastra vira o dono
        cliente = clienteRepository.save(cliente); // Salva o cliente no banco de dados
        return clienteMapper.clienteToClienteResponse(cliente); // Converte um Cliente para ClienteResponse
    }

    // Deleta um cliente pelo ID
    public void delete(Long id) {
        if (!clienteRepository.existsById(id)) {
            throw new ResourceNotFoundException(id);
        }
        try {
            clienteRepository.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new DatabaseException("Não é possível deletar um cliente pois ele possui vínculos no banco de dados.");
        }
    }

    // Atualiza um cliente existente
    public ClienteResponse update(Long id, ClienteRequest request) {
        Cliente entity = buscarVisivel(id); // 404 se não existe ou se é de outro representante
        updateData(entity, request); // Atualiza os dados do cliente
        entity = clienteRepository.save(entity); // Salva o cliente no banco de dados
        return clienteMapper.clienteToClienteResponse(entity); // Converte um Cliente para ClienteResponse
    }

    // Passa o cliente (com seus pedidos e desenvolvimentos) para outro representante. Só ADMIN.
    public ClienteResponse transferir(Long id, TransferenciaClienteRequest request) {
        Cliente cliente = buscarVisivel(id);
        Usuario novoRepresentante = usuarioRepository.findById(request.representanteId())
                .orElseThrow(() -> new ResourceNotFoundException(request.representanteId()));
        cliente.setRepresentante(novoRepresentante);
        cliente = clienteRepository.save(cliente);
        return clienteMapper.clienteToClienteResponse(cliente);
    }

    // Metodo auxiliar para atualizar os dados do cliente
    private void updateData(Cliente entity, ClienteRequest request) {
        entity.setRazaoSocial(request.razaoSocial());
        entity.setNomeFantasia(request.nomeFantasia());
        entity.setCnpj(request.cnpj());
        entity.setEnderecoCompleto(request.enderecoCompleto());
        entity.setCidade(request.cidade());
        entity.setEstado(request.estado());
        entity.setTelefoneGeral(request.telefoneGeral());
        entity.setEmailGeral(request.emailGeral());
        entity.setContatoDesenvolvimento(request.contatoDesenvolvimento());
        entity.setContatoCompras(request.contatoCompras());
        entity.setCondicoesPagamento(request.condicoesPagamento());
    }
}
