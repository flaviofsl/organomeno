import React, { useState } from 'react';
import { KeyRound, Loader2, Save, UserRound } from 'lucide-react';
import { NavigateFn } from '../types';
import { salvarMinhaConta } from '../lib/api';
import { sessaoAtual } from '../lib/access';

export function AccountSettings({ onNavigate, security = false }: { onNavigate: NavigateFn; security?: boolean }) {
  const usuario = sessaoAtual();
  const [nome, setNome] = useState(usuario?.nome || '');
  const [email, setEmail] = useState(usuario?.email || '');
  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirmacaoSenha, setConfirmacaoSenha] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const alterouEmail = email.trim().toLocaleLowerCase() !== usuario?.email;

  async function submit(event: React.FormEvent) {
    event.preventDefault(); setError(null); setSuccess(false);
    if (security && novaSenha !== confirmacaoSenha) { setError('Senha e confirmação não conferem.'); return; }
    setSaving(true);
    try {
      const atualizado = await salvarMinhaConta({
        nome: security ? usuario?.nome || '' : nome.trim(),
        email: security ? usuario?.email || '' : email.trim(),
        senhaAtual, ...(security ? { novaSenha, confirmacaoSenha } : {}),
      });
      if (security) {
        localStorage.removeItem('auth_token'); localStorage.removeItem('user_info');
        onNavigate('login');
      } else {
        localStorage.setItem('user_info', JSON.stringify(atualizado));
        setNome(atualizado.nome); setEmail(atualizado.email); setSenhaAtual(''); setSuccess(true);
        window.dispatchEvent(new Event('account-updated'));
      }
    } catch (err) { setError(err instanceof Error ? err.message : 'Não foi possível salvar as alterações.'); }
    finally { setSaving(false); }
  }

  const inputClass = 'w-full bg-slate-50 border border-slate-200 rounded-xl p-4 text-sm font-semibold text-slate-900 outline-none focus:border-blue-600 disabled:opacity-60';
  const labelClass = 'block text-xs font-black uppercase tracking-wider text-slate-400 mb-2';
  return <div className="max-w-3xl mx-auto space-y-8 pb-12">
    <div><h2 className="text-4xl font-display font-black text-slate-900">{security ? 'Alterar senha' : 'Minha conta'}</h2><p className="text-slate-500 mt-2">{security ? 'Atualize sua senha de acesso. Após salvar, entre novamente com a nova senha.' : 'Gerencie seus dados pessoais e consulte seu perfil de acesso.'}</p></div>
    <nav aria-label="Configurações da conta" className="flex gap-3 border-b border-slate-200 pb-4">
      <button onClick={() => onNavigate('account_settings')} aria-current={!security ? 'page' : undefined} className={`flex items-center gap-2 px-4 py-2 rounded-xl text-sm font-bold ${!security ? 'bg-blue-50 text-blue-600' : 'text-slate-500 hover:bg-slate-50'}`}><UserRound size={18} />Dados pessoais</button>
      <button onClick={() => onNavigate('account_security')} aria-current={security ? 'page' : undefined} className={`flex items-center gap-2 px-4 py-2 rounded-xl text-sm font-bold ${security ? 'bg-blue-50 text-blue-600' : 'text-slate-500 hover:bg-slate-50'}`}><KeyRound size={18} />Segurança</button>
    </nav>
    {error && <p role="alert" className="p-4 bg-rose-50 text-rose-600 font-bold rounded-xl">{error}</p>}
    {success && <p role="status" className="p-4 bg-emerald-50 text-emerald-700 font-bold rounded-xl">Dados da conta atualizados com sucesso.</p>}
    <form onSubmit={submit} className="harmony-card p-8 space-y-6">
      <fieldset disabled={saving} className="space-y-6">
        {!security ? <>
          <div><label htmlFor="my-name" className={labelClass}>Nome completo</label><input id="my-name" autoComplete="name" required maxLength={255} value={nome} onChange={e => { setNome(e.target.value); setSuccess(false); }} className={inputClass} /></div>
          <div><label htmlFor="my-email" className={labelClass}>E-mail</label><input id="my-email" type="email" autoComplete="email" required maxLength={255} value={email} onChange={e => { setEmail(e.target.value); setSuccess(false); }} className={inputClass} /></div>
          {alterouEmail && <div><label htmlFor="my-email-password" className={labelClass}>Senha atual para confirmar o novo e-mail</label><input id="my-email-password" type="password" autoComplete="current-password" required value={senhaAtual} onChange={e => setSenhaAtual(e.target.value)} className={inputClass} /></div>}
          <dl className="grid gap-4 sm:grid-cols-2 rounded-xl bg-slate-50 p-5"><div><dt className={labelClass}>Perfil de acesso</dt><dd className="text-sm font-bold text-slate-700">{usuario?.nomePerfil || usuario?.papel}</dd></div><div><dt className={labelClass}>Grupo familiar</dt><dd className="text-sm font-bold text-slate-700">{usuario?.nomeGrupoFamiliar}</dd></div></dl>
          <p className="text-xs text-slate-500">O perfil de acesso e o grupo familiar são gerenciados pelo administrador.</p>
        </> : <>
          <div><label htmlFor="my-current-password" className={labelClass}>Senha atual</label><input id="my-current-password" type="password" autoComplete="current-password" required value={senhaAtual} onChange={e => setSenhaAtual(e.target.value)} className={inputClass} /></div>
          <div><label htmlFor="my-new-password" className={labelClass}>Nova senha</label><input id="my-new-password" type="password" autoComplete="new-password" required minLength={6} value={novaSenha} onChange={e => setNovaSenha(e.target.value)} className={inputClass} /><p className="text-xs text-slate-400 mt-2">Use pelo menos 6 caracteres.</p></div>
          <div><label htmlFor="my-confirm-password" className={labelClass}>Confirmar nova senha</label><input id="my-confirm-password" type="password" autoComplete="new-password" required minLength={6} value={confirmacaoSenha} onChange={e => setConfirmacaoSenha(e.target.value)} className={inputClass} /></div>
          <p className="text-sm text-slate-500">A troca de senha encerra todas as suas sessões abertas.</p>
        </>}
      </fieldset>
      <div className="flex justify-end border-t border-slate-100 pt-5"><button disabled={saving} type="submit" className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white px-6 py-4 rounded-2xl text-xs font-black uppercase tracking-widest disabled:opacity-50">{saving ? <Loader2 size={18} className="animate-spin" /> : <Save size={18} />}{saving ? 'Salvando...' : security ? 'Atualizar senha' : 'Salvar alterações'}</button></div>
    </form>
  </div>;
}
