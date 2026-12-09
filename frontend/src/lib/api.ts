const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL?.trim() || '/api').replace(/\/+$/, '');


async function apiFetch(input: RequestInfo | URL, init: RequestInit = {}): Promise<Response> {
  const headers = new Headers(init.headers);
  const token = localStorage.getItem('auth_token');
  if (token) headers.set('Authorization', `Bearer ${token}`);
  const response = await fetch(input, { ...init, headers });
  if (response.status === 401 && !String(input).includes('/auth/login')) {
    localStorage.removeItem('auth_token');
    localStorage.removeItem('user_info');
    window.dispatchEvent(new Event('session-expired'));
  }
  if (response.status === 403) window.dispatchEvent(new Event('permissions-changed'));
  return response;
}

export interface Conta {
  idMembroResponsavel?: number | null;
  nomeMembroResponsavel?: string;
  id: number;
  nome: string;
  banco: string;
  agencia?: string;
  numeroConta?: string;
  tipoConta?: string;
  saldoInicial?: string;
  saldoAtual?: string;
  ativa?: boolean;
}

export type ContaPayload = Omit<Conta, 'id' | 'saldoAtual'>;

export const TIPOS_CONTA = ['CORRENTE', 'POUPANCA', 'SALARIO', 'INVESTIMENTO'] as const;
export type TipoConta = (typeof TIPOS_CONTA)[number];

const TIPO_CONTA_LABELS: Record<TipoConta, string> = {
  CORRENTE: 'Corrente',
  POUPANCA: 'Poupança',
  SALARIO: 'Salário',
  INVESTIMENTO: 'Investimento',
};

export function tipoContaLabel(tipo?: string): string {
  if (!tipo) return '—';
  return TIPO_CONTA_LABELS[tipo as TipoConta] ?? tipo;
}

export interface Categoria {
  idCategoriaPai?: number | null;
  nomeCategoriaPai?: string;
  id: number;
  nome: string;
  descricao?: string;
  ativa?: boolean;
  tipo?: 'RECEITA' | 'DESPESA' | 'AMBOS';
  icone?: string;
  cor?: string;
  idGrupoFamiliar?: number;
}

export interface TransacaoOfxPreview {
  fitId: string;
  descricao: string;
  valor: number;
  data: string;
  tipo: 'RECEITA' | 'DESPESA';
  idCategoria?: number;
}

export interface PreviewOfx {
  nomeArquivo: string;
  transacoes: TransacaoOfxPreview[];
  totalReceitas: number;
  totalDespesas: number;
}

export interface ResultadoImportacaoOfx {
  arquivoId: number;
  nomeArquivo: string;
  quantidadeReceitas: number;
  quantidadeDespesas: number;
  mensagem: string;
  quantidadeDuplicadas?: number;
}

const OFX_FORM_USUARIO = '123123123';

function buildOfxFormData(file: File, idConta: number): FormData {
  const formData = new FormData();
  formData.append('fileUpload', file);
  formData.append('idConta', String(idConta));
  formData.append('usuario', OFX_FORM_USUARIO);
  return formData;
}

async function parseErrorResponse(response: Response, fallback: string): Promise<string> {
  const text = await response.text();
  if (!text) return fallback;

  try {
    const json = JSON.parse(text);
    if (typeof json === 'string') return json;
    if (typeof json.message === 'string') return json.message;
    if (typeof json.mensagem === 'string') return json.mensagem;
  } catch {
    // response body is plain text
  }

  return text;
}

export async function listarContas(ativa?: boolean): Promise<Conta[]> {
  const url = new URL(`${API_BASE_URL}/contas/`, window.location.origin);
  if (ativa !== undefined) {
    url.searchParams.set('ativa', String(ativa));
  }

  const response = await apiFetch(url.toString());

  if (!response.ok) {
    throw new Error('Não foi possível carregar as contas.');
  }

  return response.json();
}

export async function buscarContaPorId(id: number): Promise<Conta> {
  const response = await apiFetch(`${API_BASE_URL}/contas/${id}`);

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Conta não encontrada.'));
  }

  return response.json();
}

