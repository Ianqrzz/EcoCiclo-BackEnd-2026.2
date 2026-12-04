package br.com.ifba.ecociclo.infraestructure.exception;

import lombok.Getter;

/**
 * Conflito de estado (409). O código opcional é devolvido ao front-end na
 * propriedade {@code erro} do ProblemDetail (ex.: {@code TELEFONE_DUPLICADO}).
 */
@Getter
public class ConflitoException extends RuntimeException {

    private final String codigo;

    public ConflitoException(String message) {
        this(null, message);
    }

    public ConflitoException(String codigo, String message) {
        super(message);
        this.codigo = codigo;
    }
}
