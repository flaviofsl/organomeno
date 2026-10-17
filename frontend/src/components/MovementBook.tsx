import React, { useEffect, useState } from 'react';
import { AlertCircle, ArrowDownLeft, ArrowUpRight, Loader2, RefreshCw, Search, ScrollText } from 'lucide-react';
import { LivroMovimentacao, listarLivroMovimentacao } from '../lib/api';

const money = (value: number) => new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);
const dateLabel = (value?: string) => value ? value.slice(0, 10).split('-').reverse().join('/') : '—';
const amount = (entry: LivroMovimentacao) => Math.abs(Number(entry.valor) || 0);

export function MovementBook({ actions }: { actions?: React.ReactNode } = {}) {
  const [entries, setEntries] = useState<LivroMovimentacao[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [revision, setRevision] = useState(0);
  const [search, setSearch] = useState('');
  const [type, setType] = useState('');
  const [account, setAccount] = useState('');
  const [start, setStart] = useState('');
  const [end, setEnd] = useState('');
  const [page, setPage] = useState(1);
  const pageSize = 20;

  useEffect(() => {
    let disposed = false;
    setLoading(true); setError(null);
    listarLivroMovimentacao().then(data => { if (!disposed) setEntries(data); })
      .catch(err => { if (!disposed) setError(err instanceof Error ? err.message : 'Não foi possível carregar o livro de movimentação.'); })
      .finally(() => { if (!disposed) setLoading(false); });
    return () => { disposed = true; };
  }, [revision]);
  useEffect(() => { setPage(1); }, [search, type, account, start, end]);

  const invalidPeriod = !!start && !!end && start > end;
  const accounts = [...new Map(entries.filter(entry => entry.idConta != null).map(entry => [entry.idConta!, entry.nomeConta || `Conta #${entry.idConta}`])).entries()];
  const filtered = (invalidPeriod ? [] : entries.filter(entry =>
    (!type || entry.tipoMovimentacao === type) && (!account || String(entry.idConta) === account) &&
    (!start || entry.dataMovimentacao?.slice(0, 10) >= start) && (!end || entry.dataMovimentacao?.slice(0, 10) <= end) &&
    `${entry.id} ${entry.nome || ''} ${entry.descricao || ''} ${entry.nomeConta || ''} ${entry.descricaoLancamento || ''} ${entry.nomeUsuarioCriador || ''}`.toLocaleLowerCase('pt-BR').includes(search.trim().toLocaleLowerCase('pt-BR'))
  )).sort((a, b) => (b.dataMovimentacao || '').localeCompare(a.dataMovimentacao || '') || b.id - a.id);
  const entryCents = filtered.filter(entry => entry.tipoMovimentacao === 'ENTRADA').reduce((sum, entry) => sum + Math.round(amount(entry) * 100), 0);
  const exitCents = filtered.filter(entry => entry.tipoMovimentacao === 'SAIDA').reduce((sum, entry) => sum + Math.round(amount(entry) * 100), 0);
  const pages = Math.max(1, Math.ceil(filtered.length / pageSize));
  const currentPage = Math.min(page, pages);
  const visible = filtered.slice((currentPage - 1) * pageSize, currentPage * pageSize);
  const controlClass = 'w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-semibold text-slate-700 outline-none focus:border-blue-600';

  return <div className="max-w-6xl mx-auto space-y-8 pb-12">
    <div className="flex flex-wrap justify-between items-center gap-4">
      <div><h2 className="text-4xl font-display font-black text-slate-900">Livro de Movimentação</h2><p className="text-slate-500 mt-2">Consulte as entradas e saídas registradas no livro do grupo familiar.</p></div>
      <div className="flex flex-wrap items-center gap-3">{actions}
      <button type="button" onClick={() => setRevision(value => value + 1)} disabled={loading} className="flex items-center gap-2 px-5 py-3 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-bold disabled:opacity-50"><RefreshCw size={18} className={loading ? 'animate-spin' : ''} />Atualizar</button></div>
    </div>
    <section aria-label="Filtros das movimentações" className="harmony-card p-6 space-y-4">
      <div className="relative"><label htmlFor="movement-search" className="sr-only">Pesquisar movimentações</label><Search size={18} className="absolute left-4 top-3.5 text-slate-400" /><input id="movement-search" value={search} onChange={event => setSearch(event.target.value)} placeholder="Pesquisar por nome, descrição, conta ou lançamento..." className={`${controlClass} pl-11`} /></div>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div><label htmlFor="movement-type" className="block text-xs font-bold text-slate-500 mb-2">Tipo de movimentação</label><select id="movement-type" value={type} onChange={event => setType(event.target.value)} className={controlClass}><option value="">Todos os tipos</option><option value="ENTRADA">Entrada</option><option value="SAIDA">Saída</option></select></div>
        <div><label htmlFor="movement-account" className="block text-xs font-bold text-slate-500 mb-2">Conta</label><select id="movement-account" value={account} onChange={event => setAccount(event.target.value)} className={controlClass}><option value="">Todas as contas</option>{accounts.map(([id, name]) => <option key={id} value={id}>{name}</option>)}</select></div>
        <div><label htmlFor="movement-start" className="block text-xs font-bold text-slate-500 mb-2">Data inicial</label><input id="movement-start" type="date" value={start} onChange={event => setStart(event.target.value)} className={controlClass} /></div>
        <div><label htmlFor="movement-end" className="block text-xs font-bold text-slate-500 mb-2">Data final</label><input id="movement-end" type="date" value={end} onChange={event => setEnd(event.target.value)} className={controlClass} /></div>
      </div>
      {invalidPeriod && <p role="alert" className="text-sm text-rose-600">A data inicial deve ser anterior ou igual à data final.</p>}
      <button type="button" onClick={() => { setSearch(''); setType(''); setAccount(''); setStart(''); setEnd(''); }} className="text-sm font-bold text-blue-600 hover:underline">Limpar filtros</button>
    </section>
    {error && <div role="alert" className="flex items-center gap-3 p-4 bg-rose-50 text-rose-600 rounded-xl"><AlertCircle size={20} /><p>{error}</p></div>}
    {loading ? <div className="flex flex-col items-center py-16 gap-3 text-slate-400"><Loader2 size={36} className="animate-spin" /><p>Carregando movimentações...</p></div> : !error && <>
      <div className="grid sm:grid-cols-3 gap-4" aria-label="Resumo das movimentações filtradas">
        {[{ label: 'Entradas', value: entryCents / 100, color: 'text-emerald-600' }, { label: 'Saídas', value: exitCents / 100, color: 'text-rose-600' }, { label: 'Resultado do período', value: (entryCents - exitCents) / 100, color: 'text-blue-600' }].map(item => <div key={item.label} className="harmony-card p-6"><p className="text-xs font-bold uppercase tracking-wider text-slate-400">{item.label}</p><p className={`mt-3 text-2xl font-black ${item.color}`}>{money(item.value)}</p></div>)}
      </div>
      <div className="harmony-card overflow-hidden">
        <div className="p-6 border-b border-slate-100 flex items-center gap-2 text-sm font-bold text-slate-600"><ScrollText size={18} />{filtered.length} movimentação(ões) encontrada(s)</div>
        <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-slate-50 text-[10px] font-black uppercase tracking-widest text-slate-400"><tr>{['ID', 'Data', 'Movimentação', 'Conta', 'Tipo', 'Valor', 'Lançamento', 'Criado por', 'Cadastro'].map(label => <th key={label} className="px-5 py-4 whitespace-nowrap">{label}</th>)}</tr></thead><tbody className="divide-y divide-slate-100">
          {visible.map(entry => <tr key={entry.id} data-testid={`movement-${entry.id}`} className="hover:bg-slate-50/50">
            <td className="px-5 py-4 text-slate-400">#{entry.id}</td><td className="px-5 py-4 whitespace-nowrap text-slate-500">{dateLabel(entry.dataMovimentacao)}</td>
            <td className="px-5 py-4 min-w-48"><p className="font-bold text-slate-900">{entry.nome || entry.descricao || 'Sem nome'}</p>{entry.nome && entry.descricao && <p className="text-xs text-slate-500 mt-1">{entry.descricao}</p>}</td>
            <td className="px-5 py-4 text-slate-600">{entry.nomeConta || (entry.idConta ? `Conta #${entry.idConta}` : '—')}</td>
            <td className="px-5 py-4"><span className={`inline-flex items-center gap-1.5 rounded-lg px-2 py-1 text-xs font-bold ${entry.tipoMovimentacao === 'ENTRADA' ? 'bg-emerald-50 text-emerald-600' : 'bg-rose-50 text-rose-600'}`}>{entry.tipoMovimentacao === 'ENTRADA' ? <ArrowDownLeft size={14} /> : <ArrowUpRight size={14} />}{entry.tipoMovimentacao === 'ENTRADA' ? 'Entrada' : entry.tipoMovimentacao === 'SAIDA' ? 'Saída' : entry.tipoMovimentacao}</span></td>
            <td className={`px-5 py-4 whitespace-nowrap font-bold ${entry.tipoMovimentacao === 'ENTRADA' ? 'text-emerald-600' : 'text-rose-600'}`}>{money(amount(entry))}</td>
            <td className="px-5 py-4 text-xs text-slate-500 min-w-36">{entry.idLancamento ? `#${entry.idLancamento}${entry.descricaoLancamento ? ` · ${entry.descricaoLancamento}` : ''}` : '—'}</td>
            <td className="px-5 py-4 text-xs text-slate-500">{entry.nomeUsuarioCriador || (entry.idUsuarioCriador ? `Usuário #${entry.idUsuarioCriador}` : '—')}</td>
            <td className="px-5 py-4 text-xs text-slate-400 whitespace-nowrap">{entry.dataCadastro ? `${dateLabel(entry.dataCadastro)} ${entry.dataCadastro.slice(11, 16)}` : '—'}</td>
          </tr>)}
          {!visible.length && <tr><td colSpan={9} className="px-6 py-16 text-center text-slate-400">{entries.length ? 'Nenhuma movimentação corresponde aos filtros.' : 'Nenhuma movimentação registrada no livro.'}</td></tr>}
        </tbody></table></div>
        {pages > 1 && <nav aria-label="Paginação das movimentações" className="flex justify-between items-center p-5 border-t border-slate-100 text-sm"><button type="button" disabled={currentPage === 1} onClick={() => setPage(currentPage - 1)} className="font-bold text-blue-600 disabled:text-slate-300">Anterior</button><span className="text-slate-500">Página {currentPage} de {pages}</span><button type="button" disabled={currentPage === pages} onClick={() => setPage(currentPage + 1)} className="font-bold text-blue-600 disabled:text-slate-300">Próxima</button></nav>}
      </div>
    </>}
  </div>;
}
