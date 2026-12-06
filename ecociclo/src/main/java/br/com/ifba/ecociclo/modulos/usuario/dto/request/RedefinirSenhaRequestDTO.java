package br.com.ifba.ecociclo.modulos.usuario.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RedefinirSenhaRequestDTO(
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "O código deve ter 6 dígitos.") String codigo,
        @NotBlank @Size(min = 8, max = 100) String novaSenha
) {}
