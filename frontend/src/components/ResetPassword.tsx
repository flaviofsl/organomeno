import React, { useState } from 'react';
import { ArrowLeft, ArrowRight, Key, Lock } from 'lucide-react';
import { Screen } from '../types';
import { redefinirSenha } from '../lib/api';

interface ResetPasswordProps {
  onNavigate: (screen: Screen) => void;
}

export function ResetPassword({ onNavigate }: ResetPasswordProps) {
  const [token] = useState(() => new URLSearchParams(window.location.search).get('token') ?? '');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirmacao, setConfirmacao] = useState('');
  const [loading, setLoading] = useState(false);
  const [concluido, setConcluido] = useState(false);
  const [message, setMessage] = useState<{ text: string; type: 'success' | 'error' } | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setMessage(null);
    if (novaSenha !== confirmacao) {
      setMessage({ text: 'Senha e confirmação não conferem.', type: 'error' });
      return;
    }
    setLoading(true);
    try {
      const response = await redefinirSenha(token, novaSenha);
      setMessage({ text: response.mensagem || 'Senha redefinida com sucesso.', type: 'success' });
      setConcluido(true);
      // Remove o token da barra de endereço.
      window.history.replaceState(null, '', '/reset-password');
    } catch (err) {
      setMessage({ text: err instanceof Error ? err.message : 'Não foi possível redefinir a senha.', type: 'error' });
    } finally {
      setLoading(false);
    }
  };

  const inputClass =
    'w-full bg-white border border-slate-200 rounded-xl py-4 pl-12 pr-4 text-sm font-bold text-slate-900 focus:bg-white focus:border-blue-600 focus:ring-0 outline-none transition-all placeholder:text-slate-300 shadow-sm';

  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center p-6 text-left">
      <div className="w-full max-w-[480px] bg-white rounded-[32px] shadow-2xl shadow-slate-200/50 border border-slate-100 overflow-hidden">
        <div className="p-10 md:p-12 space-y-10">
          <div className="text-center space-y-4">
            <div className="mx-auto w-16 h-16 rounded-2xl bg-slate-900 flex items-center justify-center text-white">
              <Key size={32} strokeWidth={1.5} />
            </div>
            <div className="space-y-4">
              <h1 className="text-2xl font-display font-bold text-slate-900">Nova senha</h1>
              <p className="text-slate-500 font-medium leading-relaxed max-w-[320px] mx-auto">
                Escolha uma nova senha para a sua conta.
              </p>
            </div>
          </div>

          {message && (
            <div className={`p-4 border rounded-xl ${message.type === 'success' ? 'bg-emerald-50 border-emerald-100 text-emerald-600' : 'bg-red-50 border-red-100 text-red-600'}`}>
              <p className="text-sm font-medium">{message.text}</p>
            </div>
          )}

          {!token && !concluido ? (
            <div className="p-4 border rounded-xl bg-red-50 border-red-100 text-red-600">
              <p className="text-sm font-medium">Link inválido. Solicite uma nova recuperação de senha.</p>
            </div>
          ) : !concluido ? (
            <form onSubmit={handleSubmit} className="space-y-6">
              <div className="space-y-2">
                <label htmlFor="reset-new-password" className="text-[11px] font-black text-slate-400 uppercase tracking-widest ml-1">Nova senha</label>
                <div className="relative group">
                  <Lock className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400 group-focus-within:text-blue-600 transition-colors" size={20} />
                  <input id="reset-new-password" type="password" autoComplete="new-password" required minLength={6}
                    className={inputClass} value={novaSenha} onChange={(e) => setNovaSenha(e.target.value)} />
                </div>
              </div>
              <div className="space-y-2">
                <label htmlFor="reset-confirm-password" className="text-[11px] font-black text-slate-400 uppercase tracking-widest ml-1">Confirmar nova senha</label>
                <div className="relative group">
                  <Lock className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400 group-focus-within:text-blue-600 transition-colors" size={20} />
                  <input id="reset-confirm-password" type="password" autoComplete="new-password" required minLength={6}
                    className={inputClass} value={confirmacao} onChange={(e) => setConfirmacao(e.target.value)} />
                </div>
              </div>
              <button type="submit" disabled={loading}
                className="w-full bg-blue-600 hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed text-white font-bold py-4 rounded-xl flex items-center justify-center gap-2 transition-all shadow-lg shadow-blue-100 active:scale-[0.98]">
                <span>{loading ? 'Salvando...' : 'Redefinir senha'}</span>
                {!loading && <ArrowRight size={20} />}
              </button>
            </form>
          ) : null}

          <div className="pt-2 border-t border-slate-50">
            <button onClick={() => onNavigate(!token && !concluido ? 'forgot_password' : 'login')}
              className="w-full flex items-center justify-center gap-2 text-sm font-bold text-blue-600 hover:underline">
              <ArrowLeft size={16} />
              <span>{!token && !concluido ? 'Solicitar novo link' : 'Ir para o Login'}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
