package br.com.ifba.ecociclo.infraestructure.exception;

/**
 * Lançada quando o token JWT não pode ser gerado.
 * Não há status específico: o {@link GlobalExceptionHandler} responde 500,
 * e a causa original é registrada no log.
 */
public class FalhaGeracaoTokenException extends RuntimeException {

    public FalhaGeracaoTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
