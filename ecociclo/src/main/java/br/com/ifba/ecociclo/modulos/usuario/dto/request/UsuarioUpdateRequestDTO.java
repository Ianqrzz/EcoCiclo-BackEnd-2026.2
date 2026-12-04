package br.com.ifba.ecociclo.modulos.usuario.dto.request;

import br.com.ifba.ecociclo.infraestructure.validation.Telefone;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UsuarioUpdateRequestDTO(
        @NotBlank @Size(min = 2, max = 120) String nome,
        @Size(max = 30) @Telefone String telefone
) {}
