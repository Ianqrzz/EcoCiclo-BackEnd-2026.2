package br.com.ifba.ecociclo.modulos.agendamento.repository;

import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface AgendamentoRepository extends JpaRepository<Agendamento, UUID> {

    List<Agendamento> findByColetor_Id(UUID coletorId);

    List<Agendamento> findByStatus(StatusAgendamento status);

    /** Agendamentos com o status informado que o coletor ainda não recusou. */
    @Query("select a from Agendamento a where a.status = :status and not exists ("
            + "select r.id from RecusaAgendamento r where r.agendamento = a and r.coletor.id = :coletorId)")
    List<Agendamento> findNaoRecusadosPeloColetor(@Param("status") StatusAgendamento status,
                                                  @Param("coletorId") UUID coletorId);

    List<Agendamento> findByStatusAndColetor_Id(StatusAgendamento status, UUID coletorId);

    // Encontra o agendamento ligado à doação.
    java.util.Optional<Agendamento> findByDoacao_Id(UUID doacaoId);

    boolean existsByEndereco_Id(UUID enderecoId);

    long countByColetor_IdAndStatus(UUID coletorId, StatusAgendamento status);

    /** Usuário participa (como doador ou coletor) de algum agendamento com um dos status informados. */
    @Query("select count(a) > 0 from Agendamento a left join a.doador d left join a.coletor c "
            + "where (d.id = :usuarioId or c.id = :usuarioId) and a.status in :status")
    boolean existeVinculoComStatus(@Param("usuarioId") UUID usuarioId,
                                   @Param("status") Collection<StatusAgendamento> status);

    /** Usuário participa (como doador ou coletor) de algum agendamento. */
    @Query("select count(a) > 0 from Agendamento a left join a.doador d left join a.coletor c "
            + "where d.id = :usuarioId or c.id = :usuarioId")
    boolean existeVinculo(@Param("usuarioId") UUID usuarioId);
}
