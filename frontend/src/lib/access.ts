import { Screen } from '../types';
import { Usuario } from './api';

export function sessaoAtual(): Usuario | null {
  if (!localStorage.getItem('auth_token')) return null;
  try { return JSON.parse(localStorage.getItem('user_info') || 'null'); }
  catch { return null; }
}
export function pode(permissao: string): boolean {
  return sessaoAtual()?.permissoes?.includes(permissao) ?? false;
}
const grupos: Record<string, string[]> = {
  dashboard: ['dashboard'],
  usuarios: ['user_list', 'user_form'],
  perfis: ['profile_list', 'profile_form'],
  contas: ['accounts', 'account_list', 'account_form', 'register_account'],
  categorias: ['categories', 'category_list', 'category_form', 'register_category'],
  lancamentos: ['livro_movimentacao', 'ledger', 'ledger_book', 'income_list', 'expense_list', 'register', 'register_income', 'register_expense', 'maintain_transaction', 'transaction_detail'],
  transferencias: ['transfer_list', 'transfer_form'],
  familia: ['family', 'family_structure', 'providers', 'dependents', 'add_family_member'],
  pessoas: ['entities'],
  importacoes: ['import_ofx', 'import_invoice'],
  relatorios: ['reports', 'ledger_print_preview'],
  configuracoes: ['notification_settings', 'general_settings'],
};
const escrita = new Set(['user_form', 'account_form', 'register_account', 'category_form', 'register_category', 'register', 'register_income', 'register_expense', 'maintain_transaction', 'transfer_form', 'add_family_member']);
export function podeAcessarTela(screen: Screen): boolean {
  if (screen === 'account_settings' || screen === 'account_security') return !!sessaoAtual();
  if (screen === 'platform_admin') return sessaoAtual()?.superAdmin === true;
  const modulo = Object.entries(grupos).find(([, screens]) => screens.includes(screen))?.[0];
  return !!modulo && pode(`${modulo}:${escrita.has(screen) ? 'escrever' : 'ler'}`);
}
export const MODULOS: Record<string, string> = {
  dashboard: 'Dashboard', usuarios: 'Usuários', perfis: 'Perfis', contas: 'Contas', categorias: 'Categorias',
  lancamentos: 'Receitas, despesas, razão e livro de movimentação', transferencias: 'Transferências', familia: 'Família', pessoas: 'Pessoas',
  importacoes: 'Notas fiscais e OFX', relatorios: 'Relatórios', configuracoes: 'Configurações',
};
