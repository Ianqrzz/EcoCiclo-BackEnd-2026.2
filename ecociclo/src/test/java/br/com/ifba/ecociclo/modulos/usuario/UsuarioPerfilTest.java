package br.com.ifba.ecociclo.modulos.usuario;

import br.com.ifba.ecociclo.modulos.administrador.repository.AdministradorRepository;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.avaliacao.repository.AvaliacaoRepository;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.modulos.resgate.repository.ResgateRepository;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import br.com.ifba.ecociclo.modulos.usuario.service.UsuarioService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioPerfilTest {

    private final UUID id = UUID.randomUUID();
    private UsuarioRepository usuarios;
    private AgendamentoRepository agendamentos;
    private AvaliacaoRepository avaliacoes;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        usuarios = mock(UsuarioRepository.class);
        agendamentos = mock(AgendamentoRepository.class);
        avaliacoes = mock(AvaliacaoRepository.class);
        service = new UsuarioService(mock(DoadorRepository.class), mock(ColetorRepository.class),
                mock(AdministradorRepository.class), usuarios, mock(BCryptPasswordEncoder.class),
                agendamentos, mock(ResgateRepository.class), avaliacoes);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void autenticar(Usuario usuario) {
        when(usuarios.findById(id)).thenReturn(Optional.of(usuario));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(usuario, "t"));
    }

    @Test
    void coletorRecebeDataCriacaoEEstatisticas() {
        Instant criacao = Instant.parse("2026-03-10T12:00:00Z");
        autenticar(Coletor.builder().id(id).nome("Caio").perfil(TipoPerfil.COLETOR).dataCriacao(criacao).build());
        when(avaliacoes.mediaNotasDoColetor(id)).thenReturn(4.5);
        when(avaliacoes.countByAgendamento_Coletor_Id(id)).thenReturn(2L);
        when(agendamentos.countByColetor_IdAndStatus(id, StatusAgendamento.CONCLUIDO)).thenReturn(7L);

        var perfil = service.buscarPerfil(id);

        assertEquals(criacao, perfil.getDataCriacao());
        assertEquals(4.5, perfil.getAvaliacaoMedia());
        assertEquals(2L, perfil.getTotalAvaliacoes());
        assertEquals(7L, perfil.getTotalColetasConcluidas());
    }

    @Test
    void doadorNaoRecebeEstatisticasDeColetor() {
        autenticar(Doador.builder().id(id).nome("Ana").perfil(TipoPerfil.DOADOR).build());

        var perfil = service.buscarPerfil(id);

        assertNull(perfil.getDataCriacao());
        assertNull(perfil.getAvaliacaoMedia());
        assertNull(perfil.getTotalAvaliacoes());
        assertNull(perfil.getTotalColetasConcluidas());
        verifyNoInteractions(avaliacoes);
    }
}
