package br.com.ifba.ecociclo.modulos.agendamento.service;

import br.com.ifba.ecociclo.modulos.agendamento.dto.request.AgendamentoRequestDTO;
import br.com.ifba.ecociclo.modulos.agendamento.dto.response.AgendamentoResponseDTO;
import br.com.ifba.ecociclo.modulos.agendamento.dto.response.RotaAgendamentoResponseDTO;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.infraestructure.exception.ConflitoException;
import br.com.ifba.ecociclo.infraestructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioException;
import br.com.ifba.ecociclo.infraestructure.security.SecurityActor;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import br.com.ifba.ecociclo.modulos.doacao.dto.response.DoacaoResponseDTO;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.modulos.doacao.model.Doacao;
import br.com.ifba.ecociclo.modulos.doacao.repository.DoacaoRepository;
import br.com.ifba.ecociclo.modulos.endereco.dto.response.EnderecoResponseDTO;
import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import br.com.ifba.ecociclo.modulos.endereco.repository.EnderecoRepository;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import jakarta.transaction.Transactional;
import org.springframework.security.access.AccessDeniedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.time.Clock;

@Service
@RequiredArgsConstructor
public class AgendamentoService {

    private final AgendamentoRepository agendamentoRepository;
    private final DoadorRepository doadorRepository;
    private final EnderecoRepository enderecoRepository;
    private final DoacaoRepository doacaoRepository;
    private final ColetorRepository coletorRepository;
    private final Clock clock;

    @Transactional
    public AgendamentoResponseDTO criarAgendamento(AgendamentoRequestDTO dto) {
        SecurityActor.requireSelfOrAdmin(dto.doadorId());
        // Busca Doador e Endereco
        Doador doador = doadorRepository.findById(dto.doadorId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Doador não encontrado"));
        Endereco endereco = enderecoRepository.findById(dto.enderecoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Endereço não encontrado"));
        // O endereço precisa pertencer ao doador do agendamento.
        if (endereco.getUsuario() == null || !endereco.getUsuario().getId().equals(doador.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("O endereço não pertence ao doador informado.");
        }
        // Cria a Doação embarcada
        Doacao doacao = Doacao.builder()
                .nome(dto.doacao().nome())
                .quantidade(dto.doacao().quantidade())
                .imagem(dto.doacao().imagem())
                .peso(dto.doacao().peso())
                .build();
        doacaoRepository.save(doacao);
        // Monta Agendamento
        Agendamento agendamento = Agendamento.builder()
                .doador(doador)
                .endereco(endereco)
                .doacao(doacao)
                .dataColeta(dto.dataColeta())
                .dataCriacao(LocalDateTime.now(clock))
                .observacoes(dto.observacoes())
                .status(StatusAgendamento.PENDENTE)
                .pontosGerados(0.0)
                .build();
        agendamentoRepository.save(agendamento);
        return mapToResponse(agendamento);
    }

    @Transactional
    public AgendamentoResponseDTO aceitarColeta(UUID agendamentoId, UUID coletorId) {
        SecurityActor.requireSelfOrAdmin(coletorId);
        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));
        if (agendamento.getStatus() != StatusAgendamento.PENDENTE) {
            throw new ConflitoException("Só é possível aceitar agendamentos pendentes");
        }
        Coletor coletor = coletorRepository.findById(coletorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Coletor não encontrado"));
        agendamento.setColetor(coletor);
        agendamento.setStatus(StatusAgendamento.CONFIRMADO);
        agendamentoRepository.save(agendamento);
        return mapToResponse(agendamento);
    }

    @Transactional
    public AgendamentoResponseDTO concluirColeta(UUID agendamentoId) {
        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));
        SecurityActor.requireSelfOrAdmin(agendamento.getColetor() == null ? null : agendamento.getColetor().getId());
        if (agendamento.getStatus() != StatusAgendamento.CONFIRMADO) {
            throw new ConflitoException("Agendamento deve estar CONFIRMADO para ser concluído");
        }
        // Calcula pontos
        double pontos = agendamento.getDoacao().getPeso() * 10.0;
        agendamento.setPontosGerados(pontos);
        agendamento.setStatus(StatusAgendamento.CONCLUIDO);
        // Atualiza pontuação do Doador
        Doador doador = agendamento.getDoador();
        doador.setPontuacao(doador.getPontuacao() + pontos);
        // Persiste mudanças
        doadorRepository.save(doador);
        agendamentoRepository.save(agendamento);
        return mapToResponse(agendamento);
    }

