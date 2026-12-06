# Revalidação DAST do staging — 03/12/2026

## Execução

- **Base testada:** `main` em `b0ba7bb` (merge do PR #43).
- **Ambiente:** staging local isolado, com banco PostgreSQL próprio (`staging_postgres_data`). Não foi usado ambiente compartilhado.
- **Fluxo:** `ecociclo/security/dast/run-zap-scan.ps1`, que executa as verificações autenticadas BOLA e depois o OWASP ZAP API Scan.
- **OWASP ZAP:** versão 2.17.0; execução iniciada em 03/12/2026 às 22:53 BRT.

## Verificações BOLA e de entrada

**27 verificações aprovadas; 0 falhas.** Os cenários incluíram acesso a perfil, endereço, agendamento, doação, recompensa e resgate entre duas contas, tentativas de criar conta administrativa, SQL injection no login e entradas de texto acima dos limites.

As respostas observadas corresponderam ao esperado: acesso cruzado recusado com 403, entradas acima dos limites recusadas com 400 e tentativa de SQL injection no login recusada com 401. Os fluxos autorizados do proprietário também foram verificados.

## Resultado do OWASP ZAP

O scanner importou 11 operações da especificação OpenAPI e avaliou 169 URLs. Resultado: **118 PASS, 0 FAIL, nenhum achado médio ou alto**. O relatório contém um tipo de alerta baixo e três tipos informativos:

- **Baixo — `Unexpected Content-Type was returned`:** duas respostas a requisições inválidas vieram com `text/html` em vez de um tipo de conteúdo de API.
- **Informativos:** respostas 4xx, conteúdo não armazenável e variação por User-Agent.

O alerta baixo deve ser revisado pelo responsável pelo contrato de erros da API. Este PR apenas registra o resultado DAST; não altera o handler nem a política de respostas.

## Limitações e tratamento dos relatórios

O API Scan do ZAP não usa contexto JWT; os cenários de autorização autenticados são cobertos pelo pré-teste BOLA. A regra de XSS baseada no DOM foi ignorada por estar fora do escopo da especificação REST. A varredura não prova ausência de todas as vulnerabilidades; os fluxos específicos devem continuar sendo revisados conforme necessário.

Os relatórios brutos `zap-report.html`, `zap-report.json` e `bola-report.json` permanecem no diretório local ignorado pelo Git. Este resumo não contém credenciais nem dados de contas de teste.