export async function criarConta(conta: ContaPayload): Promise<Conta> {
  const response = await apiFetch(`${API_BASE_URL}/contas/`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(conta),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível cadastrar a conta.'));
  }

  return response.json();
}

export async function atualizarConta(id: number, conta: ContaPayload): Promise<Conta> {
  const response = await apiFetch(`${API_BASE_URL}/contas/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(conta),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível atualizar a conta.'));
  }

  return response.json();
}

export async function listarCategorias(): Promise<Categoria[]> {
  const response = await apiFetch(`${API_BASE_URL}/categorias/`);

  if (!response.ok) {
    throw new Error('Não foi possível carregar as categorias.');
  }

  return response.json();
}

export async function deletarCategoria(id: number): Promise<void> {
  const response = await apiFetch(`${API_BASE_URL}/categorias/${id}`, {
    method: 'DELETE',
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível excluir a categoria.'));
  }
}

export type CategoriaPayload = Omit<Categoria, 'id'>;

export async function buscarCategoriaPorId(id: number): Promise<Categoria> {
  const response = await apiFetch(`${API_BASE_URL}/categorias/${id}`);

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Categoria não encontrada.'));
  }

  return response.json();
}

export async function criarCategoria(categoria: CategoriaPayload): Promise<Categoria> {
  const response = await apiFetch(`${API_BASE_URL}/categorias/`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(categoria),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível cadastrar a categoria.'));
  }

  return response.json();
}

export async function atualizarCategoria(id: number, categoria: CategoriaPayload): Promise<Categoria> {
  const response = await apiFetch(`${API_BASE_URL}/categorias/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(categoria),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível atualizar a categoria.'));
  }

  return response.json();
}


