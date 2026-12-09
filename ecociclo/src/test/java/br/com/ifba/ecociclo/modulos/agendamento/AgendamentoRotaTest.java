package br.com.ifba.ecociclo.modulos.agendamento;

import br.com.ifba.ecociclo.infraestructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.ecociclo.modulos.agendamento.dto.response.RotaAgendamentoResponseDTO;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.agendamento.service.AgendamentoService;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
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

import java.util.Optional;
import java.util.UUID;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** GET /api/agendamentos/{id}/rota: dados da tela "Visualizar Rota" do coletor. */
class AgendamentoRotaTest {

    private final UUID agendamentoId = UUID.randomUUID();
    private final UUID coletorResponsavelId = UUID.randomUUID();

    private AgendamentoRepository agendamentos;
    private AgendamentoService service;
    private Agendamento agendamento;

    @BeforeEach
    void setUp() {
        agendamentos = mock(AgendamentoRepository.class);
        service = new AgendamentoService(agendamentos, mock(DoadorRepository.class), mock(EnderecoRepository.class),
                mock(DoacaoRepository.class), mock(ColetorRepository.class), Clock.systemDefaultZone());

        agendamento = Agendamento.builder()
                .id(agendamentoId)
                .status(StatusAgendamento.CONFIRMADO)
                .coletor(Coletor.builder().id(coletorResponsavelId).build())
                .doador(Doador.builder().nome("Ana Costa").telefone("74998765432").build())
                .endereco(Endereco.builder()
                        .logradouro("Rua do Comércio").numero("789").complemento("Casa")
                        .bairro("Centro").cidade("Irecê").estado("BA").cep("44900-000")
                        .build())
                .doacao(Doacao.builder().nome("Garrafas PET").quantidade(20).peso(3.5f).build())
                .build();
        when(agendamentos.findById(agendamentoId)).thenReturn(Optional.of(agendamento));
    }

    @AfterEach
    void limparAutenticacao() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void coletorResponsavelRecebeDestinoEContato() {
        autenticarComo(coletorResponsavelId, TipoPerfil.COLETOR);

        RotaAgendamentoResponseDTO rota = service.buscarRota(agendamentoId);

        assertEquals(agendamentoId, rota.agendamentoId());
        assertEquals(StatusAgendamento.CONFIRMADO, rota.status());
        assertEquals(new RotaAgendamentoResponseDTO.Destino(
                "Rua do Comércio", "789", "Casa", "Centro", "Irecê", "BA", "44900-000"), rota.destino());
        assertEquals(new RotaAgendamentoResponseDTO.Contato("Ana Costa", "74998765432"), rota.contato());
    }

    @Test
    void administradorTambemVeARota() {
        autenticarComo(UUID.randomUUID(), TipoPerfil.ADMINISTRADOR);

        assertEquals(agendamentoId, service.buscarRota(agendamentoId).agendamentoId());
    }

    @Test
    void outroColetorRecebe403() {
        autenticarComo(UUID.randomUUID(), TipoPerfil.COLETOR);

        assertThrows(AccessDeniedException.class, () -> service.buscarRota(agendamentoId));
    }

    @Test
    void agendamentoSemColetorRecebe403ParaColetor() {
        agendamento.setColetor(null);
        agendamento.setStatus(StatusAgendamento.PENDENTE);
        autenticarComo(coletorResponsavelId, TipoPerfil.COLETOR);

        assertThrows(AccessDeniedException.class, () -> service.buscarRota(agendamentoId));
    }

    @Test
    void doadorRecebe403() {
        autenticarComo(UUID.randomUUID(), TipoPerfil.DOADOR);

        assertThrows(AccessDeniedException.class, () -> service.buscarRota(agendamentoId));
    }

    @Test
    void agendamentoInexistenteRecebe404() {
        autenticarComo(coletorResponsavelId, TipoPerfil.COLETOR);
        UUID inexistente = UUID.randomUUID();
        when(agendamentos.findById(inexistente)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarRota(inexistente));
    }

    private void autenticarComo(UUID id, TipoPerfil perfil) {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(id);
        when(usuario.getPerfil()).thenReturn(perfil);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(usuario, "token"));
    }
}
