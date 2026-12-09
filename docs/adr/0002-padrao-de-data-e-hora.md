# ADR 0002: Padrão de data e hora com Clock fixo em America/Sao_Paulo

- **Status:** Aceita
- **Data:** 2026-12-08
- **Issue:** #19

## Contexto

`LocalDateTime.now()` usa o fuso da JVM e grava a data sem fuso. No container Docker a JVM roda em UTC, então a data de criação do agendamento, a data da avaliação e a data do resgate eram gravadas 3 horas adiantadas em relação ao horário de Brasília. Rodando localmente (fuso -03:00) os valores saíam corretos, ou seja, o mesmo código gerava dados diferentes conforme o ambiente.

## Decisão

O projeto tem um único relógio, o bean `Clock` definido em `RelogioConfig`, fixado em `America/Sao_Paulo`. Os campos `LocalDateTime` são preenchidos com `LocalDateTime.now(clock)`, e não se usa `LocalDateTime.now()` sem `Clock` ou `ZoneId`.

| Situação | Como preencher |
|---|---|
| Campo `LocalDateTime` (`dataCriacao` do agendamento, `data` da avaliação, `data` do resgate) | `LocalDateTime.now(clock)`, com o `Clock` injetado pelo construtor |
| Campo `Instant` (data de criação e de exclusão do usuário, recusa de coleta) | `Instant.now()`, pois um `Instant` já é UTC e não depende de fuso |
| `TokenService` (JWT) e `RecuperacaoSenhaService` | Mantêm o `Clock` UTC próprio, porque trabalham com `Instant` (issue #6) |

- O fuso fica em um só lugar (`RelogioConfig`). Para mudá-lo basta alterar essa classe.
- O teste `RelogioConfigTest` garante que o relógio continua em `America/Sao_Paulo`.
- Os testes que criam os services à mão passam um `Clock` no construtor e podem usar um relógio fixo.

## Alternativas consideradas

- **Gravar em UTC com `Instant` ou `OffsetDateTime` e converter na apresentação:** é a opção mais robusta, mas muda os tipos das entidades, dos DTOs e das colunas do banco, e exige que o front-end converta as datas. Fica para uma issue futura, se o grupo quiser.
- **Definir o fuso do container** (variável `TZ` ou `-Duser.timezone` no Dockerfile): resolve o sintoma no Docker, mas o código continua dependendo do ambiente e a regra do Sonar (`java:S8688`) continua apontando as chamadas sem `Clock`.
- **`LocalDateTime.now(ZoneId.of("America/Sao_Paulo"))` em cada ponto:** funciona, mas repete o fuso em vários lugares e não permite fixar o horário nos testes.

## Consequências

- **Positivas:**
  - A mesma data é gravada rodando localmente e no Docker.
  - O fuso é definido em um só lugar.
  - Os testes podem controlar o horário injetando um `Clock` fixo.
  - Não há mudança nos tipos de entidades, DTOs, banco nem no formato do JSON, então o front-end não precisa de ajuste.
- **Negativas e riscos:**
  - Os registros já gravados no Docker continuam com 3 horas de diferença, e esta decisão não os corrige.
  - O `LocalDateTime` continua sem fuso: quem consome essas datas precisa assumir que são horário de Brasília.
  - Os services que usam o `Clock` ganham uma dependência a mais, e os testes que os constroem manualmente precisam passá-la.