package br.com.ifba.ecociclo.infraestructure.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class ConflitoComCodigoTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void conflitoComCodigoExpoeErroEMensagem() {
        ProblemDetail problem = handler.handleConflito(
                new ConflitoException("TELEFONE_DUPLICADO", "Este telefone já está em uso por outra conta."));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getProperties())
                .containsEntry("erro", "TELEFONE_DUPLICADO")
                .containsEntry("mensagem", "Este telefone já está em uso por outra conta.");
    }

    @Test
    void conflitoSemCodigoMantemFormatoAnterior() {
        ProblemDetail problem = handler.handleConflito(new ConflitoException("Já existe uma avaliação."));

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getProperties()).isNull();
    }
}
