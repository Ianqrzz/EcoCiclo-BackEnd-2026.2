package br.com.ifba.ecociclo.modulos.agendamento.repository;

import br.com.ifba.ecociclo.modulos.agendamento.model.RecusaAgendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RecusaAgendamentoRepository extends JpaRepository<RecusaAgendamento, UUID> {

    boolean existsByAgendamento_IdAndColetor_Id(UUID agendamentoId, UUID coletorId);
}
