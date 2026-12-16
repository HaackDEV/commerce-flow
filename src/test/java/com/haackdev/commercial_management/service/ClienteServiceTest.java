package com.haackdev.commercial_management.service;

import com.haackdev.commercial_management.dto.filtro.ClienteFiltro;
import com.haackdev.commercial_management.dto.request.ClienteRequest;
import com.haackdev.commercial_management.dto.request.TransferenciaClienteRequest;
import com.haackdev.commercial_management.dto.response.ClienteResponse;
import com.haackdev.commercial_management.entity.Cliente;
import com.haackdev.commercial_management.entity.Usuario;
import com.haackdev.commercial_management.entity.enums.RoleUsuario;
import com.haackdev.commercial_management.mapper.ClienteMapper;
import com.haackdev.commercial_management.repository.ClienteRepository;
import com.haackdev.commercial_management.repository.UsuarioRepository;
import com.haackdev.commercial_management.security.UsuarioLogado;
import com.haackdev.commercial_management.service.exceptions.DatabaseException;
import com.haackdev.commercial_management.service.exceptions.ResourceNotFoundException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

/**
 * Testes Unitários da Camada de Serviço para a entidade Cliente.
 * Usa Mockito para isolar a lógica de negócio das dependências de banco de dados.
 */
@ExtendWith(MockitoExtension.class)
public class ClienteServiceTest {

    @Mock
    private ClienteRepository repository;

    @Mock
    private ClienteMapper mapper;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UsuarioLogado usuarioLogado;

    @InjectMocks
    private ClienteService service;

    private Long idExistente;
    private Long idInexistente;
    private Cliente cliente;
    private ClienteResponse clienteResponse;
    private ClienteRequest clienteRequest;
    private Usuario representante;

    /**
     * Preparação inicial, ocorre ANTES de cada método de teste ser executado.
     * Serve para configurar os cenários comuns de Mock.
     */
    @BeforeEach
    void setUp() throws Exception {
        idExistente = 1L;
        idInexistente = 2L;

        // Por padrão, quem está logado é um REPRESENTANTE (o caso mais restrito)
        representante = new Usuario(10L, "Representante", "rep@teste.com", "senha", RoleUsuario.ROLE_REPRESENTANTE);
        Mockito.lenient().when(usuarioLogado.get()).thenReturn(representante);
        Mockito.lenient().when(usuarioLogado.isAdmin()).thenReturn(false);

        cliente = new Cliente();
        cliente.setId(idExistente);
        cliente.setRazaoSocial("Razão Social");
        cliente.setNomeFantasia("Cliente Teste");
        cliente.setCnpj("12345678000190");
        cliente.setEmailGeral("email@teste.com");
        cliente.setCidade("Cidade");
        cliente.setEstado("SC");
        cliente.setRepresentante(representante);

        clienteResponse = new ClienteResponse(
                idExistente,
                cliente.getRazaoSocial(),
                cliente.getNomeFantasia(),
                cliente.getCnpj(),
                cliente.getEnderecoCompleto(),
                cliente.getCidade(),
                cliente.getEstado(),
                cliente.getTelefoneGeral(),
                cliente.getEmailGeral(),
                cliente.getContatoDesenvolvimento(),
                cliente.getContatoCompras(),
                cliente.getCondicoesPagamento(),
                representante.getId(),
                representante.getNome()
        );

        clienteRequest = new ClienteRequest(
                cliente.getRazaoSocial(),
                cliente.getNomeFantasia(),
                cliente.getCnpj(),
                "Endereço",
                cliente.getCidade(),
                cliente.getEstado(),
                "4799999999",
                cliente.getEmailGeral(),
                "Contato Dev",
                "Contato Compras",
                "30 dias"
        );
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE CONSULTA
    // -------------------------------------------------------------

    @Test
    public void findAllDoRepresentanteDeveBuscarSoACarteiraDele() {
        // ARRANGE
        Pageable pageable = PageRequest.of(0, 20);
        Mockito.when(repository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(cliente), pageable, 1));
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        Page<ClienteResponse> result = service.findAll(new ClienteFiltro(null, null), pageable);

        // ASSERT
        Assertions.assertFalse(result.isEmpty());
        Assertions.assertEquals(1, result.getContent().size());
        Assertions.assertEquals(idExistente, result.getContent().get(0).id());
        Mockito.verify(usuarioLogado).get(); // a carteira entrou na consulta (o filtro real é testado em BuscaNasListagensTest)
    }

    @Test
    public void findAllDoAdminDeveBuscarTodos() {
        // ARRANGE
        Mockito.when(usuarioLogado.isAdmin()).thenReturn(true);
        Pageable pageable = PageRequest.of(0, 20);
        Mockito.when(repository.findAll(any(Specification.class), eq(pageable))).thenReturn(new PageImpl<>(List.of(cliente), pageable, 1));
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        Page<ClienteResponse> result = service.findAll(new ClienteFiltro(null, null), pageable);

        // ASSERT
        Assertions.assertEquals(1, result.getContent().size());
        Mockito.verify(usuarioLogado, Mockito.never()).get(); // sem carteira para o ADMIN
    }

    @Test
    public void findByIdDeveRetornarClienteQuandoIdExistir() {
        // ARRANGE
        Mockito.when(repository.findByIdAndRepresentante(idExistente, representante)).thenReturn(Optional.of(cliente));
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        ClienteResponse result = service.findById(idExistente);

        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
    }

    @Test
    public void findByIdDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        // ARRANGE
        Mockito.when(repository.findByIdAndRepresentante(idInexistente, representante)).thenReturn(Optional.empty());

