package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.filtro.PedidoFiltro;
import com.haackdev.commercial_management.dto.request.ItemPedidoRequest;
import com.haackdev.commercial_management.dto.request.PedidoRequest;
import com.haackdev.commercial_management.dto.response.ItemPedidoResponse;
import com.haackdev.commercial_management.dto.response.PedidoResponse;
import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.ItemPedido;
import com.haackdev.commercial_management.entity.Pedido;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.mapper.PedidoMapper;
import com.haackdev.commercial_management.repository.PedidoRepository;
import com.haackdev.commercial_management.security.UsuarioLogado;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

/**
 * Testes Unitários da Camada de Serviço para a entidade Pedido.
 * Refatorado para o padrão DTO.
 */
@ExtendWith(MockitoExtension.class)
public class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private ClienteService clienteService;

    @Mock
    private UsuarioLogado usuarioLogado;

    @Mock
    private PedidoMapper pedidoMapper;

    @InjectMocks
    private PedidoService service;

    private Long idExistente;
    private Long idInexistente;
    private Pedido pedido;
    private Cliente cliente;
    private PedidoRequest requestDTO;
    private PedidoResponse responseDTO;
    private Usuario representante;

    @BeforeEach
    void setUp() throws Exception {
        idExistente = 1L;
        idInexistente = 99L;

        // Por padrão, quem está logado é um REPRESENTANTE (o caso mais restrito)
        representante = new Usuario(5L, "Representante", "rep@teste.com", "senha", RoleUsuario.ROLE_REPRESENTANTE);
        Mockito.lenient().when(usuarioLogado.get()).thenReturn(representante);
        Mockito.lenient().when(usuarioLogado.isAdmin()).thenReturn(false);

        cliente = new Cliente();
        cliente.setId(10L);
        cliente.setNomeFantasia("Cliente Teste");
        cliente.setRepresentante(representante);

        pedido = new Pedido();
        pedido.setId(idExistente);
        pedido.setCliente(cliente);

        ItemPedido item = new ItemPedido();
        item.setId(20L);
        item.setQuantidade(2);
        item.setValorUnitario(new BigDecimal("50.00"));
        pedido.addItem(item);

        ItemPedidoRequest itemRequest = new ItemPedidoRequest(30L, 2, new BigDecimal("50.00"));
        requestDTO = new PedidoRequest(
                10L, LocalDate.now(), "Boleto", "1x", List.of(itemRequest)
        );

        ItemPedidoResponse itemResponse = new ItemPedidoResponse(20L, 30L, "Produto Teste", 2, new BigDecimal("50.00"), new BigDecimal("100.00"));
        responseDTO = new PedidoResponse(
                idExistente, 10L, "Cliente Teste", LocalDate.now(), new BigDecimal("100.00"), "Boleto", "1x", List.of(itemResponse)
        );
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE CONSULTA
    // -------------------------------------------------------------

    @Test
    public void findAllDoRepresentanteDeveBuscarSoPedidosDosClientesDele() {
        Pageable pageable = PageRequest.of(0, 20);
        Mockito.when(pedidoRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(pedido), pageable, 1));
        Mockito.when(pedidoMapper.pedidoToPedidoResponse(pedido)).thenReturn(responseDTO);
        
        Page<PedidoResponse> result = service.findAll(new PedidoFiltro(null, null, null), pageable);
        
        Assertions.assertFalse(result.isEmpty());
        Assertions.assertEquals(idExistente, result.getContent().get(0).id());
        Mockito.verify(usuarioLogado).get(); // a carteira entrou na consulta (o filtro real é testado em BuscaNasListagensTest)
    }

    @Test
    public void findAllDoAdminDeveBuscarTodos() {
        Mockito.when(usuarioLogado.isAdmin()).thenReturn(true);
        Pageable pageable = PageRequest.of(0, 20);
        Mockito.when(pedidoRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(pedido), pageable, 1));
        Mockito.when(pedidoMapper.pedidoToPedidoResponse(pedido)).thenReturn(responseDTO);

        Page<PedidoResponse> result = service.findAll(new PedidoFiltro(null, null, null), pageable);

        Assertions.assertEquals(1, result.getContent().size());
        Mockito.verify(usuarioLogado, Mockito.never()).get(); // sem carteira para o ADMIN
    }

    @Test
    public void findByIdDeveRetornarPedidoResponseQuandoIdExistir() {
        Mockito.when(pedidoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(pedido));
        Mockito.when(pedidoMapper.pedidoToPedidoResponse(pedido)).thenReturn(responseDTO);
        
        PedidoResponse result = service.findById(idExistente);
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
    }

    @Test
    public void findByIdDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        Mockito.when(pedidoRepository.findByIdAndClienteRepresentante(idInexistente, representante)).thenReturn(Optional.empty());
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.findById(idInexistente));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE INSERÇÃO
    // -------------------------------------------------------------

    @Test
    public void insertDeveSalvarERetornarPedidoResponse() {
        Mockito.when(pedidoMapper.requestToPedido(any())).thenReturn(pedido);
        Mockito.when(clienteService.buscarVisivel(10L)).thenReturn(cliente);
        Mockito.when(pedidoRepository.save(any())).thenReturn(pedido);
        Mockito.when(pedidoMapper.pedidoToPedidoResponse(any())).thenReturn(responseDTO);
        
        PedidoResponse result = service.insert(requestDTO);
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
        Mockito.verify(pedidoRepository).save(any());
    }

    @Test
    public void insertDeveLancarResourceNotFoundExceptionQuandoClienteNaoExistir() {
        Mockito.when(pedidoMapper.requestToPedido(any())).thenReturn(pedido);
        Mockito.when(clienteService.buscarVisivel(10L)).thenThrow(new ResourceNotFoundException(10L)); // não existe ou é de outro representante

        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.insert(requestDTO));
        Mockito.verify(pedidoRepository, Mockito.never()).save(any());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE EXCLUSÃO
    // -------------------------------------------------------------

    @Test
    public void deleteDeveNaoFazerNadaQuandoIdExistir() {
        Mockito.when(pedidoRepository.existsById(idExistente)).thenReturn(true);
        Mockito.doNothing().when(pedidoRepository).deleteById(idExistente);
        
        Assertions.assertDoesNotThrow(() -> service.delete(idExistente));
    }

    @Test
    public void deleteDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        Mockito.when(pedidoRepository.existsById(idInexistente)).thenReturn(false);
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.delete(idInexistente));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE ATUALIZAÇÃO
    // -------------------------------------------------------------

    @Test
    public void updateDeveRetornarPedidoResponseQuandoIdExistir() {
        Mockito.when(pedidoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(pedido));
        Mockito.when(clienteService.buscarVisivel(10L)).thenReturn(cliente);
        Mockito.when(pedidoMapper.requestToPedido(any())).thenReturn(pedido);
        Mockito.when(pedidoRepository.save(any())).thenReturn(pedido);
        Mockito.when(pedidoMapper.pedidoToPedidoResponse(any())).thenReturn(responseDTO);
        
        PedidoResponse result = service.update(idExistente, requestDTO);
        
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
    }

    @Test
    public void updateDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        Mockito.when(pedidoRepository.findByIdAndClienteRepresentante(idInexistente, representante)).thenReturn(Optional.empty());
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.update(idInexistente, requestDTO));
    }

    @Test
    public void updateNaoDeveMoverPedidoParaClienteDeOutroRepresentante() {
        Mockito.when(pedidoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(pedido));
        Mockito.when(clienteService.buscarVisivel(10L)).thenThrow(new ResourceNotFoundException(10L));

        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.update(idExistente, requestDTO));
        Mockito.verify(pedidoRepository, Mockito.never()).save(any());
    }
}
