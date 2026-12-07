package br.com.ifba.ecociclo.modulos.agendamento.dto.response;

import br.com.ifba.ecociclo.modulos.agendamento.enums.StatusAgendamento;
import br.com.ifba.ecociclo.modulos.agendamento.model.Agendamento;
import br.com.ifba.ecociclo.modulos.doador.model.Doador;
import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;

import java.util.UUID;

/**
 * Dados da tela "Visualizar Rota" do coletor: para onde ir e com quem falar.
 * O front-end monta o link de navegação do Google Maps a partir do destino.
 */
public record RotaAgendamentoResponseDTO(
        UUID agendamentoId,
        StatusAgendamento status,
        Destino destino,
        Contato contato
) {

    public record Destino(
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String estado,
            String cep
    ) {
        static Destino de(Endereco endereco) {
            if (endereco == null) {
                return null;
            }
            return new Destino(endereco.getLogradouro(), endereco.getNumero(), endereco.getComplemento(),
                    endereco.getBairro(), endereco.getCidade(), endereco.getEstado(), endereco.getCep());
        }
    }

    public record Contato(String nome, String telefone) {
        static Contato de(Doador doador) {
            return doador == null ? null : new Contato(doador.getNome(), doador.getTelefone());
        }
    }

    public static RotaAgendamentoResponseDTO de(Agendamento agendamento) {
        return new RotaAgendamentoResponseDTO(
                agendamento.getId(),
                agendamento.getStatus(),
                Destino.de(agendamento.getEndereco()),
                Contato.de(agendamento.getDoador())
        );
    }
}
