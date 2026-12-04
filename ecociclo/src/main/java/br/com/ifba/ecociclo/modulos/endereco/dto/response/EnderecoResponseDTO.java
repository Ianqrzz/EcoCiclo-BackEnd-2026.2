package br.com.ifba.ecociclo.modulos.endereco.dto.response;

import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import lombok.Builder;

import java.util.UUID;

@Builder
public record EnderecoResponseDTO(
    UUID id,
    String nome,
    String logradouro,
    String numero,
    String complemento,
    String bairro,
    String cidade,
    String estado,
    String cep,
    UUID usuarioId
) {

    /** Converte a entidade. Retorna null quando o endereço é null. */
    public static EnderecoResponseDTO de(Endereco e) {
        if (e == null) {
            return null;
        }
        return EnderecoResponseDTO.builder()
                .id(e.getId())
                .nome(e.getNome())
                .logradouro(e.getLogradouro())
                .numero(e.getNumero())
                .complemento(e.getComplemento())
                .bairro(e.getBairro())
                .cidade(e.getCidade())
                .estado(e.getEstado())
                .cep(e.getCep())
                .usuarioId(e.getUsuario() != null ? e.getUsuario().getId() : null)
                .build();
    }
}
