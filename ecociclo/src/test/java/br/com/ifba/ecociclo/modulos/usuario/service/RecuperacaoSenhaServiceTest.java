package br.com.ifba.ecociclo.modulos.usuario.service;

import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import br.com.ifba.ecociclo.modulos.usuario.exception.CodigoRecuperacaoInvalidoException;
import br.com.ifba.ecociclo.modulos.usuario.model.TokenRecuperacaoSenha;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.TokenRecuperacaoSenhaRepository;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

/**
 * Sequência da recuperação de senha: solicitar código → validar → redefinir.
 * Os repositórios são mocks com estado em memória, então o fluxo roda sem banco.
 */
class RecuperacaoSenhaServiceTest {

    private static final String EMAIL = "ana@exemplo.com";
    private static final String SENHA_ANTIGA = "Antiga@2026";
    private static final String SENHA_NOVA = "NovaSenha@2026";

    private UsuarioRepository usuarioRepository;
    private TokenRecuperacaoSenhaRepository tokenRepository;
    private JavaMailSender mailSender;
    // Custo baixo para o teste ficar rápido; o hash continua sendo BCrypt de verdade.
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private RelogioMutavel relogio;
    private RecuperacaoSenhaService service;

    /** "Tabela" de códigos em memória usada pelo mock do repositório. */
    private final List<TokenRecuperacaoSenha> tokens = new ArrayList<>();
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        tokenRepository = mock(TokenRecuperacaoSenhaRepository.class);
        mailSender = mock(JavaMailSender.class);
        relogio = new RelogioMutavel(Instant.parse("2026-12-01T12:00:00Z"));
        service = new RecuperacaoSenhaService(usuarioRepository, tokenRepository, passwordEncoder,
                mailSender, "no-reply@ecociclo.com.br", relogio);

        usuario = Doador.builder()
                .nome("Ana")
                .email(EMAIL)
                .senha(passwordEncoder.encode(SENHA_ANTIGA))
                .perfil(TipoPerfil.DOADOR)
                .build();

        when(usuarioRepository.findUsuarioByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findUsuarioByEmail("ninguem@exemplo.com")).thenReturn(Optional.empty());

        when(tokenRepository.findByUsuarioAndUsadoEmIsNull(any(Usuario.class)))
                .thenAnswer(inv -> tokens.stream().filter(TokenRecuperacaoSenha::isAtivo).toList());