export async function previewOfx(file: File, idConta: number): Promise<PreviewOfx> {
  const response = await apiFetch(`${API_BASE_URL}/ofx/preview`, {
    method: 'POST',
    body: buildOfxFormData(file, idConta),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível processar o arquivo OFX.'));
  }

  return response.json();
}

export async function importarOfx(file: File, idConta: number): Promise<ResultadoImportacaoOfx> {
  const response = await apiFetch(`${API_BASE_URL}/ofx/upload`, {
    method: 'POST',
    body: buildOfxFormData(file, idConta),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível importar o arquivo OFX.'));
  }

  return response.json();
}

export function parseSaldo(value?: string): number {
  if (!value) return 0;
  const normalized = value.replace(',', '.');
  const parsed = Number(normalized);
  return Number.isFinite(parsed) ? parsed : 0;
}

export function formatContaLabel(conta: Conta): string {
  const suffix = conta.ativa === false ? ' (Inativa)' : '';
  return `${conta.nome} - ${conta.banco}${suffix}`;
}

export function isOfxFile(file: File): boolean {
  const name = file.name.toLowerCase();
  return name.endsWith('.ofx') || name.endsWith('.qfx');
}

export interface Transferencia {
  id: number;
  idContaOrigem: number;
  idContaDestino: number;
  nomeContaOrigem?: string;
  nomeContaDestino?: string;
  valor: number;
  dataTransferencia: string;
  descricao?: string;
  ativa?: boolean;
}

export type TransferenciaPayload = Omit<
  Transferencia,
  'id' | 'nomeContaOrigem' | 'nomeContaDestino'
>;

export async function listarTransferencias(): Promise<Transferencia[]> {
  const response = await apiFetch(`${API_BASE_URL}/transferencias/`);

  if (!response.ok) {
    throw new Error('Não foi possível carregar as transferências.');
  }

  return response.json();
}

export async function buscarTransferenciaPorId(id: number): Promise<Transferencia> {
  const response = await apiFetch(`${API_BASE_URL}/transferencias/${id}`);

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Transferência não encontrada.'));
  }

  return response.json();
}

export async function criarTransferencia(transferencia: TransferenciaPayload): Promise<Transferencia> {
  const response = await apiFetch(`${API_BASE_URL}/transferencias/`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(transferencia),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível cadastrar a transferência.'));
  }

  return response.json();
}

export async function atualizarTransferencia(
  id: number,
  transferencia: TransferenciaPayload,
): Promise<Transferencia> {
  const response = await apiFetch(`${API_BASE_URL}/transferencias/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(transferencia),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível atualizar a transferência.'));
  }

  return response.json();
}

export async function deletarTransferencia(id: number): Promise<void> {
  const response = await apiFetch(`${API_BASE_URL}/transferencias/${id}`, {
    method: 'DELETE',
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível excluir a transferência.'));
  }
}

export function toDatetimeLocalValue(iso?: string): string {
  if (!iso) return '';
  const match = iso.match(/^(\d{4}-\d{2}-\d{2}T\d{2}:\d{2})/);
  if (match) return match[1];
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function fromDatetimeLocalValue(value: string): string {
  if (!value) return '';
  return value.length === 16 ? `${value}:00` : value;
}

export function formatTransferenciaData(iso?: string): string {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(d);
}

export interface MembroFamilia {
  id?: number;
  idGrupoFamiliar: number;
  idUsuario?: number;
  nome: string;
  papelFinanceiro: string; // 'PROVEDOR_PRINCIPAL' | 'CO_PROVEDOR' | 'DEPENDENTE'
  rendaMensal?: number;
  orcamentoMensal?: number;
  dataNascimento?: string;
  tipoPessoa?: string;
  cpf?: string;
  cnpj?: string;
  ativo?: boolean;
}

export interface Lancamento {
  id?: number;
  idGrupoFamiliar: number;
  idUsuarioCriador?: number;
  idConta: number;
  nomeConta?: string;
  idCategoria: number;
  nomeCategoria?: string;
  idMembro?: number;
  nomeMembro?: string;
  idEntidadeExterna?: number;
  nomeEntidadeExterna?: string;
  idNotaFiscal?: number;
  tipo: 'RECEITA' | 'DESPESA';
  descricao: string;
  valorBruto: number;
  valorLiquido: number;
  dataTransacao: string;
  dataCadastro?: string;
  fitId?: string;
  status?: string; // 'PENDENTE' | 'CONFIRMADO' | 'CANCELADO' | 'CONCILIADO'
  recorrente?: boolean;
}

export function grupoFamiliarAtual(): number {
  try { return JSON.parse(localStorage.getItem('user_info') || '{}').idGrupoFamiliar ?? 0; }
  catch { return 0; }
}

export interface TokenAcessoDTO {
  token: string;
  usuario: {
    id: number;
    idPerfil: number;
    nomePerfil: string;
    permissoes: string[];
    nome: string;
    email: string;
    papel: string;
    status: string;
    ativo: boolean;
    dataCriacao: string;
    ultimoAcesso: string;
    idGrupoFamiliar: number;
    nomeGrupoFamiliar: string;
    superAdmin?: boolean;
  };
}

export interface CadastroUsuarioDTO {
  idPerfil?: number;
  nome: string;
  email: string;
  senha?: string;
  confirmacaoSenha?: string;
  nomeGrupoFamiliar?: string;
  codigoConvite?: string;
}

export async function registrarUsuario(usuario: CadastroUsuarioDTO): Promise<{ id: number; nome: string; email: string }> {
  const response = await apiFetch(`${API_BASE_URL}/auth/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(usuario),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível cadastrar usuário.'));
  }

  return response.json();
}

export async function solicitarRecuperacaoSenha(email: string): Promise<{ mensagem: string }> {
  const response = await apiFetch(`${API_BASE_URL}/auth/forgot-password`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email }),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível solicitar a recuperação de senha.'));
  }

  return response.json();
}

export async function redefinirSenha(token: string, novaSenha: string): Promise<{ mensagem: string }> {
  const response = await apiFetch(`${API_BASE_URL}/auth/reset-password`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ token, novaSenha }),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível redefinir a senha.'));
  }

  return response.json();
}

export async function login(email: string, senha: string): Promise<TokenAcessoDTO> {
  const response = await apiFetch(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, senha }),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível fazer login.'));
  }

  return response.json();
}

export async function listarMembros(idGrupo: number): Promise<MembroFamilia[]> {
  const response = await apiFetch(`${API_BASE_URL}/membros?idGrupo=${idGrupo}`);

  if (!response.ok) {
    throw new Error('Não foi possível carregar os membros da família.');
  }

  return response.json();
}

