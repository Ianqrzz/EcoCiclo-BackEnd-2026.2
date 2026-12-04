package br.com.ifba.ecociclo.modulos.usuario.dto.request;

import br.com.ifba.ecociclo.modulos.usuario.enums.TipoPerfil;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UsuarioDtoValidacaoTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private CadastroRequestDTO cadastro(String nome, String telefone) {
        return new CadastroRequestDTO(nome, "12345678900", telefone, "m@b.com", "senha1234", TipoPerfil.DOADOR, null);
    }

    private boolean temErroEm(Object dto, String campo) {
        return validator.validate(dto).stream().anyMatch(v -> v.getPropertyPath().toString().equals(campo));
    }

    @Test
    void cadastroValidoNaoTemErros() {
        assertThat(validator.validate(cadastro("Maria", "(74) 99999-0000"))).isEmpty();
        assertThat(validator.validate(cadastro("Jo", "7433330000"))).isEmpty();
    }

    @Test
    void cadastroExigeNomeComNoMinimo2Caracteres() {
        assertThat(temErroEm(cadastro("M", "74999990000"), "nome")).isTrue();
        assertThat(temErroEm(cadastro("", "74999990000"), "nome")).isTrue();
    }

    @Test
    void cadastroExigeTelefoneCom10Ou11Digitos() {
        assertThat(temErroEm(cadastro("Maria", "749999"), "telefone")).isTrue();
        assertThat(temErroEm(cadastro("Maria", "749999900001"), "telefone")).isTrue();
        assertThat(temErroEm(cadastro("Maria", "74abc990000"), "telefone")).isTrue();
        assertThat(temErroEm(cadastro("Maria", null), "telefone")).isTrue();
    }

    @Test
    void edicaoAplicaAsMesmasRegrasQuandoOCampoEhEnviado() {
        assertThat(validator.validate(new UsuarioUpdateRequestDTO(null, null))).isEmpty();
        assertThat(temErroEm(new UsuarioUpdateRequestDTO("M", null), "nome")).isTrue();
        assertThat(temErroEm(new UsuarioUpdateRequestDTO(null, "123"), "telefone")).isTrue();
    }

    @Test
    void normalizarRemoveMascara() {
        assertThat(TelefoneRegras.normalizar("(74) 99999-0000")).isEqualTo("74999990000");
        assertThat(TelefoneRegras.normalizar(null)).isNull();
    }
}
