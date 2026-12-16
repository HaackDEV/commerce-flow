package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.filtro.DesenvolvimentoFiltro;
import com.haackdev.commercial_management.dto.request.DesenvolvimentoRequest;
import com.haackdev.commercial_management.dto.request.PedidoRequest;
import com.haackdev.commercial_management.dto.response.DesenvolvimentoResponse;
import com.haackdev.commercial_management.dto.response.PedidoResponse;
import com.haackdev.commercial_management.entity.*;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.entity.enums.StatusDesenvolvimento;
import com.haackdev.commercial_management.mapper.DesenvolvimentoMapper;
import com.haackdev.commercial_management.repository.DesenvolvimentoRepository;
import com.haackdev.commercial_management.repository.ProdutoRepository;
import com.haackdev.commercial_management.security.UsuarioLogado;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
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
 * Testes Unitários da Camada de Serviço para a entidade Desenvolvimento.
 * Agora refatorado para utilizar DTOs (Request e Response) e os repositórios auxiliares.
 */
@ExtendWith(MockitoExtension.class)
public class DesenvolvimentoServiceTest {

    // 1. Injeção das dependências EXATAS que o construtor do Service pede
    @Mock
    private DesenvolvimentoRepository desenvolvimentoRepository;

    @Mock
    private DesenvolvimentoMapper desenvolvimentoMapper;

    @Mock
    private ClienteService clienteService;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private PedidoService pedidoService;

    @Mock
    private UsuarioLogado usuarioLogado;

    @InjectMocks
    private DesenvolvimentoService service;

    private Long idExistente;
    private Long idInexistente;
    private Desenvolvimento desenvolvimento;
    private Cliente cliente;
    private Produto produto;
    
    private DesenvolvimentoRequest desenvolvimentoRequest;
    private DesenvolvimentoResponse desenvolvimentoResponse;
    private PedidoResponse pedidoResponse;
    private Usuario representante;

    /**
     * Preparação inicial, ocorre ANTES de cada método de teste ser executado.
     * Define o comportamento básico dos mocks e instâncias de teste.
     */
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

        produto = new Produto();
        produto.setId(20L);
        produto.setCodigoProduto("PROD-01");
        produto.setDescricao("Produto Teste");

        // Entidade de Banco
        desenvolvimento = new Desenvolvimento();
        desenvolvimento.setId(idExistente);
        desenvolvimento.setCliente(cliente);
        desenvolvimento.setProduto(produto);
        desenvolvimento.setTipo("Amostra");
        desenvolvimento.setDataSolicitacao(LocalDate.now());
        desenvolvimento.setStatus(StatusDesenvolvimento.APROVADO);
        desenvolvimento.setVirouPedido(false);
        desenvolvimento.setValorConvertido(new BigDecimal("100.00"));

        // DTO de Entrada
        desenvolvimentoRequest = new DesenvolvimentoRequest(
                10L, 20L, "Amostra", LocalDate.now(), StatusDesenvolvimento.APROVADO, null, false, new BigDecimal("100.00"), null
        );

        // DTO de Saída
        desenvolvimentoResponse = new DesenvolvimentoResponse(
                idExistente, 10L, "Cliente Teste", 20L, "PROD-01", "Produto Teste", "Amostra", LocalDate.now(), StatusDesenvolvimento.APROVADO, null, false, new BigDecimal("100.00"), null
        );

        // DTO de Saída do Pedido (quando convertido)
        pedidoResponse = new PedidoResponse(
                5L, 10L, "Cliente Teste", LocalDate.now(), new BigDecimal("100.00"), "Conversão de Desenvolvimento", "1x", List.of()
        );
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE CONSULTA
    // -------------------------------------------------------------

    @Test
    public void findAllDoRepresentanteDeveBuscarSoDesenvolvimentosDosClientesDele() {
        // ARRANGE
        Pageable pageable = PageRequest.of(0, 20);
        Mockito.when(desenvolvimentoRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(desenvolvimento), pageable, 1));
        Mockito.when(desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(desenvolvimento)).thenReturn(desenvolvimentoResponse);

        // ACT
        Page<DesenvolvimentoResponse> result = service.findAll(new DesenvolvimentoFiltro(null, null, null, null), pageable);

