package br.com.ifba.ecociclo.modulos.usuario.repository;

import br.com.ifba.ecociclo.modulos.usuario.model.TokenRecuperacaoSenha;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TokenRecuperacaoSenhaRepository extends JpaRepository<TokenRecuperacaoSenha, UUID> {

    /** Códigos do usuário que ainda não foram usados nem invalidados. */
    List<TokenRecuperacaoSenha> findByUsuarioAndUsadoEmIsNull(Usuario usuario);
}
