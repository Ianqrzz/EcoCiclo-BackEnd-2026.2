package br.com.ifba.ecociclo.infraestructure.model;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.*;
import lombok.experimental.SuperBuilder;

@MappedSuperclass
@SuperBuilder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public abstract class Pessoa extends PersistenceEntity {

    @Column(nullable = false)
    private String nome;

    // Salvo só com dígitos. Único entre as contas (NULL pode repetir).
    @Column(unique = true)
    private String telefone;

    @Column(unique = true, nullable = false)
    private String cpf;

}
