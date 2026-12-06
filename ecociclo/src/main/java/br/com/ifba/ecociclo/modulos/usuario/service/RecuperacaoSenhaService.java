package br.com.ifba.ecociclo.modulos.usuario.service;

import br.com.ifba.ecociclo.modulos.usuario.exception.CodigoRecuperacaoInvalidoException;
import br.com.ifba.ecociclo.modulos.usuario.model.TokenRecuperacaoSenha;
import br.com.ifba.ecociclo.modulos.usuario.model.Usuario;
import br.com.ifba.ecociclo.modulos.usuario.repository.TokenRecuperacaoSenhaRepository;
import br.com.ifba.ecociclo.modulos.usuario.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * Recuperação de senha por código de 6 dígitos enviado por e-mail:
 * solicitar código → (validar) → redefinir a senha.
 */
@Service
public class RecuperacaoSenhaService {

    private static final Logger logger = LoggerFactory.getLogger(RecuperacaoSenhaService.class);

    static final int CODIGO_VALIDADE_MINUTOS = 15;
    static final int MAX_TENTATIVAS_CODIGO = 5;
    static final int INTERVALO_MINIMO_SEGUNDOS = 60;
    private static final SecureRandom GERADOR_CODIGO = new SecureRandom();

    private final UsuarioRepository usuarioRepository;
    private final TokenRecuperacaoSenhaRepository tokenRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final String remetente;
    private final Clock clock;

    @Autowired
    public RecuperacaoSenhaService(UsuarioRepository usuarioRepository,
                                   TokenRecuperacaoSenhaRepository tokenRepository,
                                   BCryptPasswordEncoder passwordEncoder,
                                   JavaMailSender mailSender,
                                   @Value("${app.mail.remetente}") String remetente) {
        this(usuarioRepository, tokenRepository, passwordEncoder, mailSender, remetente, Clock.systemUTC());
    }

    // Construtor usado nos testes, para controlar o relógio.
    RecuperacaoSenhaService(UsuarioRepository usuarioRepository,
                            TokenRecuperacaoSenhaRepository tokenRepository,
                            BCryptPasswordEncoder passwordEncoder,
                            JavaMailSender mailSender,
                            String remetente,
                            Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.remetente = remetente;
        this.clock = clock;
    }

    /** Gera um código e envia por e-mail. Não informa se o e-mail existe. */
    @Transactional
    public void solicitar(String email) {
        Usuario usuario = usuarioRepository.findUsuarioByEmail(normalizar(email)).orElse(null);

        // Não revela se o e-mail existe: a resposta do endpoint é a mesma nos dois casos.
        if (usuario == null) {
            logger.info("Recuperação de senha pedida para e-mail não cadastrado.");
            return;
        }

        Instant agora = clock.instant();
        List<TokenRecuperacaoSenha> ativos = tokenRepository.findByUsuarioAndUsadoEmIsNull(usuario);

        // Limite simples contra disparo repetido de e-mails para a mesma pessoa.
        boolean pedidoRecente = ativos.stream()
                .anyMatch(t -> t.getCriadoEm().isAfter(agora.minusSeconds(INTERVALO_MINIMO_SEGUNDOS)));
        if (pedidoRecente) {
            logger.info("Pedido de recuperação ignorado (intervalo mínimo) para o usuário {}", usuario.getId());
            return;
        }

        // Só o código mais recente vale: os anteriores são invalidados.
        ativos.forEach(t -> t.setUsadoEm(agora));
        tokenRepository.saveAll(ativos);

        String codigo = String.format("%06d", GERADOR_CODIGO.nextInt(1_000_000));

        TokenRecuperacaoSenha token = new TokenRecuperacaoSenha();
        token.setUsuario(usuario);
        token.setCodigoHash(passwordEncoder.encode(codigo));
        token.setCriadoEm(agora);
        token.setExpiraEm(agora.plus(Duration.ofMinutes(CODIGO_VALIDADE_MINUTOS)));
        token.setTentativas(0);
        tokenRepository.save(token);

        enviarAposCommit(usuario, codigo);
        logger.info("Código de recuperação gerado para o usuário {}", usuario.getId());
    }