export async function buscarMembroPorId(id: number): Promise<MembroFamilia> {
  const response = await apiFetch(`${API_BASE_URL}/membros/${id}`);

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Membro não encontrado.'));
  }

  return response.json();
}

export async function criarMembro(membro: Omit<MembroFamilia, 'id'>): Promise<MembroFamilia> {
  const response = await apiFetch(`${API_BASE_URL}/membros`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(membro),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível cadastrar o membro.'));
  }

  return response.json();
}

export async function atualizarMembro(id: number, membro: Omit<MembroFamilia, 'id'>): Promise<MembroFamilia> {
  const response = await apiFetch(`${API_BASE_URL}/membros/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(membro),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível atualizar o membro.'));
  }

  return response.json();
}

export async function deletarMembro(id: number): Promise<void> {
  const response = await apiFetch(`${API_BASE_URL}/membros/${id}`, {
    method: 'DELETE',
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível desativar o membro.'));
  }
}

export async function listarLancamentos(idGrupo: number, tipo?: 'RECEITA' | 'DESPESA'): Promise<Lancamento[]> {
  const url = new URL(`${API_BASE_URL}/lancamentos`, window.location.origin);
  url.searchParams.set('idGrupo', String(idGrupo));
  if (tipo) {
    url.searchParams.set('tipo', tipo);
  }

  const response = await apiFetch(url.toString());

  if (!response.ok) {
    throw new Error('Não foi possível carregar os lançamentos.');
  }

  return response.json();
}

export async function buscarLancamentoPorId(id: number): Promise<Lancamento> {
  const response = await apiFetch(`${API_BASE_URL}/lancamentos/${id}`);

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Lançamento não encontrado.'));
  }

  return response.json();
}

export async function criarLancamento(lancamento: Omit<Lancamento, 'id'>): Promise<Lancamento> {
  const response = await apiFetch(`${API_BASE_URL}/lancamentos`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(lancamento),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível cadastrar o lançamento.'));
  }

  return response.json();
}

export async function atualizarLancamento(id: number, lancamento: Omit<Lancamento, 'id'>): Promise<Lancamento> {
  const response = await apiFetch(`${API_BASE_URL}/lancamentos/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(lancamento),
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível atualizar o lançamento.'));
  }

  return response.json();
}

export async function deletarLancamento(id: number): Promise<void> {
  const response = await apiFetch(`${API_BASE_URL}/lancamentos/${id}`, {
    method: 'DELETE',
  });

  if (!response.ok) {
    throw new Error(await parseErrorResponse(response, 'Não foi possível excluir o lançamento.'));
  }
}


export type Usuario = TokenAcessoDTO['usuario'];

export async function listarUsuarios(): Promise<Usuario[]> {
  const response = await apiFetch(`${API_BASE_URL}/usuarios`);
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível carregar os usuários.'));
  return response.json();
}

export async function buscarUsuarioPorId(id: number): Promise<Usuario> {
  const response = await apiFetch(`${API_BASE_URL}/usuarios/${id}`);
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Usuário não encontrado.'));
  return response.json();
}

