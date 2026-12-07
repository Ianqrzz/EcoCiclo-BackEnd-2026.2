package br.com.ifba.ecociclo.modulos.agendamento;

import br.com.ifba.ecociclo.infraestructure.exception.ConflitoException;
import br.com.ifba.ecociclo.infraestructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.RecusaAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.agendamento.repository.RecusaAgendamentoRepository;
import br.com.ifba.ecociclo.modulos.agendamento.service.RecusaColetaService;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * PUT /api/agendamentos/{id}/recusar (#46): o coletor recusa uma coleta pendente.
 * A recusa é registrada só para ele; o agendamento continua PENDENTE para os outros coletores.
 */
class RecusaColetaServiceTest {

    private AgendamentoRepository agendamentos;
    private ColetorRepository coletores;
    private RecusaAgendamentoRepository recusas;
    private RecusaColetaService service;

    private UUID agendamentoId;
    private UUID coletorId;
    private Agendamento pendente;
    private Coletor coletor;

    @BeforeEach
    void setUp() {
        agendamentos = mock(AgendamentoRepository.class);
        coletores = mock(ColetorRepository.class);
        recusas = mock(RecusaAgendamentoRepository.class);
        service = new RecusaColetaService(agendamentos, coletores, recusas);

        agendamentoId = UUID.randomUUID();
        coletorId = UUID.randomUUID();
        pendente = Agendamento.builder().id(agendamentoId).status(StatusAgendamento.PENDENTE).build();
        coletor = Coletor.builder().id(coletorId).nome("Carlos").build();

        when(agendamentos.findById(agendamentoId)).thenReturn(Optional.of(pendente));
        when(coletores.findById(coletorId)).thenReturn(Optional.of(coletor));
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void coletorRecusaColetaPendenteEARecusaFicaRegistrada() {
        autenticarComo(coletorId, TipoPerfil.COLETOR);

        service.recusarColeta(agendamentoId, coletorId);

        ArgumentCaptor<RecusaAgendamento> salva = ArgumentCaptor.forClass(RecusaAgendamento.class);
        verify(recusas).save(salva.capture());
        assertSame(pendente, salva.getValue().getAgendamento());
        assertSame(coletor, salva.getValue().getColetor());
        assertNotNull(salva.getValue().getRecusadoEm());
        // A coleta continua disponível para os outros coletores.
        assertEquals(StatusAgendamento.PENDENTE, pendente.getStatus());
        verify(agendamentos, never()).save(any());
    }

    @Test
    void recusarDuasVezesNaoGeraErroNemDuplicaARecusa() {
        autenticarComo(coletorId, TipoPerfil.COLETOR);
        when(recusas.existsByAgendamento_IdAndColetor_Id(agendamentoId, coletorId)).thenReturn(true);

        assertDoesNotThrow(() -> service.recusarColeta(agendamentoId, coletorId));
        verify(recusas, never()).save(any());
    }

    @Test
    void recusarColetaJaConfirmadaDa409() {
        autenticarComo(coletorId, TipoPerfil.COLETOR);
        pendente.setStatus(StatusAgendamento.CONFIRMADO);

        assertThrows(ConflitoException.class, () -> service.recusarColeta(agendamentoId, coletorId));
        verify(recusas, never()).save(any());
    }

    @Test
    void coletorNaoRecusaEmNomeDeOutroColetor() {
        autenticarComo(UUID.randomUUID(), TipoPerfil.COLETOR);

        assertThrows(AccessDeniedException.class, () -> service.recusarColeta(agendamentoId, coletorId));
        verify(recusas, never()).save(any());
    }

    @Test
    void agendamentoInexistenteDa404() {
        autenticarComo(coletorId, TipoPerfil.COLETOR);
        UUID inexistente = UUID.randomUUID();
        when(agendamentos.findById(inexistente)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.recusarColeta(inexistente, coletorId));
    }

    @Test
    void coletorInexistenteDa404() {
        autenticarComo(UUID.randomUUID(), TipoPerfil.ADMINISTRADOR);
        when(coletores.findById(coletorId)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.recusarColeta(agendamentoId, coletorId));
        verify(recusas, never()).save(any());
    }

    private void autenticarComo(UUID id, TipoPerfil perfil) {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(id);
        when(usuario.getPerfil()).thenReturn(perfil);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(usuario, "token"));
    }
}
