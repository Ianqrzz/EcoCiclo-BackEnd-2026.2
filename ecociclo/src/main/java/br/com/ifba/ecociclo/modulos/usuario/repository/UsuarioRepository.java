package br.com.ifba.ecociclo.modulos.usuario.repository;

import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    UserDetails findByEmail(String subject);

    boolean existsByTelefone(String telefone);

    boolean existsByTelefoneAndIdNot(String telefone, UUID id);
}
