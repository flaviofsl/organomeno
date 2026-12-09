import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertCircle, Building2, ChevronRight, KeyRound, Loader2, Search, ShieldCheck, UserCheck, UserX, Users } from 'lucide-react';
import {
  alterarStatusFamiliaPlataforma,
  alterarStatusUsuarioPlataforma,
  alterarSuperAdminPlataforma,
  enviarRecuperacaoSenhaPlataforma,
  FamiliaPlataforma,
  listarFamiliasPlataforma,
  listarUsuariosFamiliaPlataforma,
  UsuarioPlataforma,
} from '../lib/api';
import { sessaoAtual } from '../lib/access';
import { cn } from '../lib/utils';

function formatarData(valor?: string | null): string {
  if (!valor) return '—';
  const data = new Date(valor);
  return Number.isNaN(data.getTime()) ? '—' : data.toLocaleDateString('pt-BR');
}

function StatusBadge({ ativo, rotuloAtivo = 'Ativa', rotuloInativo = 'Suspensa' }: { ativo: boolean; rotuloAtivo?: string; rotuloInativo?: string }) {
  return (
    <span className={cn('inline-flex px-2.5 py-1 rounded-full text-[10px] font-black uppercase tracking-widest',
      ativo ? 'bg-emerald-50 text-emerald-600' : 'bg-rose-50 text-rose-600')}>
      {ativo ? rotuloAtivo : rotuloInativo}
    </span>
  );
}

