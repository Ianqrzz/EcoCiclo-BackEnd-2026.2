package br.com.ifba.ecociclo.infraestructure.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Violação de regra de negócio.
 * <p>
 * O construtor com só a mensagem gera 400. Para outro status (ex.: 409) e um código estável que o
 * front-end possa testar, use {@link #conflito(String, String)} ou o construtor completo.
 * A resposta é montada pelo {@link GlobalExceptionHandler} em {@code ProblemDetail}, com as
 * propriedades {@code erro} e {@code mensagem}.
 */
@Getter
public class RegraNegocioException extends RuntimeException {

    private static final String CODIGO_PADRAO = "REGRA_NEGOCIO";

    private final HttpStatus status;
    private final String erro;

    public RegraNegocioException(String mensagem) {
        this(HttpStatus.BAD_REQUEST, CODIGO_PADRAO, mensagem);
    }

    public RegraNegocioException(HttpStatus status, String erro, String mensagem) {
        super(mensagem);
        this.status = status;
        this.erro = erro;
    }

    public static RegraNegocioException conflito(String erro, String mensagem) {
        return new RegraNegocioException(HttpStatus.CONFLICT, erro, mensagem);
    }
}
