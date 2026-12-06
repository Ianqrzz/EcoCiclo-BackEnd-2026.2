# Erros da API

Este documento descreve o formato das respostas de erro da API e os status HTTP usados em cada caso. Ele segue a decisão registrada em [ADR 0001](adr/0001-problemdetail-para-erros.md).

## Formato do corpo de erro

Todas as respostas de erro usam o formato `application/problem+json` (RFC 9457).

| Campo | Tipo | Descrição |
|---|---|---|
| `title` | string | Resumo curto do tipo de erro, igual para todos os casos do mesmo status. |
| `status` | número | Código HTTP da resposta. |
| `detail` | string | Mensagem específica do erro, pensada para exibição ao usuário. |
| `instance` | string | Caminho da requisição que gerou o erro. |
| `errors` | objeto | Só aparece em erros de validação (400). Mapeia cada campo inválido para a sua mensagem. |

## Status HTTP usados

| Status | Quando acontece | Exemplo de `title` |
|---|---|---|
| 400 | Dados inválidos, violação de regra de negócio ou argumento inválido. | `Requisição inválida`, `Regra de negócio violada`, `Argumento inválido` |
| 404 | Recurso não encontrado pelo id informado. | `Recurso não encontrado` |
| 409 | A ação não pode ser feita no estado atual do recurso. | `Conflito de estado` |
| 500 | Erro inesperado no servidor. | `Erro interno` |
| 401 e 403 | Ainda não documentados aqui. Dependem das issues #12 e #32. | — |

## Exemplos

### 400: erro de validação

Requisição com `nota` fora do intervalo permitido:

```http
POST /avaliacoes
Content-Type: application/json

{ "nota": 6 }
```

Resposta:

```json
{
  "type": "about:blank",
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Os dados enviados são inválidos.",
  "instance": "/avaliacoes",
  "errors": {
    "nota": "deve ser menor ou igual a 5"
  }
}
```

### 404: recurso não encontrado

```json
{
  "type": "about:blank",
  "title": "Recurso não encontrado",
  "status": 404,
  "detail": "Agendamento não encontrado",
  "instance": "/agendamentos/3f2a8c1e-0000-0000-0000-000000000000"
}
```

### 409: conflito de estado

```json
{
  "type": "about:blank",
  "title": "Conflito de estado",
  "status": 409,
  "detail": "Só é possível aceitar agendamentos pendentes",
  "instance": "/agendamentos/3f2a8c1e-0000-0000-0000-000000000000/aceitar"
}
```

### 500: erro interno

```json
{
  "type": "about:blank",
  "title": "Erro interno",
  "status": 500,
  "detail": "Ocorreu um erro interno. Tente novamente mais tarde.",
  "instance": "/usuarios"
}
```

## Orientações para o front-end

- Use o `status` para decidir o tipo de tratamento (ex.: 404 volta para a lista, 409 avisa que o estado mudou).
- Mostre o `detail` ao usuário. Em erros de validação, mostre a mensagem de cada campo do objeto `errors` ao lado do campo correspondente.
- Não dependa do texto de `detail` para lógica. Ele pode ser ajustado sem aviso prévio. Se precisar diferenciar casos, use o status.
- Trate o 500 com uma mensagem genérica e permita tentar de novo. Os detalhes técnicos ficam no log do servidor.
