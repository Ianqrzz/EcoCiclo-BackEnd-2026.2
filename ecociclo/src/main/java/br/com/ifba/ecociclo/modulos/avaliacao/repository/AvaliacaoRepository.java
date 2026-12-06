package br.com.ifba.ecociclo.modulos.avaliacao.repository;

import br.com.ifba.ecociclo.modulos.avaliacao.model.Avaliacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AvaliacaoRepository extends JpaRepository<Avaliacao, UUID> {
    boolean existsByAgendamento_Id(UUID agendamentoId);

    long countByAgendamento_Coletor_Id(UUID coletorId);

    @Query("select avg(a.nota) from Avaliacao a where a.agendamento.coletor.id = :coletorId")
    Double mediaNotasDoColetor(@Param("coletorId") UUID coletorId);
}
