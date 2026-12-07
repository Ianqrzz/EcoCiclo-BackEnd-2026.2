package br.com.ifba.ecociclo.modulos.agendamento.service;

import br.com.ifba.ecociclo.infraestructure.exception.ConflitoException;
import br.com.ifba.ecociclo.infraestructure.exception.RecursoNaoEncontradoException;
import br.com.ifba.ecociclo.infraestructure.security.SecurityActor;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.RecusaAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.agendamento.repository.RecusaAgendamentoRepository;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Coletor recusa uma coleta pendente: ela some de GET /pendentes só para ele
 * e continua disponível para os demais coletores. O status do agendamento não muda.
 */
@Service
@RequiredArgsConstructor
public class RecusaColetaService {

    private final AgendamentoRepository agendamentoRepository;
    private final ColetorRepository coletorRepository;
    private final RecusaAgendamentoRepository recusaRepository;

    @Transactional
    public void recusarColeta(UUID agendamentoId, UUID coletorId) {
        // O coletor só pode recusar em nome próprio.
        SecurityActor.requireSelfOrAdmin(coletorId);

        Agendamento agendamento = agendamentoRepository.findById(agendamentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Agendamento não encontrado"));
        if (agendamento.getStatus() != StatusAgendamento.PENDENTE) {
            throw new ConflitoException("Só é possível recusar agendamentos pendentes");
        }

        // Recusar de novo não muda nada.
        if (recusaRepository.existsByAgendamento_IdAndColetor_Id(agendamentoId, coletorId)) {
            return;
        }

        Coletor coletor = coletorRepository.findById(coletorId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Coletor não encontrado"));
        recusaRepository.save(new RecusaAgendamento(agendamento, coletor, Instant.now()));
    }
}
