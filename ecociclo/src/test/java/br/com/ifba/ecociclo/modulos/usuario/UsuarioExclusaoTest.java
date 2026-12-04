package br.com.ifba.ecociclo.modulos.usuario;

import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioException;
import br.com.ifba.ecociclo.modulos.administrador.repository.AdministradorRepository;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.avaliacao.repository.AvaliacaoRepository;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import br.com.ifba.ecociclo.modulos.resgate.repository.ResgateRepository;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import br.com.ifba.ecociclo.modulos.usuario.service.UsuarioService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class UsuarioExclusaoTest {

    private final UUID id = UUID.randomUUID();
    private UsuarioRepository usuarios;
    private AgendamentoRepository agendamentos;
    private ResgateRepository resgates;
    private UsuarioService service;
    private Doador usuario;
    private Doador ator;

    @BeforeEach
    void setUp() {
        usuarios = mock(UsuarioRepository.class);
        agendamentos = mock(AgendamentoRepository.class);
        resgates = mock(ResgateRepository.class);
        BCryptPasswordEncoder encoder = mock(BCryptPasswordEncoder.class);
        when(encoder.encode(any())).thenReturn("hash-aleatorio");
        service = new UsuarioService(mock(DoadorRepository.class), mock(ColetorRepository.class),
                mock(AdministradorRepository.class), usuarios, encoder, agendamentos, resgates,
                mock(AvaliacaoRepository.class));

        usuario = Doador.builder().id(id).nome("Ana").cpf("12345678900").telefone("74999990000")
                .email("ana@x.com").senha("x").perfil(TipoPerfil.DOADOR).build();
        when(usuarios.findById(id)).thenReturn(Optional.of(usuario));

        ator = mock(Doador.class);
        when(ator.getId()).thenReturn(id);
        when(ator.getPerfil()).thenReturn(TipoPerfil.DOADOR);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ator, "t"));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bloqueiaExclusaoComColetasEmAberto() {
        when(agendamentos.existeVinculoComStatus(eq(id), anyCollection())).thenReturn(true);

        var ex = assertThrows(RegraNegocioException.class, () -> service.deletar(id));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("COLETAS_PENDENTES", ex.getErro());
        verify(usuarios, never()).delete(any());
        verify(usuarios, never()).save(any());
    }

    @Test
    void anonimizaContaComHistorico() {
        Endereco usadoEmColeta = Endereco.builder().id(UUID.randomUUID()).logradouro("Rua A").build();
        Endereco semUso = Endereco.builder().id(UUID.randomUUID()).logradouro("Rua B").build();
        usuario.adicionarEndereco(usadoEmColeta);
        usuario.adicionarEndereco(semUso);
        when(agendamentos.existeVinculo(id)).thenReturn(true);
        when(agendamentos.existsByEndereco_Id(usadoEmColeta.getId())).thenReturn(true);

        service.deletar(id);

        verify(usuarios).save(usuario);
        verify(usuarios, never()).delete(any());
        assertTrue(usuario.isExcluido());
        assertFalse(usuario.isEnabled());
        assertEquals("Usuário excluído", usuario.getNome());
        assertEquals("excluido-" + id, usuario.getCpf());
        assertEquals("excluido-" + id + "@ecociclo.invalid", usuario.getEmail());
        assertNull(usuario.getTelefone());
        assertEquals("hash-aleatorio", usuario.getSenha());
        assertEquals(List.of(usadoEmColeta), usuario.getEnderecos());
    }

    @Test
    void anonimizaDoadorComResgates() {
        when(resgates.existsByDoador_Id(id)).thenReturn(true);

        service.deletar(id);

        assertTrue(usuario.isExcluido());
        verify(usuarios, never()).delete(any());
    }

    @Test
    void removeContaSemVinculos() {
        service.deletar(id);

        verify(usuarios).delete(usuario);
        verify(usuarios, never()).save(any());
    }

    @Test
    void contaExcluidaNaoApareceNaListagem() {
        when(ator.getPerfil()).thenReturn(TipoPerfil.ADMINISTRADOR);
        Doador excluido = Doador.builder().id(UUID.randomUUID()).nome("X").perfil(TipoPerfil.DOADOR)
                .dataExclusao(java.time.Instant.now()).build();
        when(usuarios.findAll()).thenReturn(List.<Usuario>of(usuario, excluido));

        var lista = service.listarTodos();

        assertEquals(1, lista.size());
        assertEquals(id, lista.get(0).getId());
    }
}
