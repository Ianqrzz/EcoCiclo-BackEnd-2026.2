package br.com.ifba.ecociclo.modulos.usuario.model;

import br.com.ifba.ecociclo.infraestructure.model.PersistenceEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Código de 6 dígitos enviado por e-mail para recuperar a senha.
 * Só o hash do código é guardado, nunca o código em texto puro.
 */
@Entity
@Table(name = "tb_tokens_recuperacao_senha")
@Getter
@Setter
@NoArgsConstructor
public class TokenRecuperacaoSenha extends PersistenceEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String codigoHash;

    @Column(nullable = false)
    private Instant criadoEm;

    @Column(nullable = false)
    private Instant expiraEm;

    /** Preenchido quando o código é usado, invalidado por um novo pedido ou esgota as tentativas. */
    private Instant usadoEm;

    private int tentativas;

    public boolean isAtivo() {
        return usadoEm == null;
    }
}
