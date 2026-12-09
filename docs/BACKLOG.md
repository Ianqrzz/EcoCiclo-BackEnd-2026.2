# Backlog — EcoCiclo Back-End

Registro resumido das tarefas por sprint e de quem é responsável por cada uma.

> **A fonte da verdade é o GitHub.** Cada linha aqui corresponde a uma issue. Ao abrir a issue, preencha a coluna **Issue** com o número (`#12`). Ao atribuir alguém, atualize a coluna **Responsável** com o usuário do GitHub (`@usuario`) e também o campo *Assignees* da issue. O processo completo está em [PROCESSO_DE_TRABALHO.md](PROCESSO_DE_TRABALHO.md).

**Legenda de status:** ⬜ A fazer · 🟨 Em andamento · 🟦 Em revisão · ✅ Concluído · ⛔ Bloqueado

---

## Equipe

| Membro | Usuário GitHub |
|---|---|
| _nome_ | `@Ianqrzz` |
| _nome_ | `@Anriu` |
| _nome_ | `@evandrolopes000777` |
| _nome_ | `@JuJubBz` |
| _nome_ | `@JoaoRochaFerreira` |
| _nome_ | `@NayelenMenezes` |

---

## Sprint 1 — 27/10/2026 a 08/11/2026

**Foco:** Setup, Tratamento de Exceções e Segurança Crítica.

**Situação (09/12/2026):** sprint encerrada com a prorrogação do prazo original. 11 das 13 tarefas foram entregues, a S1-13 é este relatório (em revisão) e a S1-04 (migração para Spring Boot 4) ficou para a próxima sprint. Relatório: [sprints/sprint-01.md](sprints/sprint-01.md).

### Tarefas

