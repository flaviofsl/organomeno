import React, { useId, useState } from 'react';
import { Search } from 'lucide-react';
import { Lancamento } from '../lib/api';

export function useEntryFilters(entries: Lancamento[]) {
  const [search, setSearch] = useState('');
  const [account, setAccount] = useState('');
  const [start, setStart] = useState('');
  const [end, setEnd] = useState('');
  const [applied, setApplied] = useState({ search: '', account: '', start: '', end: '' });
  const invalidPeriod = !!start && !!end && start > end;
  const accounts = [...new Map(entries.filter(entry => entry.idConta != null)
    .map(entry => [entry.idConta, entry.nomeConta || `Conta #${entry.idConta}`])).entries()];
  const query = applied.search.trim().toLocaleLowerCase('pt-BR');
  const filtered = entries.filter(entry =>
    (!applied.account || String(entry.idConta) === applied.account) &&
    (!applied.start || entry.dataTransacao?.slice(0, 10) >= applied.start) &&
    (!applied.end || entry.dataTransacao?.slice(0, 10) <= applied.end) &&
    [entry.descricao, entry.nomeCategoria, entry.nomeConta, entry.nomeMembro, entry.nomeEntidadeExterna]
      .filter(Boolean).join(' ').toLocaleLowerCase('pt-BR').includes(query)
  );
  const apply = () => { if (!invalidPeriod) setApplied({ search, account, start, end }); };
  const clear = () => {
    setSearch(''); setAccount(''); setStart(''); setEnd('');
    setApplied({ search: '', account: '', start: '', end: '' });
  };
  return { search, setSearch, account, setAccount, start, setStart, end, setEnd, invalidPeriod, accounts, filtered, apply, clear };
}

export function EntryFilters({ filters }: { filters: ReturnType<typeof useEntryFilters> }) {
  const id = useId();
  const controlClass = 'w-full rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-semibold text-slate-700 outline-none focus:border-blue-600';
  return <form onSubmit={event => { event.preventDefault(); filters.apply(); }} aria-label="Filtros dos lançamentos" className="harmony-card p-6 space-y-4">
    <div className="relative">
      <label htmlFor={`${id}-search`} className="sr-only">Pesquisar lançamentos</label>
      <Search size={18} className="absolute left-4 top-3.5 text-slate-400" />
      <input id={`${id}-search`} value={filters.search} onChange={event => filters.setSearch(event.target.value)} placeholder="Pesquisar por descrição, categoria, conta ou pessoa..." className={`${controlClass} pl-11`} />
    </div>
    <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
      <div><label htmlFor={`${id}-account`} className="block text-xs font-bold text-slate-500 mb-2">Conta</label><select id={`${id}-account`} value={filters.account} onChange={event => filters.setAccount(event.target.value)} className={controlClass}><option value="">Todas as contas</option>{filters.accounts.map(([value, name]) => <option key={value} value={value}>{name}</option>)}</select></div>
      <div><label htmlFor={`${id}-start`} className="block text-xs font-bold text-slate-500 mb-2">Data inicial</label><input id={`${id}-start`} type="date" value={filters.start} onChange={event => filters.setStart(event.target.value)} className={controlClass} /></div>
      <div><label htmlFor={`${id}-end`} className="block text-xs font-bold text-slate-500 mb-2">Data final</label><input id={`${id}-end`} type="date" value={filters.end} onChange={event => filters.setEnd(event.target.value)} className={controlClass} /></div>
    </div>
    {filters.invalidPeriod && <p role="alert" className="text-sm text-rose-600">A data inicial deve ser anterior ou igual à data final.</p>}
    <div className="flex flex-wrap items-center gap-4">
      <button type="submit" disabled={filters.invalidPeriod} className="flex items-center gap-2 rounded-xl bg-blue-600 px-5 py-3 text-sm font-bold text-white hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed"><Search size={18} />Pesquisar</button>
      <button type="button" onClick={filters.clear} className="text-sm font-bold text-blue-600 hover:underline">Limpar filtros</button>
    </div>
  </form>;
}
