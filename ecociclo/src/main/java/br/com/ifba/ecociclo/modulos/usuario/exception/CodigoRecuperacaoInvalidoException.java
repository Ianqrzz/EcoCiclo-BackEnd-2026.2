package br.com.ifba.ecociclo.modulos.usuario.exception;

import br.com.ifba.ecociclo.infraestructure.exception.RegraNegocioException;
import org.springframework.http.HttpStatus;

/**
 * Lançada quando o código de recuperação de senha é inválido, expirado ou esgotou as tentativas.
 * A mensagem é sempre a mesma, para não revelar se o e-mail existe nem o motivo da falha.
 * Sai como 400 com {@code erro = CODIGO_INVALIDO}, pelo handler de {@link RegraNegocioException}.
 */
public class CodigoRecuperacaoInvalidoException extends RegraNegocioException {

    public static final String CODIGO = "CODIGO_INVALIDO";
    public static final String MENSAGEM = "Código inválido ou expirado. Solicite um novo código.";

    public CodigoRecuperacaoInvalidoException() {
        super(HttpStatus.BAD_REQUEST, CODIGO, MENSAGEM);
    }
}
