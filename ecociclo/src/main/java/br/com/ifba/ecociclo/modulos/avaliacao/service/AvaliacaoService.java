package br.com.ifba.ecociclo.modulos.avaliacao.service;

import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.avaliacao.dto.request.AvaliacaoRequestDTO;
import br.com.ifba.ecociclo.modulos.avaliacao.dto.response.AvaliacaoResponseDTO;
import br.com.ifba.ecociclo.modulos.avaliacao.model.Avaliacao;
import br.com.ifba.ecociclo.modulos.avaliacao.repository.AvaliacaoRepository;
import br.com.ifba.ecociclo.infraestructure.exception.ConflitoException;
import br.com.ifba.ecociclo.infraestructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioException;
import br.com.ifba.ecociclo.infraestructure.security.SecurityActor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.time.Clock;

@Service
@RequiredArgsConstructor
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final AgendamentoRepository agendamentoRepository;
    private final Clock clock;

    @Transactional
    public AvaliacaoResponseDTO salvar(AvaliacaoRequestDTO dto) {
        validarNota(dto.nota());

        Agendamento agendamento = buscarAgendamento(dto.agendamentoId());
        exigirDonoOuAdmin(agendamento);
        validarAgendamentoComColetor(agendamento);

        if (avaliacaoRepository.existsByAgendamento_Id(dto.agendamentoId())) {
            throw new ConflitoException("Já existe uma avaliação para este agendamento.");
        }

        Avaliacao avaliacao = Avaliacao.builder()
                .nota(dto.nota())
                .comentario(dto.comentario())
                .data(LocalDateTime.now(clock))
                .agendamento(agendamento)
                .build();

        return toResponse(avaliacaoRepository.save(avaliacao));
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoResponseDTO> listarTodas() {
        SecurityActor.requireAdmin();
        return avaliacaoRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AvaliacaoResponseDTO buscarPorId(UUID id) {
        Avaliacao avaliacao = buscarEntidadePorId(id);
        exigirParticipanteOuAdmin(avaliacao);
        return toResponse(avaliacao);
    }

    @Transactional
    public AvaliacaoResponseDTO atualizar(UUID id, AvaliacaoRequestDTO dto) {
        Avaliacao avaliacao = buscarEntidadePorId(id);
        exigirDonoOuAdmin(avaliacao.getAgendamento());

        if (dto.nota() != null) {
            validarNota(dto.nota());
            avaliacao.setNota(dto.nota());
        }
        if (dto.comentario() != null) {
            avaliacao.setComentario(dto.comentario());
        }
        if (dto.agendamentoId() != null && !dto.agendamentoId().equals(avaliacao.getAgendamento().getId())) {
            Agendamento agendamento = buscarAgendamento(dto.agendamentoId());
            exigirDonoOuAdmin(agendamento);
            validarAgendamentoComColetor(agendamento);
            if (avaliacaoRepository.existsByAgendamento_Id(dto.agendamentoId())) {
                throw new ConflitoException("Já existe uma avaliação para este agendamento.");
            }
            avaliacao.setAgendamento(agendamento);
        }

        return toResponse(avaliacaoRepository.save(avaliacao));
    }

    @Transactional
    public void deletar(UUID id) {
        Avaliacao avaliacao = buscarEntidadePorId(id);
        exigirDonoOuAdmin(avaliacao.getAgendamento());
        avaliacaoRepository.delete(avaliacao);
    }

    /** Só o doador do agendamento (autor da avaliação) ou o administrador. */
    private void exigirDonoOuAdmin(Agendamento agendamento) {
        SecurityActor.requireSelfOrAdmin(idDoDoador(agendamento));
    }

    /** O doador, o coletor do agendamento ou o administrador. */
    private void exigirParticipanteOuAdmin(Avaliacao avaliacao) {
        Agendamento agendamento = avaliacao.getAgendamento();
        UUID coletorId = agendamento != null && agendamento.getColetor() != null
                ? agendamento.getColetor().getId() : null;
        SecurityActor.requireParticipantOrAdmin(idDoDoador(agendamento), coletorId);
    }

    private UUID idDoDoador(Agendamento agendamento) {
        return agendamento != null && agendamento.getDoador() != null ? agendamento.getDoador().getId() : null;
    }

    private Avaliacao buscarEntidadePorId(UUID id) {
        return avaliacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Avaliação não encontrada."));
    }

    private Agendamento buscarAgendamento(UUID agendamentoId) {
        if (agendamentoId == null) {
            throw new RegraNegocioException("Agendamento não informado.");
        }
        return agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado."));
    }

    private void validarAgendamentoComColetor(Agendamento agendamento) {
        if (agendamento.getDoador() == null) {
            throw new RegraNegocioException("O agendamento não possui doador vinculado.");
        }
        if (agendamento.getColetor() == null) {
            throw new RegraNegocioException("Só é possível avaliar um coletor após o agendamento ter um coletor vinculado.");
        }
    }

    private void validarNota(Integer nota) {
        if (nota == null || nota < 1 || nota > 5) {
            throw new RegraNegocioException("A nota deve estar entre 1 e 5.");
        }
    }

    private AvaliacaoResponseDTO toResponse(Avaliacao avaliacao) {
        var agendamento = avaliacao.getAgendamento();
        return AvaliacaoResponseDTO.builder()
                .id(avaliacao.getId())
                .nota(avaliacao.getNota())
                .comentario(avaliacao.getComentario())
                .data(avaliacao.getData())
                .agendamentoId(agendamento != null ? agendamento.getId() : null)
                .doadorId(agendamento != null && agendamento.getDoador() != null ? agendamento.getDoador().getId() : null)
                .coletorId(agendamento != null && agendamento.getColetor() != null ? agendamento.getColetor().getId() : null)
                .build();
    }
}
