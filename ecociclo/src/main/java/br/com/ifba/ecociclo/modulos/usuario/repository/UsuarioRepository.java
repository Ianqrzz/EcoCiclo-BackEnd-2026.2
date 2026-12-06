package br.com.ifba.ecociclo.modulos.usuario.repository;

import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    UserDetails findByEmail(String subject);

    /** Versão que devolve a entidade (a de cima devolve UserDetails e é usada pelo login). */
    Optional<Usuario> findUsuarioByEmail(String email);

    boolean existsByTelefone(String telefone);

    boolean existsByTelefoneAndIdNot(String telefone, UUID id);
}