| ID | Tarefa | Tipo de manutenção | Gravidade | Depende de | Responsável | Issue | Status |
|---|---|---|---|---|---|---|---|
| S1-01 | Configurar o GitHub: labels, Milestone da Sprint 1, quadro do Projects, template de PR e proteção da `main` | — (setup) | — | — | @Ianqrzz | [#2](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/2) | ✅ |
| S1-02 | Registrar baseline: tag `v0.0-baseline` e relatório inicial do SonarCloud em `docs/qualidade/baseline.md` | — (setup) | — | S1-01 | @Ianqrzz | [#3](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/3) | ✅ |
| S1-03 | Criar workflow de CI (build, testes, JaCoCo, SonarCloud) | preventiva | média | S1-01 | @Ianqrzz | [#4](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/4) | ✅ |
| S1-04 | Migrar Spring Boot 3.5.4 → 4.x e ajustar o que quebrar (Security 7, Jackson 3, starters) + escrever ADR 0001 | adaptativa | alta | S1-02 | | [#5](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/5) | ⬜ |
| S1-05 | Corrigir expiração do JWT: usar `Instant.now()` (UTC) em vez de `LocalDateTime` + offset `-03:00` fixo; mover duração para `application.properties` | corretiva | alta | S1-04 | @Anriu | [#6](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/6) | ✅ |
| S1-06 | Remover chave JWT padrão do código e exigir segredo forte (≥ 32 bytes) via variável de ambiente | corretiva | alta | S1-04 | @Anriu | [#7](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/7) | ✅ |
| S1-07 | Reativar o `SecurityFilter` e trocar `anyRequest().permitAll()` por `authenticated()`, liberando só login e cadastro | corretiva | crítica | S1-05 | @evandrolopes000777 | [#8](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/8) | ✅ |
| S1-08 | Restringir rotas por perfil (`ADMINISTRADOR`, `COLETOR`, `DOADOR`) conforme regras de negócio | preventiva | alta | S1-07 | @NayelenMenezes | [#9](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/9) | ✅ |
| S1-09 | Criar exceções de domínio (`RecursoNaoEncontradoException`, `RegraNegocioException`) e o `@RestControllerAdvice` global com resposta de erro padronizada | perfectiva | média | S1-04 | @JuJubBz | [#10](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/10) | ✅ |
| S1-10 | Substituir os `throw new RuntimeException` e `orElseThrow()` sem argumento dos services pelas exceções de domínio | perfectiva | média | S1-09 | @JuJubBz | [#11](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/11) | ✅ |
| S1-11 | Tratar 401/403 do Spring Security em JSON no mesmo padrão do handler global; remover o `try/catch` do login | perfectiva | média | S1-07, S1-09 | @JuJubBz | [#12](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/12) | ✅ |
| S1-12 | Testes automatizados: expiração do token, rotas protegidas (401/403) e códigos HTTP do handler (404/400) | preventiva | média | S1-05, S1-08, S1-10 | @JuJubBz | [#13](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/13) | ✅ |
| S1-13 | Escrever relatório da sprint (`docs/sprints/sprint-01.md`) e criar Release `v0.1.0` | — (documentação) | — | todas | @Ianqrzz | [#14](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/14) | 🟦 |

### Ordem de execução sugerida

```
S1-01 ──▶ S1-02 ──▶ S1-04 (migração) ──┬──▶ S1-05 ─┬─▶ S1-07 ──▶ S1-08 ──┐
   │                                   ├──▶ S1-06  │                     ├──▶ S1-12 ──▶ S1-13
   └──▶ S1-03 (CI)                     └──▶ S1-09 ──┴──▶ S1-10 / S1-11 ───┘
```

- **S1-01 e S1-03** podem ser feitas em paralelo por pessoas diferentes.
- Depois da migração (**S1-04**), três frentes podem andar ao mesmo tempo: **JWT** (S1-05/06), **Exceções** (S1-09/10) e, em seguida, **Rotas** (S1-07/08).
- Para evitar conflitos de merge, quem pegar **S1-07/S1-08** e quem pegar **S1-11** devem combinar, pois ambos alteram `SecurityConfig.java`.

### Sugestão de divisão (4 pessoas)

| Frente | Tarefas |
|---|---|
| Setup e Qualidade | S1-01, S1-02, S1-03, S1-13 |
| Migração | S1-04 |
| Segurança | S1-05, S1-06, S1-07, S1-08 |
| Exceções e Testes | S1-09, S1-10, S1-11, S1-12 |

---

## Próximas sprints

_Adicionar aqui as tarefas das próximas sprints conforme o planejamento estratégico, seguindo o mesmo formato._

## Pedidos do front-end

Funcionalidades e correções pedidas pela equipe do front-end para continuar os testes de integração. Label no GitHub: `origem:frontend`.

> **Decisão necessária antes de FE-01 e FE-05:** o front espera erros no formato `{ "erro": "CODIGO", "mensagem": "..." }`, enquanto a #29 propõe `ProblemDetail`. Definir um formato único (ex.: `ProblemDetail` com as propriedades `erro` e `mensagem`) e avisar o front.

### Bloqueiam o front

| ID | Tarefa | Tipo de manutenção | Responsável | Issue | Status |
|---|---|---|---|---|---|
| FE-01 | Telefone único no cadastro e na edição (409 `TELEFONE_DUPLICADO`); validar nome (mín. 2) e telefone (10 ou 11 dígitos) no `PUT /api/usuarios/{id}` | corretiva | @Anriu | [#44](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/44) | ✅ |
| FE-02 | Campos `nome`, `numero` e `complemento` no endereço (entidade e DTOs) | perfectiva | @JuJubBz, @Ianqrzz | [#45](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/45) | ✅ |
| FE-03 | `PUT /api/agendamentos/{id}/recusar`: a coleta some de `/pendentes` só para o coletor que recusou | perfectiva | @Ianqrzz | [#46](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/46) | ✅ |
| FE-04 | Validação de coletores pelo administrador: status `PENDENTE`/`APROVADO`/`RECUSADO`, listagem por status, aprovar e recusar. **Não implementada nesta entrega** (ver relatório da Sprint 1). | perfectiva | | [#47](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/47) | ⬜ |
| FE-05 | Exclusão de conta: 409 `COLETAS_PENDENTES` com agendamentos ativos; exclusão lógica/anonimização com histórico | perfectiva | @Anriu | [#48](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/48) | ✅ |
| FE-06 | `GET /api/usuarios/me`: `dataCriacao` e, para coletor, `avaliacaoMedia`, `totalAvaliacoes`, `totalColetasConcluidas` | perfectiva | @Anriu | [#49](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/49) | ✅ |
| FE-07 | Recuperação de senha por e-mail (`recuperar-senha` e `redefinir-senha`); depende de definir o serviço de e-mail | perfectiva | @Ianqrzz | [#50](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/50) | ✅ |
| FE-11 | `GET /api/agendamentos/{id}/rota`: destino e contato do doador para a tela "Visualizar Rota" (404 inexistente, 403 se não for o coletor responsável) | perfectiva | @Ianqrzz | [#72](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/72) | ✅ |

### Já atendido

| Pedido | Onde |
|---|---|
| `PUT` e `DELETE /api/usuarios/{id}` só para a própria conta (403 para outro id) | #38 (`SecurityActor.requireSelfOrAdmin`). Falta o front confirmar o 403. |
| Coletor recebia 403 em `GET /api/agendamentos/pendentes` | #70 (PR #71) |

### Para depois (não bloqueiam; o front tem alternativa)

Ainda sem issue. Abrir quando entrarem em uma sprint.

| ID | Tarefa | Status |
|---|---|---|
| FE-08 | Alterar senha logado: `PUT /api/usuarios/me/senha` com `senhaAtual` e `novaSenha` | ⬜ |
| FE-09 | Preferência de notificações: `PATCH /api/usuarios/me/notificacoes` e campo `notificacoesAtivas` no `/me` | ⬜ |
| FE-10 | Foto de perfil: campo `avatarUrl` no usuário | ⬜ |

## Itens sem sprint definida

Achados registrados fora do escopo atual. Devem virar issue com a label `precisa-revisao`.

| ID    | Tarefa | Tipo de manutenção | Gravidade | Responsável | Issue                                                               | Status |
|-------|---|--------------------|-----------|---|---------------------------------------------------------------------|---|
| BL-01 | Conferir senha do admin em `data.sql`: o comentário diz `Admin@123`, mas o hash aparenta ser de outra senha | corretiva          | média     | @Anriu | [#15](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/15) | ✅ |
| BL-02 | Adicionar Bean Validation (`@NotBlank`, `@Email` etc.) nos DTOs de request e `@Valid` nos controllers | preventiva         | média     | @evandrolopes000777 | [#16](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/16) | ✅ |
| BL-03 | Corrigir `recuperarToken` do `SecurityFilter` para aceitar apenas cabeçalho no formato `Bearer <token>` | corretiva          | baixa     | @Anriu | [#17](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/17) | ✅ |
| BL-04 | Datas gravadas com LocalDateTime.now() ficam 3h adiantadas no Docker | corretiva          | media     | @JoaoRochaFerreira | [#19](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/19) | ✅ |
| BL-05 | 	@CrossOrigin("*") nos 4 controllers | corretiva          | media     | @JoaoRochaFerreira | [#20](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/20) | ✅ |
| BL-06 | Injeção de dependência por campo | perfectiva         | baixa     | @JoaoRochaFerreira | [#21](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/21) | ✅ |
| BL-07 | 	Collectors.toList() em vez de toList() | perfectiva         | baixa     | @JoaoRochaFerreira | [#22](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/22) | ✅ |
| BL-08 | @Transactional chamado via this | perfectiva         | baixa     | @JoaoRochaFerreira | [#23](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/23) | ✅ |
| BL-09 | Projeto não compila em JDK 23+.| adaptativa         | media     | @JoaoRochaFerreira | [#24](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/24) | ✅ |
| BL-10 | Igualdade das entidades ignora o id (`@Data` e `@EqualsAndHashCode`) | corretiva | média | @Ianqrzz | [#26](https://github.com/Ianqrzz/EcoCiclo-BackEnd-2026.2/issues/26) | ✅ |




