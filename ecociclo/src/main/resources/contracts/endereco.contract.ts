export interface EnderecoRequest {
  nome?: string;        // apelido, ex.: "Casa", "Trabalho" (máx. 60)
  logradouro: string;
  numero?: string;      // máx. 20
  complemento?: string; // máx. 120
  bairro: string;
  cidade: string;
  estado: string;
  cep: string;
  usuarioId?: string;
}

export interface EnderecoResponse {
  id: string;
  nome?: string;
  logradouro: string;
  numero?: string;
  complemento?: string;
  bairro: string;
  cidade: string;
  estado: string;
  cep: string;
  usuarioId?: string;
}

export interface EnderecoEndpoints {
  listar: string;
  buscarPorId: (id: string) => string;
  criar: string;
  criarParaUsuario: (usuarioId: string) => string;
  atualizar: (id: string) => string;
  deletar: (id: string) => string;
}

export const enderecoEndpoints: EnderecoEndpoints = {
  listar: "/api/enderecos",
  buscarPorId: (id) => `/api/enderecos/${id}`,
  criar: "/api/enderecos",
  criarParaUsuario: (usuarioId) => `/api/usuarios/${usuarioId}/enderecos`,
  atualizar: (id) => `/api/enderecos/${id}`,
  deletar: (id) => `/api/enderecos/${id}`,
};
