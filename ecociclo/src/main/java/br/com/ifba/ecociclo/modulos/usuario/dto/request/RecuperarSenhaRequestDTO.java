package br.com.ifba.ecociclo.modulos.usuario.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecuperarSenhaRequestDTO(
        @NotBlank @Email @Size(max = 180) String email
) {}