    /** Confere o código sem consumi-lo. */
    @Transactional(noRollbackFor = CodigoRecuperacaoInvalidoException.class)
    public void validar(String email, String codigo) {
        buscarTokenValido(email, codigo);
    }

    /** Confere o código, troca a senha e consome o código. */
    @Transactional(noRollbackFor = CodigoRecuperacaoInvalidoException.class)
    public void redefinir(String email, String codigo, String novaSenha) {
        TokenRecuperacaoSenha token = buscarTokenValido(email, codigo);
        Usuario usuario = token.getUsuario();

        usuario.setSenha(passwordEncoder.encode(novaSenha));
        usuarioRepository.save(usuario);

        token.setUsadoEm(clock.instant());
        tokenRepository.save(token);

        logger.info("Senha redefinida por código de recuperação para o usuário {}", usuario.getId());
    }

    /**
     * Retorna o código ativo mais recente se ele bater com o informado.
     * Todos os casos de falha lançam a mesma exceção, para não revelar detalhes.
     * Um código errado conta tentativa; ao atingir o limite, o código é encerrado.
     */
    private TokenRecuperacaoSenha buscarTokenValido(String email, String codigo) {
        Usuario usuario = usuarioRepository.findUsuarioByEmail(normalizar(email))
                .orElseThrow(CodigoRecuperacaoInvalidoException::new);

        TokenRecuperacaoSenha token = tokenRepository.findByUsuarioAndUsadoEmIsNull(usuario).stream()
                .max(Comparator.comparing(TokenRecuperacaoSenha::getCriadoEm))
                .orElseThrow(CodigoRecuperacaoInvalidoException::new);

        Instant agora = clock.instant();

        if (agora.isAfter(token.getExpiraEm()) || token.getTentativas() >= MAX_TENTATIVAS_CODIGO) {
            token.setUsadoEm(agora);
            tokenRepository.save(token);
            throw new CodigoRecuperacaoInvalidoException();
        }

        if (codigo == null || !passwordEncoder.matches(codigo, token.getCodigoHash())) {
            token.setTentativas(token.getTentativas() + 1);
            if (token.getTentativas() >= MAX_TENTATIVAS_CODIGO) {
                token.setUsadoEm(agora);
                logger.warn("Código de recuperação do usuário {} encerrado por excesso de tentativas.", usuario.getId());
            }
            tokenRepository.save(token);
            throw new CodigoRecuperacaoInvalidoException();
        }

        return token;
    }

    /** Envia o e-mail só depois do commit (ou na hora, se não houver transação ativa). */
    private void enviarAposCommit(Usuario usuario, String codigo) {
        String nome = usuario.getNome();
        String destino = usuario.getEmail();
        Object usuarioId = usuario.getId();

        Runnable envio = () -> enviarEmail(usuarioId, nome, destino, codigo);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envio.run();
                }
            });
        } else {
            envio.run();
        }
    }

    private void enviarEmail(Object usuarioId, String nome, String destino, String codigo) {
        try {
            SimpleMailMessage mensagem = new SimpleMailMessage();
            mensagem.setFrom(remetente);
            mensagem.setTo(destino);
            mensagem.setSubject("EcoCiclo - Código para redefinir sua senha");
            mensagem.setText("""
                    Olá, %s!

                    Seu código para redefinir a senha do EcoCiclo é: %s

                    Ele vale por %d minutos. Se você não pediu a troca de senha, ignore este e-mail.

                    EcoCiclo
                    """.formatted(nome, codigo, CODIGO_VALIDADE_MINUTOS));
            mailSender.send(mensagem);
        } catch (Exception ex) {
            // Só registra: a resposta ao cliente não pode mudar conforme o e-mail existe ou não.
            logger.error("Falha ao enviar e-mail de recuperação de senha para o usuário {}: {}", usuarioId, ex.getMessage());
        }
    }

    private String normalizar(String email) {
        return email == null ? "" : email.trim();
    }
}
