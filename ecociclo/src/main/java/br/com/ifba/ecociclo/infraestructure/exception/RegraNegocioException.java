package br.com.ifba.ecociclo.infraestructure.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Erro de regra de negócio devolvido ao cliente no formato {@code { "erro", "mensagem" }}.
 */
@Getter
public class RegraNegocioException extends RuntimeException {

    private final HttpStatus status;
    private final String erro;

    public RegraNegocioException(HttpStatus status, String erro, String mensagem) {
        super(mensagem);
        this.status = status;
        this.erro = erro;
    }

    public static RegraNegocioException conflito(String erro, String mensagem) {
        return new RegraNegocioException(HttpStatus.CONFLICT, erro, mensagem);
    }
}
