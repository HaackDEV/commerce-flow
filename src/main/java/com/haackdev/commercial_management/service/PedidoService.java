package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.filtro.PedidoFiltro;
import com.haackdev.commercial_management.dto.request.PedidoRequest;
import com.haackdev.commercial_management.dto.response.PedidoResponse;
import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.ItemPedido;
import com.haackdev.commercial_management.entity.Pedido;
import com.haackdev.commercial_management.mapper.PedidoMapper;
import com.haackdev.commercial_management.repository.PedidoRepository;
import com.haackdev.commercial_management.repository.specs.PedidoSpecs;
import com.haackdev.commercial_management.security.UsuarioLogado;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Optional;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ClienteService clienteService;
    private final PedidoMapper pedidoMapper;
    private final UsuarioLogado usuarioLogado;

    public PedidoService(PedidoRepository pedidoRepository, ClienteService clienteService, PedidoMapper pedidoMapper, UsuarioLogado usuarioLogado) {
        this.pedidoRepository = pedidoRepository;
        this.clienteService = clienteService;
        this.pedidoMapper = pedidoMapper;
        this.usuarioLogado = usuarioLogado;
    }

    // Busca os pedidos com os filtros preenchidos: o ADMIN vê todos, o representante só os dos clientes dele
    public Page<PedidoResponse> findAll(PedidoFiltro filtro, Pageable pageable) {
        Specification<Pedido> spec = PedidoSpecs.comFiltro(filtro);
        if (!usuarioLogado.isAdmin()) {
            spec = spec.and(PedidoSpecs.daCarteira(usuarioLogado.get()));
        }
        return pedidoRepository.findAll(spec, pageable).map(pedidoMapper::pedidoToPedidoResponse); // O banco já devolve só a página pedida (LIMIT/OFFSET)
    }

    // Busca um pedido pelo ID
    public PedidoResponse findById(Long id) {
        return pedidoMapper.pedidoToPedidoResponse(buscarVisivel(id));
    }

    // Pedido de cliente de outro representante dá 404, como se não existisse
    private Pedido buscarVisivel(Long id) {
        Optional<Pedido> pedido = usuarioLogado.isAdmin()
                ? pedidoRepository.findById(id)
                : pedidoRepository.findByIdAndClienteRepresentante(id, usuarioLogado.get());
        return pedido.orElseThrow(() -> new ResourceNotFoundException(id));
    }

    @Transactional
    // Insere um novo pedido
    public PedidoResponse insert(PedidoRequest request) {
        Pedido pedido = pedidoMapper.requestToPedido(request);
        pedido.setId(null);

        // O cliente precisa existir e ser visível para quem está logado
        Cliente cliente = clienteService.buscarVisivel(request.clienteId());
        pedido.setCliente(cliente);

        // Vínculo bidirecional para itens
        for (ItemPedido item : pedido.getItens()) {
            item.setPedido(pedido);
        }

        pedido.setValorTotal(pedido.getValorTotalCalculado());
        pedido = pedidoRepository.save(pedido);
        return pedidoMapper.pedidoToPedidoResponse(pedido);
    }

    @Transactional
    // Deleta um pedido pelo ID
    public void delete(Long id) {
        if (!pedidoRepository.existsById(id)) {
            throw new ResourceNotFoundException(id);
        }
        try {
            pedidoRepository.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new DatabaseException("Não é possível deletar um pedido pois ele possui vínculos no banco de dados.");
        }
    }

    @Transactional
    // Atualiza um pedido existente
    public PedidoResponse update(Long id, PedidoRequest request) {
        Pedido entity = buscarVisivel(id); // 404 se não existe ou se é de outro representante
        updateData(entity, request);

        // O cliente novo também precisa ser visível (não dá para mover o pedido para cliente alheio)
        Cliente cliente = clienteService.buscarVisivel(request.clienteId());
        entity.setCliente(cliente);

        entity.getItens().clear();
        Pedido pedidoTemporario = pedidoMapper.requestToPedido(request);
        for (ItemPedido novoItem : pedidoTemporario.getItens()) {
            entity.addItem(novoItem);
        }

        entity.setValorTotal(entity.getValorTotalCalculado());

        entity = pedidoRepository.save(entity);
        return pedidoMapper.pedidoToPedidoResponse(entity);
    }

    // Método auxiliar para atualizar dados básicos
    private void updateData(Pedido entity, PedidoRequest request) {
        entity.setDataPedido(request.dataPedido());
        entity.setCondicaoPagamento(request.condicaoPagamento());
        entity.setParcelas(request.parcelas());
    }
}
