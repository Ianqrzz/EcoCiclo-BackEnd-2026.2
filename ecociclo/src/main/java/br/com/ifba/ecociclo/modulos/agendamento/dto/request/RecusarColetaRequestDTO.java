package br.com.ifba.ecociclo.modulos.agendamento.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RecusarColetaRequestDTO(
        @NotNull UUID coletorId
) {}
