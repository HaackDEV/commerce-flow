package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.filtro.DesenvolvimentoFiltro;
import com.haackdev.commercial_management.dto.request.DesenvolvimentoRequest;
import com.haackdev.commercial_management.dto.request.ItemPedidoRequest;
import com.haackdev.commercial_management.dto.request.PedidoRequest;
import com.haackdev.commercial_management.dto.response.DesenvolvimentoResponse;
import com.haackdev.commercial_management.dto.response.PedidoResponse;
import com.haackdev.commercial_management.entity.*;
import com.haackdev.commercial_management.entity.enums.StatusDesenvolvimento;
import com.haackdev.commercial_management.mapper.DesenvolvimentoMapper;
import com.haackdev.commercial_management.repository.DesenvolvimentoRepository;
import com.haackdev.commercial_management.repository.ProdutoRepository;
import com.haackdev.commercial_management.repository.specs.DesenvolvimentoSpecs;
import com.haackdev.commercial_management.security.UsuarioLogado;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class DesenvolvimentoService {

    private final DesenvolvimentoRepository desenvolvimentoRepository;
    private final DesenvolvimentoMapper desenvolvimentoMapper;
    private final ClienteService clienteService;
    private final ProdutoRepository produtoRepository;
    private final PedidoService pedidoService;
    private final UsuarioLogado usuarioLogado;

    public DesenvolvimentoService(DesenvolvimentoRepository desenvolvimentoRepository, DesenvolvimentoMapper desenvolvimentoMapper, ClienteService clienteService, ProdutoRepository produtoRepository, PedidoService pedidoService, UsuarioLogado usuarioLogado) {
        this.desenvolvimentoRepository = desenvolvimentoRepository;
        this.desenvolvimentoMapper = desenvolvimentoMapper;
        this.clienteService = clienteService;
        this.produtoRepository = produtoRepository;
        this.pedidoService = pedidoService;
        this.usuarioLogado = usuarioLogado;
    }

    // Busca os desenvolvimentos com os filtros preenchidos: o ADMIN vê todos, o representante só os dos clientes dele
    public Page<DesenvolvimentoResponse> findAll(DesenvolvimentoFiltro filtro, Pageable pageable) {
        Specification<Desenvolvimento> spec = DesenvolvimentoSpecs.comFiltro(filtro);
        if (!usuarioLogado.isAdmin()) {
            spec = spec.and(DesenvolvimentoSpecs.daCarteira(usuarioLogado.get()));
        }
        return desenvolvimentoRepository.findAll(spec, pageable).map(desenvolvimentoMapper::desenvolvimentoToDesenvolvimentoResponse); // O banco já devolve só a página pedida (LIMIT/OFFSET)
    }

    // Busca um desenvolvimento pelo ID
    public DesenvolvimentoResponse findById(Long id) {
        return desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(buscarVisivel(id));
    }

    // Desenvolvimento de cliente de outro representante dá 404, como se não existisse
    private Desenvolvimento buscarVisivel(Long id) {
        Optional<Desenvolvimento> desenvolvimento = usuarioLogado.isAdmin()
                ? desenvolvimentoRepository.findById(id)
                : desenvolvimentoRepository.findByIdAndClienteRepresentante(id, usuarioLogado.get());
        return desenvolvimento.orElseThrow(() -> new ResourceNotFoundException(id));
    }

    // Insere um novo desenvolvimento
    public DesenvolvimentoResponse insert(DesenvolvimentoRequest request) {
        Desenvolvimento desenvolvimento = desenvolvimentoMapper.requestToDesenvolvimento(request); // Converte um DesenvolvimentoRequest para Desenvolvimento
        desenvolvimento.setId(null); // Define o ID como null para que o banco de dados gere um novo ID

        Cliente cliente = clienteService.buscarVisivel(request.clienteId()); // Precisa ser visível para quem está logado

        if (!produtoRepository.existsById(request.produtoId())) {
            throw new ResourceNotFoundException(request.produtoId());
        }

        Produto produto = produtoRepository.getReferenceById(request.produtoId());

        desenvolvimento.setCliente(cliente);
        desenvolvimento.setProduto(produto);

        desenvolvimento = desenvolvimentoRepository.save(desenvolvimento); // Salva o Desenvolvimento no banco de dados
        return desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(desenvolvimento); // Converte um Desenvolvimento para DesenvolvimentoResponse
    }

    // Deleta um desenvolvimento pelo ID
    public void delete(Long id) {
        if (!desenvolvimentoRepository.existsById(id)) {
            throw new ResourceNotFoundException(id);
        }
        try {
            desenvolvimentoRepository.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new DatabaseException(
                    "Não é possível deletar este desenvolvimento pois ele possui vínculos no banco de dados.");
        }
    }

    // Atualiza um desenvolvimento existente
    public DesenvolvimentoResponse update(Long id, DesenvolvimentoRequest desenvolvimentoRequest) {
        Desenvolvimento entity = buscarVisivel(id); // 404 se não existe ou se é de outro representante
        Cliente cliente = clienteService.buscarVisivel(desenvolvimentoRequest.clienteId());

        if (!produtoRepository.existsById(desenvolvimentoRequest.produtoId())) {
            throw new ResourceNotFoundException(desenvolvimentoRequest.produtoId());
        }

        updateData(entity, desenvolvimentoRequest);
        Produto produto = produtoRepository.getReferenceById(desenvolvimentoRequest.produtoId());
        entity.setCliente(cliente);
        entity.setProduto(produto);
        entity = desenvolvimentoRepository.save(entity);
        return desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(entity);
    }

    // Metodo auxiliar para atualizar os dados do desenvolvimento
    private void updateData(Desenvolvimento entity, DesenvolvimentoRequest novoDesenvolvimento) {
        entity.setTipo(novoDesenvolvimento.tipo());
        entity.setDataSolicitacao(novoDesenvolvimento.dataSolicitacao());
        entity.setStatus(novoDesenvolvimento.status());
        entity.setMotivoReprovacao(novoDesenvolvimento.motivoReprovacao());
        entity.setVirouPedido(novoDesenvolvimento.virouPedido());
        entity.setValorConvertido(novoDesenvolvimento.valorConvertido());
        entity.setDataConversao(novoDesenvolvimento.dataConversao());
    }

    @Transactional
    public PedidoResponse converterEmPedido(Long id) {
        Desenvolvimento desenvolvimento = buscarVisivel(id);

        if (desenvolvimento.getVirouPedido() == true) {
            throw new DatabaseException("Este desenvolvimento já foi convertido em pedido.");
        }

        if (desenvolvimento.getStatus() != StatusDesenvolvimento.APROVADO) {
            throw new DatabaseException("Apenas desenvolvimentos aprovados podem ser convertidos em pedido.");
        }

        if (desenvolvimento.getValorConvertido() == null) {
            throw new DatabaseException("O desenvolvimento não possui um valor de conversão definido. Atualize o desenvolvimento antes de faturá-lo.");
        }

        // Criar o Item do Pedido via Request DTO
        ItemPedidoRequest itemRequest = new ItemPedidoRequest(
                desenvolvimento.getProduto().getId(),
                1,
                desenvolvimento.getValorConvertido()
        );

        // Criar o Pedido via Request DTO
        PedidoRequest pedidoRequest = new PedidoRequest(
                desenvolvimento.getCliente().getId(),
                LocalDate.now(),
                "Conversão de Desenvolvimento",
                "1x",
                List.of(itemRequest)
        );

        // Inserir via Service de Pedido (que agora retorna PedidoResponse)
        PedidoResponse pedidoResponse = pedidoService.insert(pedidoRequest);

        // Atualizar status do desenvolvimento
        desenvolvimento.setVirouPedido(true);
        desenvolvimento.setDataConversao(LocalDate.now());
        desenvolvimentoRepository.save(desenvolvimento);

        return pedidoResponse;
    }
}
