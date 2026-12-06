package br.com.ifba.ecociclo.modulos.usuario;

import br.com.ifba.ecociclo.infraestructure.exception.ErroResponseDTO;
import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioException;
import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioExceptionHandler;
import br.com.ifba.ecociclo.infraestructure.validation.TelefoneValidator;
import br.com.ifba.ecociclo.modulos.administrador.repository.AdministradorRepository;
import br.com.ifba.ecociclo.modulos.agendamento.repository.AgendamentoRepository;
import br.com.ifba.ecociclo.modulos.avaliacao.repository.AvaliacaoRepository;
import br.com.ifba.ecociclo.modulos.coletor.repository.ColetorRepository;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.doador.repository.DoadorRepository;
import br.com.ifba.ecociclo.modulos.resgate.repository.ResgateRepository;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.CadastroRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.dto.request.UsuarioUpdateRequestDTO;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import br.com.ifba.ecociclo.modulos.usuario.service.UsuarioService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuarioTelefoneTest {

    private final UUID id = UUID.randomUUID();
    private UsuarioRepository usuarios;
    private DoadorRepository doadores;
    private UsuarioService service;
    private Doador usuario;

    @BeforeEach
    void setUp() {
        usuarios = mock(UsuarioRepository.class);
        doadores = mock(DoadorRepository.class);
        service = new UsuarioService(doadores, mock(ColetorRepository.class),
                mock(AdministradorRepository.class), usuarios, mock(BCryptPasswordEncoder.class),
                mock(AgendamentoRepository.class), mock(ResgateRepository.class),
                mock(AvaliacaoRepository.class));

        usuario = Doador.builder().nome("Ana").telefone("74999990000").email("ana@x.com")
                .senha("x").cpf("1").perfil(TipoPerfil.DOADOR).build();
        Doador ator = mock(Doador.class);
        when(ator.getId()).thenReturn(id);
        when(ator.getPerfil()).thenReturn(TipoPerfil.DOADOR);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ator, "t"));
        when(usuarios.findById(id)).thenReturn(Optional.of(usuario));
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
        when(doadores.save(any(Doador.class))).thenAnswer(i -> i.getArgument(0));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cadastroRecusaTelefoneJaCadastrado() {
        when(usuarios.existsByTelefone("74998765432")).thenReturn(true);
        var dto = new CadastroRequestDTO("Bia", "2", "(74) 99876-5432", "bia@x.com", "senha1234", TipoPerfil.DOADOR, null);

        var ex = assertThrows(RegraNegocioException.class, () -> service.salvar(dto));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("TELEFONE_DUPLICADO", ex.getErro());
        verify(doadores, never()).save(any());
    }

    @Test
    void cadastroSalvaTelefoneSoComDigitos() {
        var dto = new CadastroRequestDTO("Bia", "2", "(74) 99876-5432", "bia@x.com", "senha1234", TipoPerfil.DOADOR, null);

        assertEquals("74998765432", service.salvar(dto).getTelefone());
    }

    @Test
    void edicaoRecusaTelefoneDeOutraConta() {
        when(usuarios.existsByTelefoneAndIdNot("74998765432", id)).thenReturn(true);
        var dto = new UsuarioUpdateRequestDTO("Ana", "74 99876-5432");

        var ex = assertThrows(RegraNegocioException.class, () -> service.atualizar(id, dto));
        assertEquals("TELEFONE_DUPLICADO", ex.getErro());
        assertEquals("74999990000", usuario.getTelefone());
    }

    @Test
    void edicaoPermiteManterOProprioTelefone() {
        var resposta = service.atualizar(id, new UsuarioUpdateRequestDTO("Ana Maria", "(74) 99999-0000"));

        assertEquals("Ana Maria", resposta.getNome());
        assertEquals("74999990000", resposta.getTelefone());
    }

    @Test
    void validaNomeETelefone() {
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

        assertFalse(validator.validate(new UsuarioUpdateRequestDTO("A", "74999990000")).isEmpty());
        assertFalse(validator.validate(new UsuarioUpdateRequestDTO(null, "74999990000")).isEmpty());
        assertFalse(validator.validate(new UsuarioUpdateRequestDTO("Ana", "123")).isEmpty());
        assertFalse(validator.validate(new UsuarioUpdateRequestDTO("Ana", "7499999000a")).isEmpty());
        assertTrue(validator.validate(new UsuarioUpdateRequestDTO("Ana", "(74) 3333-4444")).isEmpty());
        assertTrue(validator.validate(new UsuarioUpdateRequestDTO("Ana", "(74) 99876-5432")).isEmpty());
        assertFalse(validator.validate(new CadastroRequestDTO("A", "1", "74999990000", "a@x.com", "senha1234", TipoPerfil.DOADOR, null)).isEmpty());
        assertFalse(validator.validate(new CadastroRequestDTO("Ana", "1", "999", "a@x.com", "senha1234", TipoPerfil.DOADOR, null)).isEmpty());
        assertTrue(validator.validate(new CadastroRequestDTO("Ana", "1", null, "a@x.com", "senha1234", TipoPerfil.DOADOR, null)).isEmpty());
        assertTrue(validator.validate(new CadastroRequestDTO("Ana", "1", " ", "a@x.com", "senha1234", TipoPerfil.DOADOR, null)).isEmpty());
    }

    @Test
    void normalizaTelefone() {
        assertNull(TelefoneValidator.normalizar(null));
        assertNull(TelefoneValidator.normalizar("() -"));
        assertEquals("7433334444", TelefoneValidator.normalizar("(74) 3333-4444"));
    }

    @Test
    void cadastroDeColetorTambemRecusaTelefoneDuplicado() {
        when(usuarios.existsByTelefone("74998765432")).thenReturn(true);
        var dto = new CadastroRequestDTO("Caio", "3", "74998765432", "caio@x.com", "senha1234", TipoPerfil.COLETOR, null);

        assertThrows(RegraNegocioException.class, () -> service.salvar(dto));
    }

    @Test
    void handlerDevolveErroEMensagem() {
        var resposta = new RegraNegocioExceptionHandler().tratar(
                RegraNegocioException.conflito("TELEFONE_DUPLICADO", "Este telefone já está em uso por outra conta."));

        assertEquals(HttpStatus.CONFLICT, resposta.getStatusCode());
        assertEquals(new ErroResponseDTO("TELEFONE_DUPLICADO", "Este telefone já está em uso por outra conta."),
                resposta.getBody());
    }
}
