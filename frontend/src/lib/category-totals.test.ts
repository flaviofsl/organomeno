import test from 'node:test';
import assert from 'node:assert/strict';
import type { Categoria, Lancamento } from './api';
import { resumirCategorias } from './category-totals';

const categories: Categoria[] = [
  { id: 1, nome: 'Categoria renomeada', tipo: 'DESPESA' },
  { id: 2, nome: 'Categoria renomeada', tipo: 'DESPESA', idCategoriaPai: 1, ativa: false },
];
function entry(overrides: Partial<Lancamento> = {}): Lancamento {
  return { idGrupoFamiliar: 1, idConta: 1, idCategoria: 1, tipo: 'DESPESA', descricao: 'Compra', valorBruto: 100, valorLiquido: 100, dataTransacao: '2026-10-17', status: 'CONFIRMADO', ...overrides };
}

test('associa pelo ID, preservando categorias renomeadas e nomes repetidos', () => {
  const result = resumirCategorias(categories, [entry({ nomeCategoria: 'Nome antigo', valorLiquido: 155.34 }), entry({ idCategoria: 2, valorLiquido: 24.66 })], 'DESPESA', '2026-10');
  assert.equal(result.valores.get(1), 155.34);
  assert.equal(result.valores.get(2), 24.66);
  assert.equal(result.total, 180);
});

test('respeita mês, ano, tipo e situação do lançamento', () => {
  const entries = [entry(), entry({ status: 'CONCILIADO' }), entry({ status: 'CANCELADO' }), entry({ status: 'PENDENTE' }), entry({ dataTransacao: '2026-09-30' }), entry({ dataTransacao: '2025-10-17' }), entry({ tipo: 'RECEITA' })];
  assert.equal(resumirCategorias(categories, entries, 'DESPESA', '2026-10').total, 200);
  assert.equal(resumirCategorias(categories, entries, 'RECEITA', '2026-10').total, 100);
});

test('categorias pai e inativas não duplicam nem apagam movimentações históricas', () => {
  const result = resumirCategorias(categories, [entry({ idCategoria: 2 })], 'DESPESA', '2026-10');
  assert.equal(result.valores.get(1) ?? 0, 0);
  assert.equal(result.valores.get(2), 100);
  assert.equal(result.total, 100);
});

test('inclui valores sem categoria válida no total, sem perdê-los silenciosamente', () => {
  const result = resumirCategorias(categories, [entry({ idCategoria: 999 }), entry({ idCategoria: undefined as unknown as number })], 'DESPESA', '2026-10');
  assert.equal(result.semCategoria, 200);
  assert.equal(result.total, 200);
  assert.equal(result.valores.size, 0);
});

test('soma em centavos e utiliza valor líquido sem transformar zero em valor bruto', () => {
  const result = resumirCategorias(categories, [entry({ valorLiquido: 0.1 }), entry({ valorLiquido: 0.2 }), entry({ valorLiquido: 0 }), entry({ valorLiquido: undefined as unknown as number, valorBruto: 5 })], 'DESPESA', '2026-10');
  assert.equal(result.total, 5.3);
});

test('sem lançamentos retorna total zero, sem valores de demonstração', () => {
  const result = resumirCategorias(categories, [], 'DESPESA', '2026-10');
  assert.equal(result.total, 0);
  assert.equal(result.valores.size, 0);
});