export async function atualizarUsuario(id: number, usuario: CadastroUsuarioDTO): Promise<Usuario> {
  const response = await apiFetch(`${API_BASE_URL}/usuarios/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(usuario),
  });
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível atualizar o usuário.'));
  return response.json();
}

export interface Perfil {
  id: number;
  nome: string;
  descricao: string;
  ativo: boolean;
  protegido: boolean;
  permissoes: string[];
}
export type PerfilPayload = Omit<Perfil, 'id' | 'protegido'>;

async function jsonApi<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await apiFetch(`${API_BASE_URL}${path}`, init);
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível concluir a operação.'));
  return response.status === 204 ? undefined as T : response.json();
}
export const listarPerfis = () => jsonApi<Perfil[]>('/perfis');
export const opcoesPerfis = () => jsonApi<Perfil[]>('/perfis/opcoes');
export const buscarPerfil = (id: number) => jsonApi<Perfil>(`/perfis/${id}`);
export const listarPermissoes = () => jsonApi<string[]>('/perfis/permissoes');
export const salvarPerfil = (perfil: PerfilPayload, id?: number) => jsonApi<Perfil>(id == null ? '/perfis' : `/perfis/${id}`, {
  method: id == null ? 'POST' : 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(perfil),
});
export const excluirPerfil = (id: number) => jsonApi<void>(`/perfis/${id}`, { method: 'DELETE' });
export const criarUsuarioInterno = (usuario: CadastroUsuarioDTO) => jsonApi<Usuario>('/usuarios', {
  method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(usuario),
});
export const usuarioAtual = () => jsonApi<Usuario>('/auth/me');
export const encerrarSessao = () => jsonApi<void>('/auth/logout', { method: 'POST' });

export interface MinhaContaPayload {
  nome: string;
  email: string;
  senhaAtual?: string;
  novaSenha?: string;
  confirmacaoSenha?: string;
}
export const salvarMinhaConta = (conta: MinhaContaPayload) => jsonApi<Usuario>('/auth/me', {
  method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(conta),
});

export interface MembroOpcaoConta { id: number; nome: string; }
export const listarResponsaveisConta = () => jsonApi<MembroOpcaoConta[]>('/membros/opcoes-contas');

export interface LivroMovimentacao {
  id: number;
  idGrupoFamiliar?: number;
  idConta?: number;
  nomeConta?: string;
  idLancamento?: number;
  descricaoLancamento?: string;
  tipoLancamento?: string;
  idUsuarioCriador?: number;
  nomeUsuarioCriador?: string;
  dataMovimentacao: string;
  valor: string;
  nome?: string;
  descricao?: string;
  tipoMovimentacao: string;
  dataCadastro?: string;
}
export const listarLivroMovimentacao = () => jsonApi<LivroMovimentacao[]>('/movimentacoes/');

// ---- Administração da plataforma (somente super admin) ----

export interface FamiliaPlataforma {
  id: number;
  nome: string;
  plano?: string | null;
  ativo: boolean;
  dataCriacao: string;
  usuarios: number;
  contas: number;
  lancamentos: number;
  ultimoAcesso?: string | null;
  administradores: string[];
}

export interface UsuarioPlataforma {
  id: number;
  nome: string;
  email: string;
  perfil: string;
  status: string;
  ativo: boolean;
  superAdmin: boolean;
  dataCriacao: string;
  ultimoAcesso?: string | null;
}

export async function listarFamiliasPlataforma(): Promise<FamiliaPlataforma[]> {
  const response = await apiFetch(`${API_BASE_URL}/admin/familias`);
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível carregar as famílias.'));
  return response.json();
}

export async function listarUsuariosFamiliaPlataforma(idFamilia: number): Promise<UsuarioPlataforma[]> {
  const response = await apiFetch(`${API_BASE_URL}/admin/familias/${idFamilia}/usuarios`);
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível carregar os usuários da família.'));
  return response.json();
}

export async function alterarStatusFamiliaPlataforma(idFamilia: number, ativo: boolean): Promise<void> {
  const response = await apiFetch(`${API_BASE_URL}/admin/familias/${idFamilia}/status`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ativo }),
  });
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível alterar a família.'));
}

export async function alterarStatusUsuarioPlataforma(idUsuario: number, ativo: boolean): Promise<UsuarioPlataforma> {
  const response = await apiFetch(`${API_BASE_URL}/admin/usuarios/${idUsuario}/status`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ ativo }),
  });
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível alterar o usuário.'));
  return response.json();
}

export async function alterarSuperAdminPlataforma(idUsuario: number, superAdmin: boolean): Promise<UsuarioPlataforma> {
  const response = await apiFetch(`${API_BASE_URL}/admin/usuarios/${idUsuario}/super-admin`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ superAdmin }),
  });
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível alterar o acesso de administrador.'));
  return response.json();
}

export async function enviarRecuperacaoSenhaPlataforma(idUsuario: number): Promise<{ mensagem: string }> {
  const response = await apiFetch(`${API_BASE_URL}/admin/usuarios/${idUsuario}/recuperacao-senha`, { method: 'POST' });
  if (!response.ok) throw new Error(await parseErrorResponse(response, 'Não foi possível enviar a redefinição de senha.'));
  return response.json();
}
