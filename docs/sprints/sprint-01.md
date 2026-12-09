# Relatório da Sprint 1: EcoCiclo Back-End

| Item | Valor |
|---|---|
| **Período planejado** | 27/10/2026 a 08/11/2026 |
| **Encerramento** | 09/12/2026 (prazo prorrogado) |
| **Foco** | Setup, tratamento de exceções e segurança crítica |
| **Commit de referência** | `bb47941` (merge do PR #80) |
| **Release** | `v0.1.0` (ver seção 9) |
| **Backlog** | [BACKLOG.md](../BACKLOG.md) |
| **Issue** | #14 (S1-13) |

---

## 1. Resumo

A sprint entregou 11 das 13 tarefas planejadas. A S1-13 é este relatório e a S1-04 (migração para Spring Boot 4) ficou para a próxima sprint.

Além do plano, a equipe atendeu a 7 pedidos do front-end (FE-01 a FE-03, FE-05 a FE-07 e FE-11), corrigiu um bug de permissão e fechou 10 itens do backlog (BL-01 a BL-10). No total, foram **38 pull requests mesclados** e **38 issues fechadas**.

Resultado na qualidade (SonarCloud): de 5 vulnerabilidades e cobertura 0% no baseline para **0 vulnerabilidades, 0 bugs e cobertura 72,8%**, com o Quality Gate aprovado.

---

## 2. Entregas planejadas

| ID | Tarefa | Issue | PR | Responsável | Status |
|---|---|---|---|---|---|
| S1-01 | Configuração do GitHub (labels, milestone, template de PR, processo) | #2 | #18 | @Ianqrzz | ✅ |
| S1-02 | Baseline de qualidade e tag `v0.0-baseline` | #3 | #25 | @Ianqrzz | ✅ |
| S1-03 | CI com build, testes, JaCoCo e SonarQube Cloud | #4 | #27 | @Ianqrzz | ✅ |
| S1-04 | Migração para Spring Boot 4 | #5 | | | ⬜ próxima sprint |
| S1-05 | Expiração do JWT em UTC (`Instant`) | #6 | #34 | @Anriu | ✅ |
| S1-06 | Segredo JWT forte, só por variável de ambiente | #7 | #35 | @Anriu | ✅ |
| S1-07 | Reativar autenticação (`authenticated()` nas rotas protegidas) | #8 | #40 | @evandrolopes000777 | ✅ |
| S1-08 | Rotas e recursos restritos por perfil | #9 | #76 | @NayelenMenezes | ✅ |
| S1-09 | Exceções de domínio e `@RestControllerAdvice` global (ProblemDetail) | #10 | #52, #58 | @JuJubBz | ✅ |
| S1-10 | Fim dos `RuntimeException` genéricos nos services | #11 | #51, #53 | @JuJubBz | ✅ |
| S1-11 | 401/403 em JSON e login sem `try/catch` | #12 | #54 | @JuJubBz | ✅ |
| S1-12 | Testes de token, rotas protegidas e handler de exceções | #13 | #55 | @JuJubBz | ✅ |
| S1-13 | Relatório da sprint e release | #14 | este PR | @Ianqrzz | 🟦 |

---

## 3. Entregas além do plano

### Itens do backlog (BL)

| ID | Tarefa | Issue | PR | Responsável |
|---|---|---|---|---|
| BL-01 | Hash BCrypt da senha padrão do admin corrigido | #15 | #37 | @Anriu |
| BL-02 | Bean Validation nos DTOs de request | #16 | #41 | @evandrolopes000777 |
| BL-03 | `SecurityFilter` aceita só o formato `Bearer <token>` | #17 | #36 | @Anriu |
| BL-04 | `Clock` com fuso de Brasília no lugar de `LocalDateTime.now()` | #19 | #80 | @JoaoRochaFerreira |
| BL-05 | CORS por variável de ambiente, sem `@CrossOrigin("*")` | #20 | #79 | @JoaoRochaFerreira |
| BL-06 | Injeção por construtor no lugar de `@Autowired` em campo | #21 | #75 | @JoaoRochaFerreira |
| BL-07 | `Stream.toList()` no lugar de `Collectors.toList()` | #22 | #69 | @JoaoRochaFerreira |
| BL-08 | `@Transactional` sem chamada via `this` | #23 | #74 | @JoaoRochaFerreira |
| BL-09 | Compila em JDK 23+ (Lombok em `annotationProcessorPaths`) | #24 | #78 | @JoaoRochaFerreira |
| BL-10 | Igualdade das entidades pelo id | #26 | #28 | @Ianqrzz |

### Pedidos do front-end (FE)

| ID | Tarefa | Issue | PR | Responsável |
|---|---|---|---|---|
| FE-01 | Telefone único (409 `TELEFONE_DUPLICADO`) e validação de nome/telefone | #44 | #61 | @Anriu |
| FE-02 | `nome`, `numero` e `complemento` no endereço | #45 | #57, #66 | @JuJubBz, @Ianqrzz |
| FE-03 | Coletor recusa coleta pendente (`PUT /api/agendamentos/{id}/recusar`) | #46 | #77 | @Ianqrzz |
| FE-05 | Exclusão de conta com bloqueio por coletas pendentes e anonimização | #48 | #62 | @Anriu |
| FE-06 | `dataCriacao` e estatísticas do coletor em `GET /api/usuarios/me` | #49 | #63 | @Anriu |
| FE-07 | Recuperação de senha por e-mail (código de 6 dígitos) | #50 | #67 | @Ianqrzz |
| FE-11 | Rota da coleta (`GET /api/agendamentos/{id}/rota`) | #72 | #73 | @Ianqrzz |

Também foi corrigido o bug #70 (coletor recebia 403 em `GET /api/agendamentos/pendentes`, PR #71) e a análise de acesso entre contas (#38, PR #42).

### Segurança e verificação

- **BOLA** (acesso a recursos de outras contas): #38 e PR #42.
- **DAST** (03/12/2026, `main` em `b0ba7bb`): 27 verificações BOLA e de entrada aprovadas, 0 falhas; OWASP ZAP com 118 PASS, 0 FAIL e nenhum achado médio ou alto. Detalhes em [relatorio-dast-2026-12-03.md](../seguranca/relatorio-dast-2026-12-03.md). A varredura **não foi repetida** depois dos PRs #76 a #80.
- **ADR 0001**: [formato de erros com ProblemDetail](../adr/0001-problemdetail-para-erros.md), com o catálogo em [API_ERROS.md](../API_ERROS.md).

---

## 4. Qualidade: baseline x atual (SonarQube Cloud)

Baseline em [qualidade/baseline.md](../qualidade/baseline.md) (19/11/2026, tag `v0.0-baseline`). Valores atuais lidos do painel em 09/12/2026.

| Métrica | Baseline | Atual |
|---|---|---|
| Vulnerabilidades | 5 | **0** |
| Nota de Security | D | **A** |
| Bugs / issues de Reliability | 7 | **0** |
| Code smells | 53 | 43 |
| Total de issues | 58 | 43 |
| Dívida técnica | 683 min | 559 min |
| Cobertura de testes | 0,0% (não medida) | **72,8%** |
| Duplicação | 0,0% | 0,0% |
| Linhas de código | 2.289 | 3.219 |
| Quality Gate | não calculado | **aprovado** |

- O código cresceu 41% (novas funcionalidades) e os code smells caíram 19%. Em densidade, de 23 para 13 smells por mil linhas.
- No Quality Gate, a cobertura do código novo está em 82,6% (mínimo de 80%).
- Há **89 casos de teste** (`@Test`) em 19 classes, rodados a cada PR pelo CI.

---

## 5. Contribuições (PRs mesclados)

| Pessoa (GitHub) | PRs |
|---|---|
| @Ianqrzz | 12 |
| @Anriu | 7 |
| @JuJubBz | 7 |
| @JoaoRochaFerreira | 6 |
| @evandrolopes000777 | 5 |
| @NayelenMenezes | 1 |
| **Total** | **38** |

---

## 6. Decisões

| Decisão | Justificativa |
|---|---|
| **S1-04 (Spring Boot 4) fica para a próxima sprint** | A sprint priorizou segurança, tratamento de erros e os pedidos do front-end. A migração altera dependências centrais (Spring Security 7, Jackson 3) e arriscaria regressões perto da entrega. A issue #5 continua aberta. |
| **FE-04 (validação de coletores pelo administrador, #47) não implementada** | A equipe considerou que não é necessária para esta entrega. A funcionalidade mexe em cadastro, login, listagem e aceite de coletas, e o front não tem tela correspondente. Pode voltar como melhoria: o coletor acessa endereço e telefone do doador, então uma aprovação prévia tem valor de segurança. |
| **Erros no formato ProblemDetail com `erro` e `mensagem`** | Atende ao que o front esperava e segue o padrão do Spring. Registrado no ADR 0001. |
| **Recusa de coleta em tabela própria** (`tb_recusas_agendamento`) | A coleta continua `PENDENTE` para os outros coletores e some só para quem recusou. |

---

## 7. Problemas e lições

- **Conflitos entre PRs paralelos.** Dois PRs criaram versões diferentes de `RegraNegocioException` e do tratador de erros; foi preciso unificar (#65, #68). Lição: combinar quem mexe em `SecurityConfig`, no handler global e nas exceções antes de abrir PRs.
- **Quality Gate reprovado por cobertura do código novo (78%, mínimo 80%).** Resolvido com testes adicionais. Lição: medir a cobertura localmente antes do PR.
- **Backlog desatualizado.** Várias issues e linhas do backlog continuaram abertas depois de entregues. Lição: atualizar status e fechar a issue no mesmo momento do merge.
- **Compilação no IDE sem o Lombok** (processamento de anotações desligado). A BL-09 (#78) declarou o Lombok em `annotationProcessorPaths` e o build passou a compilar em JDK 23+.

---

## 8. Pendências e próximos passos

| Item | Observação |
|---|---|
| S1-04: migração para Spring Boot 4 (#5) | Escrever o ADR antes de começar. |
| FE-04: validação de coletores (#47) | Reavaliar com o front. |
| FE-08, FE-09 e FE-10 (trocar senha logado, notificações, foto de perfil) | Sem issue; o front tem alternativa. |
| Relações JPA ainda `EAGER` (9 `@ManyToOne`/`@OneToOne`) | Troca para `LAZY` em andamento, testada localmente em 33 requisições; entra na próxima entrega. |
| Repetir a varredura DAST | A última foi em 03/12, antes dos PRs #76 a #80. |
| Testes de arquitetura (ArchUnit) | Ainda não existem. |
| `/actuator/health` retorna 503 sem servidor de e-mail configurado | Relevante se o deploy usar essa rota para checar a saúde da aplicação. |

---

## 9. Release

A tag e a Release `v0.1.0 — Sprint 1` serão criadas na `main` depois do merge deste relatório, com o resumo das seções 2 e 3 como descrição.
