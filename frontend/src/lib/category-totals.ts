import type { Categoria, Lancamento } from './api';

/** Valores diretos por categoria, sem somar novamente os lançamentos nas categorias pai. */
export function resumirCategorias(categories: Categoria[], entries: Lancamento[], tipo: 'RECEITA' | 'DESPESA', mes: string) {
  const conhecidas = new Set(categories.map(category => category.id));
  const centavosPorCategoria = new Map<number, number>();
  let semCategoriaCentavos = 0;
  for (const entry of entries) {
    if (entry.tipo !== tipo || entry.dataTransacao?.slice(0, 7) !== mes) continue;
    if (!['CONFIRMADO', 'CONCILIADO'].includes(entry.status ?? 'CONFIRMADO')) continue;
    const valor = Number(entry.valorLiquido ?? entry.valorBruto);
    if (!Number.isFinite(valor) || valor <= 0) continue;
    const centavos = Math.round(valor * 100);
    if (entry.idCategoria != null && conhecidas.has(entry.idCategoria)) {
      centavosPorCategoria.set(entry.idCategoria, (centavosPorCategoria.get(entry.idCategoria) ?? 0) + centavos);
    } else {
      semCategoriaCentavos += centavos;
    }
  }
  return {
    valores: new Map([...centavosPorCategoria].map(([id, centavos]) => [id, centavos / 100])),
    semCategoria: semCategoriaCentavos / 100,
    total: ([...centavosPorCategoria.values()].reduce((sum, value) => sum + value, 0) + semCategoriaCentavos) / 100,
  };
}
