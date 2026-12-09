package br.com.ifba.ecociclo.modulos.agendamento;

import br.com.ifba.ecociclo.modulos.agendamento.dto.response.AgendamentoResponseDTO;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.agendamento.service.AgendamentoService;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doacao.model.Doacao;
import br.com.ifba.ecociclo.modulos.doacao.repository.DoacaoRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import br.com.ifba.ecociclo.modulos.endereco.repository.EnderecoRepository;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GET /api/agendamentos/pendentes: o coletor precisa ver as coletas pendentes para poder aceitá-las.
 * Antes da correção, listarPendentes() exigia o id do próprio coletor e devolvia 403 para todo COLETOR.
 */
class AgendamentoPendentesTest {

    private AgendamentoRepository agendamentos;
    private AgendamentoService service;
    private Agendamento pendente;

    @BeforeEach
    void setUp() {
        agendamentos = mock(AgendamentoRepository.class);
        service = new AgendamentoService(agendamentos, mock(DoadorRepository.class), mock(EnderecoRepository.class),
                mock(DoacaoRepository.class), mock(ColetorRepository.class), Clock.systemDefaultZone());

        pendente = Agendamento.builder()
                .status(StatusAgendamento.PENDENTE)
                .doador(Doador.builder().nome("Ana").build())
                .endereco(Endereco.builder().logradouro("Rua do Comércio").cidade("Irecê").build())
                .doacao(Doacao.builder().nome("Garrafas PET").quantidade(20).peso(3.5f).build())
                .build();
        when(agendamentos.findByStatus(StatusAgendamento.PENDENTE)).thenReturn(List.of(pendente));
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void coletorVeAsColetasPendentesQueNaoRecusou() {
        UUID coletorId = autenticarComo(TipoPerfil.COLETOR);
        when(agendamentos.findNaoRecusadosPeloColetor(StatusAgendamento.PENDENTE, coletorId)).thenReturn(List.of(pendente));

        List<AgendamentoResponseDTO> lista = service.listarPendentes();

        assertEquals(1, lista.size());
        assertEquals(StatusAgendamento.PENDENTE, lista.get(0).status());
        verify(agendamentos, never()).findByStatus(StatusAgendamento.PENDENTE);
    }

    @Test
    void administradorVeAsColetasPendentes() {
        autenticarComo(TipoPerfil.ADMINISTRADOR);

        assertEquals(1, service.listarPendentes().size());
    }

    @Test
    void doadorNaoVeColetasPendentesDeOutrasPessoas() {
        autenticarComo(TipoPerfil.DOADOR);

        assertThrows(AccessDeniedException.class, service::listarPendentes);
        verify(agendamentos, never()).findByStatus(StatusAgendamento.PENDENTE);
    }

    private UUID autenticarComo(TipoPerfil perfil) {
        UUID id = UUID.randomUUID();
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(id);
        when(usuario.getPerfil()).thenReturn(perfil);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(usuario, "token"));
        return id;
    }
}
