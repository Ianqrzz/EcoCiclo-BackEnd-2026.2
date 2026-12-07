package br.com.ifba.ecociclo.modulos.agendamento.model;

import br.com.ifba.ecociclo.infraestructure.model.PersistenceEntity;
import br.com.ifba.ecociclo.modulos.coletor.model.Coletor;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Registro de que um coletor recusou uma coleta pendente.
 * A coleta continua PENDENTE para os demais coletores; só deixa de aparecer para quem recusou.
 */
@Entity
@Table(name = "tb_recusas_agendamento",
        uniqueConstraints = @UniqueConstraint(name = "uk_recusa_agendamento_coletor",
                columnNames = {"agendamento_id", "coletor_id"}))
@Getter
@Setter
@NoArgsConstructor
public class RecusaAgendamento extends PersistenceEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agendamento_id", nullable = false)
    private Agendamento agendamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coletor_id", nullable = false)
    private Coletor coletor;

    @Column(nullable = false)
    private Instant recusadoEm;

    public RecusaAgendamento(Agendamento agendamento, Coletor coletor, Instant recusadoEm) {
        this.agendamento = agendamento;
        this.coletor = coletor;
        this.recusadoEm = recusadoEm;
    }
}
