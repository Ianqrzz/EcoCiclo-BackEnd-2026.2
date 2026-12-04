package br.com.ifba.ecociclo.modulos.endereco.dto.request;

import br.com.ifba.ecociclo.modulos.endereco.model.Endereco;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record EnderecoRequestDTO(
        @Size(max = 60) String nome,
        @Size(max = 180) String logradouro,
        @Size(max = 20) String numero,
        @Size(max = 120) String complemento,
        @Size(max = 120) String bairro,
        @Size(max = 120) String cidade,
        @Size(max = 100) String estado,
        @Size(max = 20) String cep,
        UUID usuarioId
) {

    /** Mantém compatibilidade com o formato anterior (sem nome, número e complemento). */
    public EnderecoRequestDTO(String logradouro, String bairro, String cidade, String estado, String cep, UUID usuarioId) {
        this(null, logradouro, null, null, bairro, cidade, estado, cep, usuarioId);
    }

    /** Cria uma nova entidade com os dados do DTO (sem vincular usuário). */
    public Endereco paraEntidade() {
        Endereco endereco = new Endereco();
        copiarPara(endereco);
        return endereco;
    }

    /** Sobrescreve todos os campos do endereço com os valores do DTO. */
    public void copiarPara(Endereco endereco) {
        endereco.setNome(nome);
        endereco.setLogradouro(logradouro);
        endereco.setNumero(numero);
        endereco.setComplemento(complemento);
        endereco.setBairro(bairro);
        endereco.setCidade(cidade);
        endereco.setEstado(estado);
        endereco.setCep(cep);
    }
}
