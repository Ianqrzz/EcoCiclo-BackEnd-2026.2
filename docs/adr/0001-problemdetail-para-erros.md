# ADR 0001: Usar ProblemDetail (RFC 9457) para respostas de erro

- **Status:** Aceita
- **Data:** 2026-12-03
- **Issue:** #10

## Contexto

Antes desta decisão, cada endpoint devolvia erros de um jeito diferente: alguns retornavam texto puro, outros objetos montados na mão e outros caíam no erro padrão do Spring. Isso dificultava o tratamento no front-end, que precisava de lógica específica por endpoint para mostrar mensagens de erro.

## Decisão

Todas as respostas de erro da API usam o formato `ProblemDetail`, definido pela RFC 9457 e suportado nativamente pelo Spring 6 (Spring Boot 3.x).

- A classe `GlobalExceptionHandler`, anotada com `@RestControllerAdvice` e estendendo `ResponseEntityExceptionHandler`, centraliza o tratamento.
- Cada exceção de domínio tem um mapeamento fixo para um status HTTP:

| Exceção | Status |
|---|---|
| `RecursoNaoEncontradoException` | 404 |
| `ConflitoException` | 409 |
| `RegraNegocioException` | 400 |
| `IllegalArgumentException` | 400 |
| `MethodArgumentNotValidException` (validação `@Valid`) | 400, com o campo `errors` |
| Qualquer outra exceção | 500, com mensagem genérica |

- `AccessDeniedException` não é tratada pelo handler. Ela é relançada para o Spring Security, que responde 401 ou 403.
- Erros de servidor (500) são registrados no log com a stack trace completa. A resposta ao cliente nunca expõe detalhes internos.

## Alternativas consideradas

- **Objeto de erro próprio** (ex.: `{ "erro": "...", "codigo": 404 }`): exigiria manutenção de um formato customizado e não seria reconhecido por ferramentas padrão.
- **Manter o tratamento espalhado nos controllers** (`try/catch` em cada endpoint): duplicaria código e deixaria os formatos inconsistentes.
- **Deixar o padrão do Spring Boot** (`/error`): não traz campos suficientes para o front-end e expõe a estrutura interna em alguns casos.

## Consequências

- **Positivas:**
  - Um único formato de erro para todos os endpoints.
  - Mapeamento de exceção para status em um só lugar.
  - Mensagens de erro de validação são padronizadas no campo `errors`.
- **Negativas e riscos:**
  - Os services precisam lançar exceções de domínio em vez de `RuntimeException` genérica. Isso é feito na #30.
  - A migração para o Spring Boot 4 (issue #5) pode alterar a assinatura de `handleMethodArgumentNotValid` e de outros métodos herdados de `ResponseEntityExceptionHandler`. Esse ponto deve ser revisado na migração.
  - Os status 401 e 403 ainda não estão documentados em `docs/API_ERROS.md`, porque dependem das issues #12 e #32.