        when(tokenRepository.save(any(TokenRecuperacaoSenha.class))).thenAnswer(inv -> {
            TokenRecuperacaoSenha token = inv.getArgument(0);
            if (tokens.stream().noneMatch(t -> t == token)) {
                tokens.add(token);
            }
            return token;
        });
        when(tokenRepository.saveAll(anyIterable())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Fluxo completo: solicitar, validar e redefinir a senha")
    void fluxoCompletoDeRecuperacao() {
        service.solicitar(EMAIL);

        String codigo = codigoDoUltimoEmail();
        assertEquals(1, tokens.size());
        TokenRecuperacaoSenha token = tokens.get(0);
        assertNotEquals(codigo, token.getCodigoHash(), "o código não pode ser salvo em texto puro");
        assertTrue(passwordEncoder.matches(codigo, token.getCodigoHash()));
        assertEquals(relogio.instant().plus(Duration.ofMinutes(RecuperacaoSenhaService.CODIGO_VALIDADE_MINUTOS)),
                token.getExpiraEm());
        assertTrue(token.isAtivo());

        // Validar confere sem consumir
        assertDoesNotThrow(() -> service.validar(EMAIL, codigo));
        assertTrue(token.isAtivo(), "validar não deve consumir o código");
        assertEquals(0, token.getTentativas());

        // Redefinir troca a senha e consome o código
        service.redefinir(EMAIL, codigo, SENHA_NOVA);
        assertTrue(passwordEncoder.matches(SENHA_NOVA, usuario.getSenha()));
        assertFalse(passwordEncoder.matches(SENHA_ANTIGA, usuario.getSenha()));
        assertFalse(token.isAtivo(), "o código deve ser consumido ao redefinir");
        verify(usuarioRepository).save(usuario);

        // O mesmo código não pode ser usado de novo
        assertThrows(CodigoRecuperacaoInvalidoException.class,
                () -> service.redefinir(EMAIL, codigo, "Outra@2026"));
        assertTrue(passwordEncoder.matches(SENHA_NOVA, usuario.getSenha()));
    }

    @Test
    @DisplayName("E-mail não cadastrado: não gera código, não envia e-mail e não dá erro")
    void emailNaoCadastradoNaoRevelaNada() {
        assertDoesNotThrow(() -> service.solicitar("ninguem@exemplo.com"));

        verifyNoInteractions(mailSender);
        verify(tokenRepository, never()).save(any());
        assertTrue(tokens.isEmpty());
    }

    @Test
    @DisplayName("Novo pedido depois do intervalo invalida o código anterior")
    void novoPedidoInvalidaCodigoAnterior() {
        service.solicitar(EMAIL);
        String primeiroCodigo = codigoDoUltimoEmail();

        relogio.avancar(Duration.ofSeconds(RecuperacaoSenhaService.INTERVALO_MINIMO_SEGUNDOS + 1));
        service.solicitar(EMAIL);
        String segundoCodigo = codigoDoUltimoEmail();

        // Chance de 1 em 1 milhão de os dois códigos sorteados serem iguais.
        assumeFalse(primeiroCodigo.equals(segundoCodigo));

        assertEquals(2, tokens.size());
        assertFalse(tokens.get(0).isAtivo());
        assertTrue(tokens.get(1).isAtivo());

        assertThrows(CodigoRecuperacaoInvalidoException.class, () -> service.validar(EMAIL, primeiroCodigo));
        assertDoesNotThrow(() -> service.validar(EMAIL, segundoCodigo));
    }

    @Test
    @DisplayName("Pedido repetido em menos de 60 segundos é ignorado")
    void pedidoRepetidoRapidoEIgnorado() {
        service.solicitar(EMAIL);
        relogio.avancar(Duration.ofSeconds(RecuperacaoSenhaService.INTERVALO_MINIMO_SEGUNDOS - 1));
        service.solicitar(EMAIL);

        assertEquals(1, tokens.size());
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("Código errado conta tentativa e o código é encerrado ao atingir o limite")
    void codigoErradoEncerraNoLimiteDeTentativas() {
        service.solicitar(EMAIL);
        String codigo = codigoDoUltimoEmail();
        String errado = codigo.equals("000000") ? "111111" : "000000";
        TokenRecuperacaoSenha token = tokens.get(0);

        for (int i = 1; i < RecuperacaoSenhaService.MAX_TENTATIVAS_CODIGO; i++) {
            assertThrows(CodigoRecuperacaoInvalidoException.class, () -> service.validar(EMAIL, errado));
        }
        assertEquals(RecuperacaoSenhaService.MAX_TENTATIVAS_CODIGO - 1, token.getTentativas());
        assertTrue(token.isAtivo(), "antes do limite o código ainda vale");

        // A última tentativa errada encerra o código
        assertThrows(CodigoRecuperacaoInvalidoException.class, () -> service.validar(EMAIL, errado));
        assertFalse(token.isAtivo());

        // Depois disso nem o código certo funciona
        assertThrows(CodigoRecuperacaoInvalidoException.class, () -> service.redefinir(EMAIL, codigo, SENHA_NOVA));
        assertTrue(passwordEncoder.matches(SENHA_ANTIGA, usuario.getSenha()));
    }

    @Test
    @DisplayName("Código expirado é rejeitado e a senha não muda")
    void codigoExpiradoERejeitado() {
        service.solicitar(EMAIL);
        String codigo = codigoDoUltimoEmail();
        TokenRecuperacaoSenha token = tokens.get(0);

        relogio.avancar(Duration.ofMinutes(RecuperacaoSenhaService.CODIGO_VALIDADE_MINUTOS).plusSeconds(1));

        CodigoRecuperacaoInvalidoException erro = assertThrows(CodigoRecuperacaoInvalidoException.class,
                () -> service.redefinir(EMAIL, codigo, SENHA_NOVA));

        assertEquals(CodigoRecuperacaoInvalidoException.MENSAGEM, erro.getMessage());
        assertFalse(token.isAtivo());
        assertTrue(passwordEncoder.matches(SENHA_ANTIGA, usuario.getSenha()));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Validar ou redefinir sem ter pedido código falha com a mesma exceção")
    void semCodigoSolicitado() {
        assertThrows(CodigoRecuperacaoInvalidoException.class, () -> service.validar(EMAIL, "123456"));
        assertThrows(CodigoRecuperacaoInvalidoException.class,
                () -> service.redefinir("ninguem@exemplo.com", "123456", SENHA_NOVA));
    }

    @Test
    @DisplayName("Falha no envio do e-mail não quebra a solicitação")
    void falhaNoEmailNaoQuebraSolicitacao() {
        doThrow(new MailSendException("SMTP fora do ar")).when(mailSender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() -> service.solicitar(EMAIL));
        assertEquals(1, tokens.size());
    }

    /** Lê o código de 6 dígitos do último e-mail enviado. */
    private String codigoDoUltimoEmail() {
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(captor.capture());
        SimpleMailMessage email = captor.getValue();

        assertArrayEquals(new String[]{EMAIL}, email.getTo());
        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(email.getText());
        assertTrue(matcher.find(), "o e-mail deve conter o código de 6 dígitos");
        return matcher.group(1);
    }

    /** Relógio que o teste consegue avançar. */
    private static class RelogioMutavel extends Clock {
        private Instant agora;

        RelogioMutavel(Instant inicio) {
            this.agora = inicio;
        }

        void avancar(Duration duracao) {
            agora = agora.plus(duracao);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }
}