    @Transactional
    public void cancelarAgendamento(UUID agendamentoId) {
        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));
        SecurityActor.requireSelfOrAdmin(agendamento.getDoador().getId());
        agendamento.setStatus(StatusAgendamento.CANCELADO);
        agendamentoRepository.save(agendamento);
    }

    /**
     * Destino e contato do doador para o coletor ir até a coleta.
     * Só o coletor responsável pelo agendamento e o administrador podem ver: são dados pessoais do doador.
     * Agendamento ainda sem coletor (PENDENTE) não tem responsável, então o coletor recebe 403.
     */
    @Transactional
    public RotaAgendamentoResponseDTO buscarRota(UUID agendamentoId) {
        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));
        SecurityActor.requireSelfOrAdmin(agendamento.getColetor() == null ? null : agendamento.getColetor().getId());
        return RotaAgendamentoResponseDTO.de(agendamento);
    }

    @Transactional
    public List<AgendamentoResponseDTO> listarPendentes() {
        // Coletas pendentes ainda não têm coletor: qualquer coletor pode vê-las para aceitar.
        // Não passa por listarAgendamentos, que exige o id do próprio coletor e barrava todo COLETOR (403).
        Usuario atual = SecurityActor.current();
        TipoPerfil perfil = atual.getPerfil();
        if (perfil != TipoPerfil.COLETOR && perfil != TipoPerfil.ADMINISTRADOR) {
            throw new AccessDeniedException("Somente coletores e administradores podem ver coletas pendentes.");
        }
        // O coletor não vê as coletas que ele mesmo recusou (#46); o administrador vê todas.
        List<Agendamento> pendentes = perfil == TipoPerfil.COLETOR
                ? agendamentoRepository.findNaoRecusadosPeloColetor(StatusAgendamento.PENDENTE, atual.getId())
                : agendamentoRepository.findByStatus(StatusAgendamento.PENDENTE);
        return pendentes.stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<AgendamentoResponseDTO> listarPorColetor(UUID coletorId) {
        SecurityActor.requireSelfOrAdmin(coletorId);
        if (coletorId == null) {
            throw new RegraNegocioException("Coletor não informado");
        }
        return agendamentoRepository.findByColetor_Id(coletorId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public List<AgendamentoResponseDTO> listarAgendamentos(StatusAgendamento status, UUID coletorId) {
        // Apenas administradores podem consultar vários coletores.
        if (SecurityActor.current().getPerfil().name().equals("ADMINISTRADOR")) {
            // Administradores podem consultar vários coletores.
        } else {
            SecurityActor.requireSelfOrAdmin(coletorId);
            if (coletorId == null) throw new org.springframework.security.access.AccessDeniedException("Filtro de coletor obrigatório.");
        }
        List<Agendamento> agendamentos;

        if (status != null && coletorId != null) {
            agendamentos = agendamentoRepository.findByStatusAndColetor_Id(status, coletorId);
        } else if (status != null) {
            agendamentos = agendamentoRepository.findByStatus(status);
        } else if (coletorId != null) {
            agendamentos = agendamentoRepository.findByColetor_Id(coletorId);
        } else {
            agendamentos = agendamentoRepository.findAll();
        }

        return agendamentos.stream()
                .map(this::mapToResponse)
                .toList();
    }

    private AgendamentoResponseDTO mapToResponse(Agendamento agendamento) {
        Doacao doacao = agendamento.getDoacao();
        var doacaoDto = DoacaoResponseDTO.builder()
                .id(doacao.getId())
                .nome(doacao.getNome())
                .quantidade(doacao.getQuantidade())
                .imagem(doacao.getImagem())
                .peso(doacao.getPeso())
                .build();
        return new AgendamentoResponseDTO(
                agendamento.getId(),
                agendamento.getDataColeta(),
                agendamento.getDataCriacao(),
                agendamento.getObservacoes(),
                agendamento.getPontosGerados(),
                agendamento.getStatus(),
                agendamento.getDoador().getId(),
                agendamento.getColetor() != null ? agendamento.getColetor().getId() : null,
                agendamento.getEndereco().getId(),
                doacaoDto,
                EnderecoResponseDTO.de(agendamento.getEndereco())
        );
    }
}