        // ACT & ASSERT
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.findById(idInexistente));
    }

    @Test
    public void findByIdDoAdminDeveBuscarSemFiltrarPorRepresentante() {
        // ARRANGE
        Mockito.when(usuarioLogado.isAdmin()).thenReturn(true);
        Mockito.when(repository.findById(idExistente)).thenReturn(Optional.of(cliente));
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        ClienteResponse result = service.findById(idExistente);

        // ASSERT
        Assertions.assertEquals(idExistente, result.id());
        Mockito.verify(repository, Mockito.never()).findByIdAndRepresentante(any(), any());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE INSERÇÃO
    // -------------------------------------------------------------

    @Test
    public void insertDeveSalvarEGerarIdNull() {
        // ARRANGE
        Mockito.when(mapper.requestToCliente(any())).thenReturn(new Cliente());
        Mockito.when(repository.save(any())).thenReturn(cliente);
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        ClienteResponse result = service.insert(clienteRequest);

        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
        Mockito.verify(repository, Mockito.times(1)).save(any());
    }

    @Test
    public void insertDeveDefinirQuemEstaLogadoComoRepresentante() {
        // ARRANGE
        Mockito.when(mapper.requestToCliente(any())).thenReturn(new Cliente());
        Mockito.when(repository.save(any())).thenReturn(cliente);
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);
        ArgumentCaptor<Cliente> salvo = ArgumentCaptor.forClass(Cliente.class);

        // ACT
        service.insert(clienteRequest);

        // ASSERT
        Mockito.verify(repository).save(salvo.capture());
        Assertions.assertEquals(representante, salvo.getValue().getRepresentante());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE EXCLUSÃO
    // -------------------------------------------------------------

    @Test
    public void deleteDeveNaoFazerNadaQuandoIdExistir() {
        // ARRANGE
        Mockito.when(repository.existsById(idExistente)).thenReturn(true);
        Mockito.doNothing().when(repository).deleteById(idExistente);

        // ACT & ASSERT
        Assertions.assertDoesNotThrow(() -> service.delete(idExistente));

        Mockito.verify(repository, Mockito.times(1)).deleteById(idExistente);
    }

    @Test
    public void deleteDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        // ARRANGE
        Mockito.when(repository.existsById(idInexistente)).thenReturn(false);

        // ACT & ASSERT
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.delete(idInexistente));
    }

    @Test
    public void deleteDeveLancarDatabaseExceptionQuandoHouverViolacaoDeIntegridade() {
        // ARRANGE
        Mockito.when(repository.existsById(idExistente)).thenReturn(true);
        Mockito.doThrow(DataIntegrityViolationException.class).when(repository).deleteById(idExistente);

        // ACT & ASSERT
        Assertions.assertThrows(DatabaseException.class, () -> service.delete(idExistente));
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE ATUALIZAÇÃO
    // -------------------------------------------------------------

    @Test
    public void updateDeveRetornarClienteQuandoIdExistir() {
        // ARRANGE
        Mockito.when(repository.findByIdAndRepresentante(idExistente, representante)).thenReturn(Optional.of(cliente));
        Mockito.when(repository.save(any())).thenReturn(cliente);
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        ClienteResponse result = service.update(idExistente, clienteRequest);

        // ASSERT
        Assertions.assertNotNull(result);
        Assertions.assertEquals(idExistente, result.id());
        Mockito.verify(repository).save(cliente);
    }

    @Test
    public void updateDeveLancarResourceNotFoundExceptionQuandoIdNaoExistir() {
        // ARRANGE
        Mockito.when(repository.findByIdAndRepresentante(idInexistente, representante)).thenReturn(Optional.empty());

        // ACT & ASSERT
        Assertions.assertThrows(ResourceNotFoundException.class, () -> service.update(idInexistente, clienteRequest));
        Mockito.verify(repository, Mockito.never()).save(any());
    }

    // -------------------------------------------------------------
    // CENÁRIOS DE TRANSFERÊNCIA (o endpoint é só ADMIN)
    // -------------------------------------------------------------

    @Test
    public void transferirDeveTrocarORepresentanteDoCliente() {
        // ARRANGE
        Mockito.when(usuarioLogado.isAdmin()).thenReturn(true);
        Usuario novoRepresentante = new Usuario(20L, "Outro", "outro@teste.com", "senha", RoleUsuario.ROLE_REPRESENTANTE);
        Mockito.when(repository.findById(idExistente)).thenReturn(Optional.of(cliente));
        Mockito.when(usuarioRepository.findById(20L)).thenReturn(Optional.of(novoRepresentante));
        Mockito.when(repository.save(cliente)).thenReturn(cliente);
        Mockito.when(mapper.clienteToClienteResponse(cliente)).thenReturn(clienteResponse);

        // ACT
        service.transferir(idExistente, new TransferenciaClienteRequest(20L));

        // ASSERT
        Assertions.assertEquals(novoRepresentante, cliente.getRepresentante());
        Mockito.verify(repository).save(cliente);
    }

    @Test
    public void transferirDeveLancarResourceNotFoundExceptionQuandoUsuarioNaoExistir() {
        // ARRANGE
        Mockito.when(usuarioLogado.isAdmin()).thenReturn(true);
        Mockito.when(repository.findById(idExistente)).thenReturn(Optional.of(cliente));
        Mockito.when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        // ACT & ASSERT
        Assertions.assertThrows(ResourceNotFoundException.class,
                () -> service.transferir(idExistente, new TransferenciaClienteRequest(99L)));
        Assertions.assertEquals(representante, cliente.getRepresentante());
        Mockito.verify(repository, Mockito.never()).save(any());
    }
}