export function PlatformAdmin() {
  const eu = sessaoAtual();
  const [familias, setFamilias] = useState<FamiliaPlataforma[]>([]);
  const [loading, setLoading] = useState(true);
  const [erro, setErro] = useState<string | null>(null);
  const [aviso, setAviso] = useState<{ texto: string; tipo: 'ok' | 'erro' } | null>(null);
  const [busca, setBusca] = useState('');
  const [aberta, setAberta] = useState<number | null>(null);
  const [usuarios, setUsuarios] = useState<UsuarioPlataforma[]>([]);
  const [carregandoUsuarios, setCarregandoUsuarios] = useState(false);
  const [ocupado, setOcupado] = useState<string | null>(null);

  const carregar = useCallback(async () => {
    setErro(null);
    try {
      setFamilias(await listarFamiliasPlataforma());
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Erro ao carregar as famílias.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { carregar(); }, [carregar]);

  const abrirFamilia = async (id: number) => {
    if (aberta === id) { setAberta(null); return; }
    setAberta(id);
    setUsuarios([]);
    setCarregandoUsuarios(true);
    try {
      setUsuarios(await listarUsuariosFamiliaPlataforma(id));
    } catch (e) {
      setAviso({ texto: e instanceof Error ? e.message : 'Erro ao carregar usuários.', tipo: 'erro' });
    } finally {
      setCarregandoUsuarios(false);
    }
  };

  const executar = async (chave: string, acao: () => Promise<string>) => {
    setOcupado(chave);
    setAviso(null);
    try {
      setAviso({ texto: await acao(), tipo: 'ok' });
    } catch (e) {
      setAviso({ texto: e instanceof Error ? e.message : 'Não foi possível concluir a operação.', tipo: 'erro' });
    } finally {
      setOcupado(null);
    }
  };

  const alternarFamilia = (f: FamiliaPlataforma) => {
    const suspender = f.ativo;
    if (suspender && !window.confirm(`Suspender a família "${f.nome}"? Todos os usuários dela serão desconectados e não poderão entrar até a reativação.`)) return;
    executar(`familia-${f.id}`, async () => {
      await alterarStatusFamiliaPlataforma(f.id, !suspender);
      setFamilias(lista => lista.map(x => x.id === f.id ? { ...x, ativo: !suspender } : x));
      return suspender ? `Família "${f.nome}" suspensa.` : `Família "${f.nome}" reativada.`;
    });
  };

  const atualizarUsuario = (u: UsuarioPlataforma) => setUsuarios(lista => lista.map(x => x.id === u.id ? u : x));

  const alternarUsuario = (u: UsuarioPlataforma) => {
    if (u.ativo && !window.confirm(`Desativar o usuário ${u.email}? Ele será desconectado e não poderá entrar.`)) return;
    executar(`usuario-${u.id}`, async () => {
      atualizarUsuario(await alterarStatusUsuarioPlataforma(u.id, !u.ativo));
      return u.ativo ? `Usuário ${u.email} desativado.` : `Usuário ${u.email} reativado.`;
    });
  };

  const alternarSuperAdmin = (u: UsuarioPlataforma) => {
    const mensagem = u.superAdmin
      ? `Remover o acesso de administrador da plataforma de ${u.email}?`
      : `Tornar ${u.email} administrador da plataforma? Ele poderá ver e suspender todas as famílias.`;
    if (!window.confirm(mensagem)) return;
    executar(`super-${u.id}`, async () => {
      atualizarUsuario(await alterarSuperAdminPlataforma(u.id, !u.superAdmin));
      return u.superAdmin ? `${u.email} não é mais administrador da plataforma.` : `${u.email} agora é administrador da plataforma.`;
    });
  };

  const enviarRedefinicao = (u: UsuarioPlataforma) => {
    executar(`senha-${u.id}`, async () => {
      await enviarRecuperacaoSenhaPlataforma(u.id);
      return `E-mail de redefinição de senha enviado para ${u.email}.`;
    });
  };

  const filtradas = useMemo(() => {
    const termo = busca.trim().toLowerCase();
    if (!termo) return familias;
    return familias.filter(f => f.nome.toLowerCase().includes(termo) || f.administradores.some(a => a.toLowerCase().includes(termo)));
  }, [familias, busca]);

  const totais = useMemo(() => ({
    familias: familias.length,
    ativas: familias.filter(f => f.ativo).length,
    usuarios: familias.reduce((s, f) => s + f.usuarios, 0),
  }), [familias]);

  const botao = 'p-2 rounded-lg transition-all disabled:opacity-40 disabled:cursor-not-allowed';

  return (
    <div className="max-w-6xl mx-auto space-y-8 pb-12 font-sans">
      <div>
        <h2 className="text-4xl font-display font-black text-slate-900 tracking-tight">Administração da plataforma</h2>
        <p className="text-slate-500 mt-1">Famílias cadastradas e seus usuários. Os dados financeiros de cada família não aparecem aqui.</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {[
          { rotulo: 'Famílias', valor: totais.familias },
          { rotulo: 'Famílias ativas', valor: totais.ativas },
          { rotulo: 'Usuários', valor: totais.usuarios },
        ].map(card => (
          <div key={card.rotulo} className="harmony-card p-6">
            <p className="text-[10px] font-black text-slate-400 uppercase tracking-widest">{card.rotulo}</p>
            <p className="text-3xl font-display font-black text-slate-900 mt-2">{loading ? '—' : card.valor}</p>
          </div>
        ))}
      </div>

      {aviso && (
        <div role="status" className={cn('p-4 rounded-xl border text-sm font-bold',
          aviso.tipo === 'ok' ? 'bg-emerald-50 border-emerald-100 text-emerald-700' : 'bg-rose-50 border-rose-100 text-rose-600')}>
          {aviso.texto}
        </div>
      )}

      <div className="relative group max-w-md">
        <Search className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-300 group-focus-within:text-blue-600 transition-colors" size={20} />
        <input
          type="text"
          aria-label="Pesquisar famílias"
          placeholder="Pesquisar por família ou e-mail do administrador..."
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          className="w-full bg-white border-2 border-slate-100 rounded-2xl py-4 pl-12 pr-4 text-sm font-bold text-slate-900 focus:border-blue-600 outline-none transition-all shadow-sm"
        />
      </div>

      {loading && (
        <div className="flex flex-col items-center justify-center py-20 gap-3 text-slate-400">
          <Loader2 size={36} className="animate-spin" />
          <p className="text-sm font-bold">Carregando famílias...</p>
        </div>
      )}

      {erro && !loading && (
        <div className="flex items-center gap-3 p-4 rounded-xl bg-rose-50 border border-rose-100 text-rose-600">
          <AlertCircle size={20} />
          <p className="text-sm font-bold">{erro}</p>
        </div>
      )}

      {!loading && !erro && (
        <div className="harmony-card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-100">
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest">Família</th>
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest">Situação</th>
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest text-center">Usuários</th>
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest text-center">Contas</th>
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest text-center">Lançamentos</th>
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest">Último acesso</th>
                  <th className="px-6 py-4 text-[10px] font-black text-slate-400 uppercase tracking-widest text-right">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-50">
                {filtradas.length === 0 ? (
                  <tr><td colSpan={7} className="px-6 py-12 text-center text-slate-400 font-bold">Nenhuma família encontrada.</td></tr>
                ) : filtradas.map(f => {
                  const propria = f.id === eu?.idGrupoFamiliar;
                  return (
                    <React.Fragment key={f.id}>
                      <tr className="hover:bg-slate-50/50 transition-colors">
                        <td className="px-6 py-4">
                          <button onClick={() => abrirFamilia(f.id)} aria-expanded={aberta === f.id}
                            className="flex items-center gap-3 text-left">
                            <ChevronRight size={16} className={cn('text-slate-400 transition-transform', aberta === f.id && 'rotate-90')} />
                            <div className="p-2 bg-blue-50 text-blue-600 rounded-lg"><Building2 size={16} /></div>
                            <div>
                              <p className="font-bold text-slate-900">{f.nome}{propria && <span className="ml-2 text-[10px] font-black uppercase text-blue-600">sua família</span>}</p>
                              <p className="text-xs text-slate-400">{f.administradores.join(', ') || 'sem administrador'} · desde {formatarData(f.dataCriacao)}</p>
                            </div>
                          </button>
                        </td>
                        <td className="px-6 py-4"><StatusBadge ativo={f.ativo} /></td>
                        <td className="px-6 py-4 text-center text-sm font-bold text-slate-700">{f.usuarios}</td>
                        <td className="px-6 py-4 text-center text-sm font-bold text-slate-700">{f.contas}</td>
                        <td className="px-6 py-4 text-center text-sm font-bold text-slate-700">{f.lancamentos}</td>
                        <td className="px-6 py-4 text-sm text-slate-500">{formatarData(f.ultimoAcesso)}</td>
                        <td className="px-6 py-4 text-right">
                          <button onClick={() => alternarFamilia(f)} disabled={propria || ocupado !== null}
                            title={propria ? 'Você não pode suspender a sua própria família' : undefined}
                            className={cn('px-3 py-2 rounded-lg text-xs font-black uppercase tracking-widest transition-all disabled:opacity-40 disabled:cursor-not-allowed',
                              f.ativo ? 'text-rose-600 hover:bg-rose-50' : 'text-emerald-600 hover:bg-emerald-50')}>
                            {ocupado === `familia-${f.id}` ? 'Salvando...' : f.ativo ? 'Suspender' : 'Reativar'}
                          </button>
                        </td>
                      </tr>
                      {aberta === f.id && (
                        <tr>
                          <td colSpan={7} className="bg-slate-50/60 px-6 py-4">
                            {carregandoUsuarios ? (
                              <div className="flex items-center gap-2 text-slate-400 text-sm font-bold"><Loader2 size={16} className="animate-spin" /> Carregando usuários...</div>
                            ) : usuarios.length === 0 ? (
                              <p className="text-sm text-slate-400 font-bold">Nenhum usuário nesta família.</p>
                            ) : (
                              <ul className="divide-y divide-slate-100">
                                {usuarios.map(u => {
                                  const eMesmo = u.id === eu?.id;
                                  return (
                                    <li key={u.id} className="flex flex-col md:flex-row md:items-center gap-3 py-3">
                                      <div className="flex items-center gap-3 flex-1 min-w-0">
                                        <div className="p-2 bg-white border border-slate-100 text-slate-500 rounded-lg"><Users size={14} /></div>
                                        <div className="min-w-0">
                                          <p className="font-bold text-slate-900 truncate">
                                            {u.nome}
                                            {u.superAdmin && <span className="ml-2 text-[10px] font-black uppercase text-violet-600">admin da plataforma</span>}
                                          </p>
                                          <p className="text-xs text-slate-400 truncate">{u.email} · {u.perfil} · último acesso {formatarData(u.ultimoAcesso)}</p>
                                        </div>
                                      </div>
                                      <StatusBadge ativo={u.ativo} rotuloAtivo="Ativo" rotuloInativo="Inativo" />
                                      <div className="flex gap-1">
                                        <button onClick={() => enviarRedefinicao(u)} disabled={!u.ativo || ocupado !== null}
                                          aria-label={`Enviar redefinição de senha para ${u.email}`} title="Enviar e-mail de redefinição de senha"
                                          className={cn(botao, 'text-slate-400 hover:text-blue-600 hover:bg-blue-50')}>
                                          <KeyRound size={16} />
                                        </button>
                                        <button onClick={() => alternarSuperAdmin(u)} disabled={(eMesmo && u.superAdmin) || ocupado !== null}
                                          aria-label={u.superAdmin ? `Remover ${u.email} da administração da plataforma` : `Tornar ${u.email} administrador da plataforma`}
                                          title={u.superAdmin ? 'Remover administrador da plataforma' : 'Tornar administrador da plataforma'}
                                          className={cn(botao, u.superAdmin ? 'text-violet-600 hover:bg-violet-50' : 'text-slate-400 hover:text-violet-600 hover:bg-violet-50')}>
                                          <ShieldCheck size={16} />
                                        </button>
                                        <button onClick={() => alternarUsuario(u)} disabled={eMesmo || ocupado !== null}
                                          aria-label={u.ativo ? `Desativar ${u.email}` : `Reativar ${u.email}`}
                                          title={u.ativo ? 'Desativar usuário' : 'Reativar usuário'}
                                          className={cn(botao, u.ativo ? 'text-slate-400 hover:text-rose-600 hover:bg-rose-50' : 'text-emerald-600 hover:bg-emerald-50')}>
                                          {u.ativo ? <UserX size={16} /> : <UserCheck size={16} />}
                                        </button>
                                      </div>
                                    </li>
                                  );
                                })}
                              </ul>
                            )}
                          </td>
                        </tr>
                      )}
                    </React.Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
