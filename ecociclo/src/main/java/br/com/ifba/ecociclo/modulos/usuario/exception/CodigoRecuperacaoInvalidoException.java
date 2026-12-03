package br.com.ifba.ecociclo.modulos.usuario.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Lançada quando o código de recuperação de senha é inválido, expirado ou esgotou as tentativas.
 * A mensagem é sempre a mesma, para não revelar se o e-mail existe nem o motivo da falha.
 * Quando o handler global de exceções (#29) existir, basta mapear esta classe nele.
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class CodigoRecuperacaoInvalidoException extends RuntimeException {

    public static final String MENSAGEM = "Código inválido ou expirado. Solicite um novo código.";

    public CodigoRecuperacaoInvalidoException() {
        super(MENSAGEM);
    }
}
