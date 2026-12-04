package br.com.ifba.ecociclo.modulos.usuario.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Campos nulos não são alterados. Quando enviados, seguem as mesmas regras do cadastro.
 */
public record UsuarioUpdateRequestDTO(
        @Size(min = 2, max = 120, message = "O nome deve ter entre 2 e 120 caracteres.") String nome,
        @Pattern(regexp = TelefoneRegras.REGEX, message = TelefoneRegras.MENSAGEM) String telefone
) {}
