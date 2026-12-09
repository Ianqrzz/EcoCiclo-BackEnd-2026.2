package br.com.ifba.ecociclo.infraestructure.security;

import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.associacao.dto.request.AssociacaoRequestDTO;
import br.com.ifba.ecociclo.modulos.associacao.model.Associacao;
import br.com.ifba.ecociclo.modulos.associacao.repository.AssociacaoRepository;
import br.com.ifba.ecociclo.modulos.associacao.service.AssociacaoService;
import br.com.ifba.ecociclo.modulos.avaliacao.dto.request.AvaliacaoRequestDTO;
import br.com.ifba.ecociclo.modulos.avaliacao.model.Avaliacao;
import br.com.ifba.ecociclo.modulos.avaliacao.repository.AvaliacaoRepository;
import br.com.ifba.ecociclo.modulos.avaliacao.service.AvaliacaoService;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.service.UsuarioService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Regras de acesso por perfil de associações e avaliações (issue #9). */
class AssociacaoAvaliacaoAutorizacaoTest {

    private final UUID donoId = UUID.randomUUID();
    private final UUID outroId = UUID.randomUUID();
    private final UUID coletorId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();
    private final UUID recursoId = UUID.randomUUID();

    private AssociacaoRepository associacoes;
    private ColetorRepository coletores;
    private AssociacaoService associacaoService;

    private AvaliacaoRepository avaliacoes;
    private AgendamentoRepository agendamentos;
    private AvaliacaoService avaliacaoService;

    @BeforeEach
    void montarServices() {
        associacoes = mock(AssociacaoRepository.class);
        coletores = mock(ColetorRepository.class);
        associacaoService = new AssociacaoService(associacoes, coletores, mock(UsuarioService.class));

        avaliacoes = mock(AvaliacaoRepository.class);
        agendamentos = mock(AgendamentoRepository.class);
        avaliacaoService = new AvaliacaoService(avaliacoes, agendamentos, Clock.systemDefaultZone());
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComo(TipoPerfil perfil, UUID id) {
        Usuario ator = mock(Usuario.class);
        when(ator.getId()).thenReturn(id);
        when(ator.getPerfil()).thenReturn(perfil);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(ator, "token"));
    }

    /** Agendamento do doador {@code donoId}, já com coletor vinculado. */
    private Agendamento agendamentoDoDono() {
        Doador doador = mock(Doador.class);
        when(doador.getId()).thenReturn(donoId);
        Coletor coletor = mock(Coletor.class);
        when(coletor.getId()).thenReturn(coletorId);
        Agendamento agendamento = mock(Agendamento.class);
        when(agendamento.getDoador()).thenReturn(doador);
        when(agendamento.getColetor()).thenReturn(coletor);
        return agendamento;
    }

    private Avaliacao avaliacaoDoDono() {
        Agendamento agendamento = agendamentoDoDono();
        Avaliacao avaliacao = mock(Avaliacao.class);
        when(avaliacao.getAgendamento()).thenReturn(agendamento);
        when(avaliacoes.findById(recursoId)).thenReturn(Optional.of(avaliacao));
        return avaliacao;
    }

    // ---------- Associações ----------

    private void assertAssociacoesRecusadas() {
        AssociacaoRequestDTO dto = new AssociacaoRequestDTO("Associação", "00.000.000/0001-00", null);
        assertThrows(AccessDeniedException.class, () -> associacaoService.salvar(dto));
        assertThrows(AccessDeniedException.class, () -> associacaoService.atualizar(recursoId, dto));
        assertThrows(AccessDeniedException.class, () -> associacaoService.deletar(recursoId));
        assertThrows(AccessDeniedException.class, () -> associacaoService.listarColetores());
        assertThrows(AccessDeniedException.class, () -> associacaoService.atribuirColetor(recursoId, coletorId));
        assertThrows(AccessDeniedException.class, () -> associacaoService.listarMembros(recursoId));
        verifyNoInteractions(associacoes, coletores);
    }

    @Test
    void doadorNaoGerenciaAssociacoes() {
        autenticarComo(TipoPerfil.DOADOR, donoId);
        assertAssociacoesRecusadas();
    }

    @Test
    void coletorNaoGerenciaAssociacoes() {
        autenticarComo(TipoPerfil.COLETOR, coletorId);
        assertAssociacoesRecusadas();
    }

    @Test
    void administradorGerenciaAssociacoes() {
        autenticarComo(TipoPerfil.ADMINISTRADOR, adminId);
        when(associacoes.findById(recursoId)).thenReturn(Optional.of(mock(Associacao.class)));
        when(coletores.findAll()).thenReturn(List.of());
        when(coletores.findByAssociacao_Id(recursoId)).thenReturn(List.of());

        assertTrue(associacaoService.listarColetores().isEmpty());
        assertTrue(associacaoService.listarMembros(recursoId).isEmpty());
        assertDoesNotThrow(() -> associacaoService.deletar(recursoId));
        verify(associacoes).delete(any(Associacao.class));
    }

    // ---------- Avaliações ----------

    @Test
    void doadorNaoAvaliaAgendamentoDeOutroDoador() {
        autenticarComo(TipoPerfil.DOADOR, outroId);
        Agendamento agendamento = agendamentoDoDono();
        when(agendamentos.findById(recursoId)).thenReturn(Optional.of(agendamento));

        assertThrows(AccessDeniedException.class,
                () -> avaliacaoService.salvar(new AvaliacaoRequestDTO(5, "Ótimo", recursoId)));
        verify(avaliacoes, never()).save(any(Avaliacao.class));
    }

    @Test
    void doadorAvaliaOProprioAgendamento() {
        autenticarComo(TipoPerfil.DOADOR, donoId);
        Agendamento agendamento = agendamentoDoDono();
        when(agendamentos.findById(recursoId)).thenReturn(Optional.of(agendamento));
        when(avaliacoes.existsByAgendamento_Id(recursoId)).thenReturn(false);
        when(avaliacoes.save(any(Avaliacao.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> avaliacaoService.salvar(new AvaliacaoRequestDTO(5, "Ótimo", recursoId)));
        verify(avaliacoes).save(any(Avaliacao.class));
    }

    @Test
    void somenteAdministradorListaTodasAsAvaliacoes() {
        autenticarComo(TipoPerfil.DOADOR, donoId);
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.listarTodas());
        verifyNoInteractions(avaliacoes);

        autenticarComo(TipoPerfil.ADMINISTRADOR, adminId);
        when(avaliacoes.findAll()).thenReturn(List.of());
        assertTrue(avaliacaoService.listarTodas().isEmpty());
    }

    @Test
    void doadorEColetorDoAgendamentoLeemAAvaliacao() {
        avaliacaoDoDono();

        autenticarComo(TipoPerfil.DOADOR, donoId);
        assertDoesNotThrow(() -> avaliacaoService.buscarPorId(recursoId));

        autenticarComo(TipoPerfil.COLETOR, coletorId);
        assertDoesNotThrow(() -> avaliacaoService.buscarPorId(recursoId));

        autenticarComo(TipoPerfil.ADMINISTRADOR, adminId);
        assertDoesNotThrow(() -> avaliacaoService.buscarPorId(recursoId));
    }

    @Test
    void terceirosNaoLeemAAvaliacao() {
        avaliacaoDoDono();

        autenticarComo(TipoPerfil.DOADOR, outroId);
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.buscarPorId(recursoId));

        autenticarComo(TipoPerfil.COLETOR, outroId);
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.buscarPorId(recursoId));
    }

    @Test
    void soODonoOuOAdministradorAlteramEApagamAAvaliacao() {
        Avaliacao avaliacao = avaliacaoDoDono();
        AvaliacaoRequestDTO alteracao = new AvaliacaoRequestDTO(4, null, null);

        // O coletor do agendamento pode ler, mas não alterar nem apagar.
        autenticarComo(TipoPerfil.COLETOR, coletorId);
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.atualizar(recursoId, alteracao));
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.deletar(recursoId));

        // Outro doador também não.
        autenticarComo(TipoPerfil.DOADOR, outroId);
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.atualizar(recursoId, alteracao));
        assertThrows(AccessDeniedException.class, () -> avaliacaoService.deletar(recursoId));
        verify(avaliacoes, never()).delete(any(Avaliacao.class));

        // O dono consegue.
        autenticarComo(TipoPerfil.DOADOR, donoId);
        when(avaliacoes.save(any(Avaliacao.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertDoesNotThrow(() -> avaliacaoService.atualizar(recursoId, alteracao));
        assertDoesNotThrow(() -> avaliacaoService.deletar(recursoId));
        verify(avaliacoes).delete(avaliacao);
    }

    @Test
    void naoPermiteMoverAAvaliacaoParaAgendamentoDeOutroDoador() {
        avaliacaoDoDono();
        UUID novoAgendamentoId = UUID.randomUUID();
        Doador outroDoador = mock(Doador.class);
        when(outroDoador.getId()).thenReturn(outroId);
        Agendamento deOutro = mock(Agendamento.class);
        when(deOutro.getDoador()).thenReturn(outroDoador);
        when(agendamentos.findById(novoAgendamentoId)).thenReturn(Optional.of(deOutro));

        autenticarComo(TipoPerfil.DOADOR, donoId);
        assertThrows(AccessDeniedException.class,
                () -> avaliacaoService.atualizar(recursoId, new AvaliacaoRequestDTO(null, null, novoAgendamentoId)));
        verify(avaliacoes, never()).save(any(Avaliacao.class));
    }
}