        // ASSERT
        Assertions.assertFalse(result.isEmpty());
        Assertions.assertEquals(idExistente, result.getContent().get(0).id());
        Assertions.assertEquals("Cliente Teste", result.getContent().get(0).clienteNomeFantasia());
        Mockito.verify(usuarioLogado).get(); // a carteira entrou na consulta (o filtro real é testado em BuscaNasListagensTest)
    }

    @Test
    public void findAllDoAdminDeveBuscarTodos() {
        Mockito.when(usuarioLogado.isAdmin()).thenReturn(true);
        Pageable pageable = PageRequest.of(0, 20);
        Mockito.when(desenvolvimentoRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(desenvolvimento), pageable, 1));
        Mockito.when(desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(desenvolvimento)).thenReturn(desenvolvimentoResponse);

        Page<DesenvolvimentoResponse> result = service.findAll(new DesenvolvimentoFiltro(null, null, null, null), pageable);

        Assertions.assertEquals(1, result.getContent().size());
        Mockito.verify(usuarioLogado, Mockito.never()).get(); // sem carteira para o ADMIN
    }

    @Test
    public void findByIdDeveRetornarDesenvolvimentoResponseQuandoIdExistir() {
        // ARRANGE
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(desenvolvimento));
        Mockito.when(desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(desenvolvimento)).thenReturn(desenvolvimentoResponse);

        // ACT
        DesenvolvimentoResponse result = service.findById(idExistente);

        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
    }

    @Test
    public void findByIdDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idInexistente, representante)).thenReturn(Optional.empty());
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.findById(idInexistente));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE INSERÇÃO
    // -------------------------------------------------------------

    @Test
    public void insertDeveSalvarERetornarDesenvolvimentoResponseQuandoDadosValidos() {
        // ARRANGE: O Mapper devolve uma entidade vazia, e os repositórios auxiliadores validam as chaves
        Mockito.when(desenvolvimentoMapper.requestToDesenvolvimento(any())).thenReturn(new Desenvolvimento());
        
        // Simulando que Cliente e Produto existem no banco
        Mockito.when(clienteService.buscarVisivel(10L)).thenReturn(cliente);
        Mockito.when(produtoRepository.existsById(20L)).thenReturn(true);
        Mockito.when(produtoRepository.getReferenceById(20L)).thenReturn(produto);
        
        Mockito.when(desenvolvimentoRepository.save(any())).thenReturn(desenvolvimento);
        Mockito.when(desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(desenvolvimento)).thenReturn(desenvolvimentoResponse);

        // ACT
        DesenvolvimentoResponse result = service.insert(desenvolvimentoRequest);

        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
        Mockito.verify(desenvolvimentoRepository).save(any());
    }

    @Test
    public void insertDeveLancarResourceNotFoundExceptionQuandoClienteNaoExistir() {
        Mockito.when(desenvolvimentoMapper.requestToDesenvolvimento(any())).thenReturn(new Desenvolvimento());
        Mockito.when(clienteService.buscarVisivel(10L)).thenThrow(new ResourceNotFoundException(10L)); // não existe ou é de outro representante

        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.insert(desenvolvimentoRequest));
        Mockito.verify(desenvolvimentoRepository, Mockito.never()).save(any());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE ATUALIZAÇÃO
    // -------------------------------------------------------------

    @Test
    public void updateDeveRetornarDesenvolvimentoResponseQuandoIdExistir() {
        // ARRANGE
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(desenvolvimento));
        
        Mockito.when(clienteService.buscarVisivel(10L)).thenReturn(cliente);
        Mockito.when(produtoRepository.existsById(20L)).thenReturn(true);
        Mockito.when(produtoRepository.getReferenceById(20L)).thenReturn(produto);
        
        Mockito.when(desenvolvimentoRepository.save(any())).thenReturn(desenvolvimento);
        Mockito.when(desenvolvimentoMapper.desenvolvimentoToDesenvolvimentoResponse(desenvolvimento)).thenReturn(desenvolvimentoResponse);

        // ACT
        DesenvolvimentoResponse result = service.update(idExistente, desenvolvimentoRequest);

        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
        Mockito.verify(desenvolvimentoRepository).save(desenvolvimento);
    }

    @Test
    public void updateDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idInexistente, representante)).thenReturn(Optional.empty());
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.update(idInexistente, desenvolvimentoRequest));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE EXCLUSÃO
    // -------------------------------------------------------------

    @Test
    public void deleteDeveNaoFazerNadaQuandoIdExistir() {
        Mockito.when(desenvolvimentoRepository.existsById(idExistente)).thenReturn(true);
        Mockito.doNothing().when(desenvolvimentoRepository).deleteById(idExistente);

        Assertions.assertDoesNotThrow(() -> service.delete(idExistente));
        Mockito.verify(desenvolvimentoRepository).deleteById(idExistente);
    }

    @Test
    public void deleteDeveLancarDatabaseExceptionQuandoHouverViolacaoDeIntegridade() {
        Mockito.when(desenvolvimentoRepository.existsById(idExistente)).thenReturn(true);
        Mockito.doThrow(DataIntegrityViolationException.class).when(desenvolvimentoRepository).deleteById(idExistente);

        Assertions.assertThrows(DatabaseException.class, () -> service.delete(idExistente));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE CONVERSÃO (DESENVOLVIMENTO -> PEDIDO)
    // -------------------------------------------------------------

    @Test
    public void converterEmPedidoDeveRetornarPedidoResponseQuandoSucesso() {
        // ARRANGE
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(desenvolvimento));
        Mockito.when(pedidoService.insert(any(PedidoRequest.class))).thenReturn(pedidoResponse);
        
        // ACT
        PedidoResponse result = service.converterEmPedido(idExistente);
        
        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(5L, result.id());
        Assertions.assertTrue(desenvolvimento.getVirouPedido()); // Garante que a entidade foi alterada em memória
        Assertions.assertNotNull(desenvolvimento.getDataConversao());
        
        Mockito.verify(desenvolvimentoRepository).save(desenvolvimento); // Garante que o desenvolvimento atualizado foi salvo
        Mockito.verify(pedidoService).insert(any(PedidoRequest.class)); // Garante que chamou o service de pedido enviando o DTO
    }

    @Test
    public void converterEmPedidoDeveLancarDatabaseExceptionQuandoJaConvertido() {
        desenvolvimento.setVirouPedido(true);
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(desenvolvimento));
        
        Assertions.assertThrows(DatabaseException.class, () -> service.converterEmPedido(idExistente));
    }

    @Test
    public void converterEmPedidoDeveLancarDatabaseExceptionQuandoNaoAprovado() {
        desenvolvimento.setStatus(StatusDesenvolvimento.EM_ANALISE);
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(desenvolvimento));
        
        Assertions.assertThrows(DatabaseException.class, () -> service.converterEmPedido(idExistente));
    }

    @Test
    public void converterEmPedidoDeveLancarDatabaseExceptionQuandoValorConvertidoForNulo() {
        desenvolvimento.setValorConvertido(null);
        Mockito.when(desenvolvimentoRepository.findByIdAndClienteRepresentante(idExistente, representante)).thenReturn(Optional.of(desenvolvimento));
        
        Assertions.assertThrows(DatabaseException.class, () -> service.converterEmPedido(idExistente));
    }
}
