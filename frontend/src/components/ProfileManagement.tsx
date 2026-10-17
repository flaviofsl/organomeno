import React, { useEffect, useState } from 'react';
import { Plus, Search, Edit2, Trash2, ArrowLeft, Save, ShieldCheck, Loader2 } from 'lucide-react';
import { NavigateFn } from '../types';
import { Perfil, PerfilPayload, buscarPerfil, excluirPerfil, listarPerfis, listarPermissoes, salvarPerfil } from '../lib/api';
import { MODULOS, pode } from '../lib/access';

export function ProfileList({ onNavigate }: { onNavigate: NavigateFn }) {
  const [perfis, setPerfis] = useState<Perfil[]>([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [deleting, setDeleting] = useState<number | null>(null);
  useEffect(() => {
    let disposed = false;
    listarPerfis().then(data => { if (!disposed) setPerfis(data); })
      .catch(err => { if (!disposed) setError(err.message); })
      .finally(() => { if (!disposed) setLoading(false); });
    return () => { disposed = true; };
  }, []);

  async function remove(perfil: Perfil) {
    if (!window.confirm(`Excluir o perfil "${perfil.nome}"?`)) return;
    setDeleting(perfil.id);
    setError(null);
    try {
      await excluirPerfil(perfil.id);
      setPerfis(current => current.filter(p => p.id !== perfil.id));
    } catch (err) { setError(err instanceof Error ? err.message : 'Erro ao excluir perfil.'); }
    finally { setDeleting(null); }
  }
  return (
    <div className="max-w-6xl mx-auto space-y-8 pb-12">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
        <div><h2 className="text-4xl font-display font-black text-slate-900">Perfis de acesso</h2><p className="text-slate-500 mt-1">Defina o que cada perfil pode consultar e manter no sistema.</p></div>
        {pode('perfis:escrever') && <button onClick={() => onNavigate('profile_form')} className="flex items-center gap-2 bg-blue-600 text-white px-6 py-4 rounded-2xl font-black uppercase tracking-widest text-xs hover:bg-blue-700"><Plus size={18} /> Novo perfil</button>}
      </div>
      <div className="relative max-w-md"><Search size={20} className="absolute left-4 top-4 text-slate-400" /><input aria-label="Pesquisar perfis" placeholder="Pesquisar por nome ou descrição..." value={search} onChange={e => setSearch(e.target.value)} className="w-full bg-white border-2 border-slate-100 rounded-2xl py-4 pl-12 pr-4 text-sm font-bold outline-none focus:border-blue-600" /></div>
      {error && <p role="alert" className="p-4 rounded-xl bg-rose-50 text-rose-600 font-bold">{error}</p>}
      {loading ? <div className="flex justify-center py-20"><Loader2 size={36} className="animate-spin text-blue-600" /></div> : <div className="harmony-card overflow-x-auto"><table className="w-full text-left">
        <thead><tr className="bg-slate-50 text-[10px] font-black text-slate-400 uppercase tracking-widest"><th className="px-6 py-4">Perfil</th><th className="px-6 py-4">Permissões</th><th className="px-6 py-4">Status</th><th className="px-6 py-4 text-right">Ações</th></tr></thead>
        <tbody className="divide-y divide-slate-100">
          {perfis.filter(p => `${p.nome} ${p.descricao || ''}`.toLocaleLowerCase().includes(search.toLocaleLowerCase())).map(p => <tr key={p.id} className="hover:bg-slate-50">
            <td className="px-6 py-4"><div className="font-bold text-slate-900">{p.nome} {p.protegido && <span className="text-xs text-slate-400">(padrão)</span>}</div><p className="text-sm text-slate-500">{p.descricao}</p></td>
            <td className="px-6 py-4 text-sm text-slate-500">{p.permissoes.length}</td><td className="px-6 py-4 text-sm font-bold">{p.ativo ? 'Ativo' : 'Inativo'}</td>
            <td className="px-6 py-4"><div className="flex justify-end gap-2">
              <button aria-label={`${p.protegido || !pode('perfis:escrever') ? 'Consultar' : 'Editar'} ${p.nome}`} onClick={() => onNavigate('profile_form', { id: String(p.id) })} className="p-2 text-slate-400 hover:text-blue-600">{p.protegido ? <ShieldCheck size={18} /> : <Edit2 size={18} />}</button>
              {!p.protegido && pode('perfis:escrever') && <button aria-label={`Excluir ${p.nome}`} disabled={deleting != null} onClick={() => remove(p)} className="p-2 text-slate-400 hover:text-rose-600 disabled:opacity-50"><Trash2 size={18} /></button>}
            </div></td>
          </tr>)}
          {!perfis.some(p => `${p.nome} ${p.descricao || ''}`.toLocaleLowerCase().includes(search.toLocaleLowerCase())) && <tr><td colSpan={4} className="px-6 py-12 text-center text-slate-400 font-bold">Nenhum perfil encontrado.</td></tr>}
        </tbody>
      </table></div>}
    </div>
  );
}

export function ProfileForm({ onNavigate, perfilId }: { onNavigate: NavigateFn; perfilId?: number }) {
  const [form, setForm] = useState<PerfilPayload>({ nome: '', descricao: '', ativo: true, permissoes: [] });
  const [catalogo, setCatalogo] = useState<string[]>([]);
  const [protectedProfile, setProtectedProfile] = useState(false);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const readonly = protectedProfile || !pode('perfis:escrever');
  useEffect(() => {
    let disposed = false;
    Promise.all([listarPermissoes(), perfilId == null ? Promise.resolve(null) : buscarPerfil(perfilId)])
      .then(([catalog, perfil]) => {
        if (disposed) return;
        setCatalogo(catalog);
        if (perfil) { setForm({ ...perfil, descricao: perfil.descricao || '' }); setProtectedProfile(perfil.protegido); }
      }).catch(err => { if (!disposed) setError(err.message); })
      .finally(() => { if (!disposed) setLoading(false); });
    return () => { disposed = true; };
  }, [perfilId]);

  function toggle(modulo: string, acao: string, checked: boolean) {
    setForm(current => {
      const permissions = new Set(current.permissoes);
      if (checked) { permissions.add(`${modulo}:${acao}`); if (acao === 'escrever') permissions.add(`${modulo}:ler`); }
      else { permissions.delete(`${modulo}:${acao}`); if (acao === 'ler') permissions.delete(`${modulo}:escrever`); }
      return { ...current, permissoes: [...permissions].sort() };
    });
  }
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setSaving(true); setError(null);
    try { await salvarPerfil(form, perfilId); onNavigate('profile_list'); }
    catch (err) { setError(err instanceof Error ? err.message : 'Erro ao salvar perfil.'); }
    finally { setSaving(false); }
  }
  return <div className="max-w-4xl mx-auto space-y-8 pb-12">
    <button onClick={() => onNavigate('profile_list')} className="flex items-center gap-2 text-sm font-bold text-slate-500 hover:text-blue-600"><ArrowLeft size={18} /> Voltar para perfis</button>
    <div><h2 className="text-4xl font-display font-black text-slate-900">{perfilId == null ? 'Novo perfil' : readonly ? 'Consultar perfil' : 'Editar perfil'}</h2><p className="text-slate-500 mt-1">Permissões de consulta e manutenção por módulo.</p></div>
    {error && <p role="alert" className="p-4 rounded-xl bg-rose-50 text-rose-600 font-bold">{error}</p>}
    {loading ? <Loader2 className="animate-spin text-blue-600" size={36} /> : <form onSubmit={submit} className="harmony-card p-8 space-y-6">
      {protectedProfile && <p className="p-4 bg-blue-50 text-blue-700 rounded-xl text-sm">Este perfil padrão é protegido. Crie um perfil personalizado para definir outras permissões.</p>}
      <fieldset disabled={readonly || saving} className="space-y-6">
        <div className="space-y-2"><label htmlFor="profile-name" className="text-xs font-black uppercase text-slate-400">Nome do perfil</label><input id="profile-name" required maxLength={100} value={form.nome} onChange={e => setForm({ ...form, nome: e.target.value })} className="w-full bg-slate-50 border border-slate-200 rounded-xl p-4 text-sm font-bold" /></div>
        <div className="space-y-2"><label htmlFor="profile-description" className="text-xs font-black uppercase text-slate-400">Descrição</label><textarea id="profile-description" maxLength={500} value={form.descricao} onChange={e => setForm({ ...form, descricao: e.target.value })} className="w-full bg-slate-50 border border-slate-200 rounded-xl p-4 text-sm" /></div>
        <label className="flex gap-2 text-sm font-bold"><input type="checkbox" checked={form.ativo} onChange={e => setForm({ ...form, ativo: e.target.checked })} /> Perfil ativo</label>
        <div className="overflow-x-auto"><table className="w-full text-left"><thead><tr className="bg-slate-50 text-xs uppercase text-slate-400"><th className="p-4">Módulo</th><th className="p-4 text-center">Consultar</th><th className="p-4 text-center">Manter</th></tr></thead><tbody>
          {Object.entries(MODULOS).filter(([modulo]) => catalogo.includes(`${modulo}:ler`)).map(([modulo, label]) => <tr key={modulo} className="border-t border-slate-100"><td className="p-4 text-sm font-bold text-slate-700">{label}</td>{['ler', 'escrever'].map(acao => <td key={acao} className="p-4 text-center"><input type="checkbox" aria-label={`${acao === 'ler' ? 'Consultar' : 'Manter'} ${label}`} checked={form.permissoes.includes(`${modulo}:${acao}`)} disabled={!pode(`${modulo}:${acao}`)} onChange={e => toggle(modulo, acao, e.target.checked)} className="h-4 w-4 accent-blue-600" /></td>)}</tr>)}
        </tbody></table></div>
      </fieldset>
      <div className="flex justify-end gap-4 border-t border-slate-100 pt-4"><button type="button" onClick={() => onNavigate('profile_list')} className="px-6 py-4 font-bold text-slate-500">{readonly ? 'Voltar' : 'Cancelar'}</button>{!readonly && <button disabled={saving} type="submit" className="flex items-center gap-2 bg-blue-600 text-white px-6 py-4 rounded-2xl font-black uppercase text-xs disabled:opacity-50"><Save size={18} />{saving ? 'Salvando...' : 'Salvar perfil'}</button>}</div>
    </form>}
  </div>;
}
