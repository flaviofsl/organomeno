import React, { useEffect, useState } from 'react';
import { ArrowLeft, Save, Loader2, AlertCircle } from 'lucide-react';
import { pode, sessaoAtual } from '../lib/access';
import { NavigateFn } from '../types';
import { atualizarUsuario, buscarUsuarioPorId, criarUsuarioInterno, opcoesPerfis, Perfil } from '../lib/api';

interface UserFormProps {
  onNavigate: NavigateFn;
  usuarioId?: number;
}

export function UserForm({ onNavigate, usuarioId }: UserFormProps) {
  const [perfis, setPerfis] = useState<Perfil[]>([]);
  const [idPerfil, setIdPerfil] = useState('');
  const editing = usuarioId != null;
  const [form, setForm] = useState({ nome: '', email: '', senha: '', confirmacaoSenha: '', nomeGrupoFamiliar: '' });
  const [loading, setLoading] = useState(editing);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let disposed = false;
    opcoesPerfis().then(data => { if (!disposed) setPerfis(data.filter(p => p.ativo && p.permissoes.every(permissao => pode(permissao)))); })
      .catch(err => { if (!disposed) setError(err.message); });
    if (usuarioId == null) return () => { disposed = true; };
    let cancelled = false;
    buscarUsuarioPorId(usuarioId).then(usuario => {
      if (!cancelled) setIdPerfil(String(usuario.idPerfil ?? ''));
      if (!cancelled) setForm({ nome: usuario.nome, email: usuario.email, senha: '', confirmacaoSenha: '', nomeGrupoFamiliar: usuario.nomeGrupoFamiliar });
    }).catch(err => {
      if (!cancelled) setError(err instanceof Error ? err.message : 'Erro ao carregar usuário.');
    }).finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; disposed = true; };
  }, [usuarioId]);

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    setError(null);
    if (form.senha !== form.confirmacaoSenha) {
      setError('Senha e confirmação não conferem.');
      return;
    }
    setSaving(true);
    try {
      const payload = { ...form, idPerfil: Number(idPerfil), nome: form.nome.trim(), email: form.email.trim() };
      if (usuarioId != null) await atualizarUsuario(usuarioId, payload);
      else await criarUsuarioInterno(payload);
      onNavigate('user_list');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Não foi possível salvar o usuário.');
    } finally {
      setSaving(false);
    }
  }

  const fields = [
    { name: 'nome', label: 'Nome completo', type: 'text', required: true },
    { name: 'email', label: 'E-mail', type: 'email', required: true },
    { name: 'senha', label: editing ? 'Nova senha (opcional)' : 'Senha', type: 'password', required: !editing },
    { name: 'confirmacaoSenha', label: 'Confirmar senha', type: 'password', required: !editing || !!form.senha },
  ] as const;

  return (
    <div className="max-w-4xl mx-auto space-y-8 pb-12 font-sans">
      <button onClick={() => onNavigate('user_list')} className="flex items-center gap-2 text-sm font-bold text-slate-500 hover:text-blue-600">
        <ArrowLeft size={18} /> Voltar para usuários
      </button>
      <div>
        <h2 className="text-4xl font-display font-black text-slate-900 tracking-tight">{editing ? 'Editar usuário' : 'Novo usuário'}</h2>
        <p className="text-slate-500 mt-1">{editing ? 'Atualize os dados de acesso do usuário.' : 'Preencha os dados e selecione o perfil de acesso do usuário no grupo atual.'}</p>
      </div>
      {error && <div role="alert" className="flex items-center gap-3 p-4 rounded-xl bg-rose-50 border border-rose-100 text-rose-600"><AlertCircle size={20} /><p className="text-sm font-bold">{error}</p></div>}
      {loading ? <div className="flex justify-center py-20"><Loader2 className="animate-spin text-blue-600" size={36} /></div> : (
        <form onSubmit={handleSubmit} className="harmony-card p-8 space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {fields.map(field => (
              <div key={field.name} className="space-y-2">
                <label htmlFor={`user-${field.name}`} className="text-[11px] font-black text-slate-400 uppercase tracking-widest">{field.label}</label>
                <input id={`user-${field.name}`} type={field.type} required={field.required} minLength={field.type === 'password' ? 6 : undefined}
                  disabled={saving}
                  autoComplete={field.type === 'password' ? 'new-password' : undefined}
                  value={form[field.name]} onChange={event => setForm({ ...form, [field.name]: event.target.value })}
                  className="w-full bg-slate-50 border border-slate-200 rounded-xl py-4 px-4 text-sm font-bold text-slate-900 focus:border-blue-600 outline-none read-only:text-slate-500" />
              </div>
            ))}
            <div className="space-y-2">
              <label htmlFor="user-perfil" className="text-[11px] font-black text-slate-400 uppercase tracking-widest">Perfil de acesso</label>
              <select id="user-perfil" required value={idPerfil} disabled={saving || usuarioId === sessaoAtual()?.id} onChange={e => setIdPerfil(e.target.value)} className="w-full bg-slate-50 border border-slate-200 rounded-xl py-4 px-4 text-sm font-bold">
                <option value="">Selecione um perfil</option>
                {perfis.map(p => <option key={p.id} value={p.id}>{p.nome}</option>)}
              </select>
            </div>
          </div>
          {editing && <p className="text-sm text-slate-500">Deixe a senha em branco para manter a senha atual.</p>}
          <div className="flex justify-end gap-4 pt-4 border-t border-slate-100">
            <button type="button" onClick={() => onNavigate('user_list')} disabled={saving} className="px-6 py-4 font-bold text-slate-500">Cancelar</button>
            <button type="submit" disabled={saving} className="flex items-center gap-2 bg-blue-600 text-white px-6 py-4 rounded-2xl font-black uppercase tracking-widest text-xs hover:bg-blue-700 disabled:opacity-50">
              {saving ? <Loader2 size={18} className="animate-spin" /> : <Save size={18} />} {saving ? 'Salvando...' : 'Salvar usuário'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
