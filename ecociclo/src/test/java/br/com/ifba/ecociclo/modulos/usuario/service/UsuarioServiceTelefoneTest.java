package br.com.ifba.ecociclo.modulos.usuario.service;

import br.com.ifba.ecociclo.infraestructure.exception.ConflitoException;
import br.com.ifba.ecociclo.modulos.administrador.repository.AdministradorRepository;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.CadastroRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.UsuarioUpdateRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UsuarioServiceTelefoneTest {

    private final UUID id = UUID.randomUUID();

    private DoadorRepository doadorRepository;
    private UsuarioRepository usuarioRepository;
    private UsuarioService service;
    private Doador logado;

    @BeforeEach
    void setUp() {
        doadorRepository = mock(DoadorRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        service = new UsuarioService(doadorRepository, mock(ColetorRepository.class),
                mock(AdministradorRepository.class), usuarioRepository, mock(BCryptPasswordEncoder.class));

        logado = Doador.builder().id(id).nome("Maria").telefone("74999990000").email("m@b.com").perfil(TipoPerfil.DOADOR).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(logado, null, logado.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private CadastroRequestDTO cadastro(String telefone) {
        return new CadastroRequestDTO("Maria", "12345678900", telefone, "m@b.com", "senha1234", TipoPerfil.DOADOR, null);
    }

    @Test
    void cadastroRecusaTelefoneJaCadastrado() {
        when(usuarioRepository.existsByTelefone("74999990000")).thenReturn(true);

        assertThatThrownBy(() -> service.salvar(cadastro("(74) 99999-0000")))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Este telefone já está em uso por outra conta.")
                .extracting("codigo").isEqualTo("TELEFONE_DUPLICADO");
        verify(doadorRepository, never()).save(any());
    }

    @Test
    void cadastroSalvaTelefoneSomenteComDigitos() {
        when(doadorRepository.save(any(Doador.class))).thenAnswer(inv -> inv.getArgument(0));

        service.salvar(cadastro("(74) 99999-0000"));

        ArgumentCaptor<Doador> salvo = ArgumentCaptor.forClass(Doador.class);
        verify(doadorRepository).save(salvo.capture());
        assertThat(salvo.getValue().getTelefone()).isEqualTo("74999990000");
    }

    @Test
    void edicaoRecusaTelefoneDeOutraConta() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(logado));
        when(usuarioRepository.existsByTelefoneAndIdNot("74988881111", id)).thenReturn(true);

        assertThatThrownBy(() -> service.atualizar(id, new UsuarioUpdateRequestDTO(null, "74 98888-1111")))
                .isInstanceOf(ConflitoException.class)
                .extracting("codigo").isEqualTo("TELEFONE_DUPLICADO");
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void edicaoPermiteManterOProprioTelefone() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(logado));
        when(usuarioRepository.existsByTelefoneAndIdNot("74999990000", id)).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        var resposta = service.atualizar(id, new UsuarioUpdateRequestDTO("Maria Souza", "74999990000"));

        assertThat(resposta.getTelefone()).isEqualTo("74999990000");
        assertThat(resposta.getNome()).isEqualTo("Maria Souza");
    }
}
