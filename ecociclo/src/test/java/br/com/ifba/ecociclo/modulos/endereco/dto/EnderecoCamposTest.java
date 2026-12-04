package br.com.ifba.ecociclo.modulos.endereco.dto;

import br.com.ifba.ecociclo.modulos.endereco.dto.request.EnderecoRequestDTO;
import br.com.ifba.ecociclo.modulos.endereco.dto.response.EnderecoResponseDTO;
import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EnderecoCamposTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final UUID usuarioId = UUID.randomUUID();

    private EnderecoRequestDTO completo() {
        return new EnderecoRequestDTO("Casa", "Rua A", "123", "Apto 2",
                "Centro", "Irecê", "BA", "44900000", usuarioId);
    }

    @Test
    void nomeNumeroEComplementoVaoDoRequestParaARespostaSemPerda() {
        Endereco endereco = completo().paraEntidade();
        EnderecoResponseDTO resposta = EnderecoResponseDTO.de(endereco);

        assertThat(resposta.nome()).isEqualTo("Casa");
        assertThat(resposta.numero()).isEqualTo("123");
        assertThat(resposta.complemento()).isEqualTo("Apto 2");
        assertThat(resposta.logradouro()).isEqualTo("Rua A");
        assertThat(resposta.cep()).isEqualTo("44900000");
    }

    @Test
    void enderecoAntigoSemOsNovosCamposContinuaFuncionando() {
        EnderecoRequestDTO antigo = new EnderecoRequestDTO("Rua A", "Centro", "Irecê", "BA", "44900000", usuarioId);

        assertThat(validator.validate(antigo)).isEmpty();
        EnderecoResponseDTO resposta = EnderecoResponseDTO.de(antigo.paraEntidade());
        assertThat(resposta.nome()).isNull();
        assertThat(resposta.numero()).isNull();
        assertThat(resposta.complemento()).isNull();
    }

    @Test
    void validaTamanhoDosNovosCampos() {
        EnderecoRequestDTO invalido = new EnderecoRequestDTO("N".repeat(61), "Rua A", "1".repeat(21), "C".repeat(121),
                "Centro", "Irecê", "BA", "44900000", usuarioId);

        assertThat(validator.validate(invalido))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("nome", "numero", "complemento");
        assertThat(validator.validate(completo())).isEmpty();
    }

    @Test
    void conversaoDeEnderecoNuloRetornaNulo() {
        assertThat(EnderecoResponseDTO.de(null)).isNull();
    }
}
