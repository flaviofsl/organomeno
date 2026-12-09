import React, { useEffect, useRef, useState } from 'react';
import { pode, podeAcessarTela, sessaoAtual } from '../lib/access';
import { motion } from 'motion/react';
import { 
  LayoutDashboard, 
  ListOrdered, 
  PlusCircle, 
  Landmark, 
  Users, 
  ChevronRight,
  LogOut,
  Bell,
  Search,
  Settings,
  ShieldCheck,
  Building2,
  Briefcase,
  Users2,
  Shield,
  Tag,
  FileDown,
  Settings2,
  ScrollText,
  HelpCircle,
  ArrowLeft,
  Home,
  PieChart,
  BookOpen,
  Heart,
  FileText,
  TrendingUp,
  TrendingDown,
  ArrowLeftRight,
  ChevronDown,
  UserRound,
  KeyRound
} from 'lucide-react';
import { Screen } from '../types';
import { cn } from '../lib/utils';

interface SidebarProps {
  onLogout: () => void;
  currentScreen: Screen;
  onScreenChange: (screen: Screen) => void;
}

export function Sidebar({ currentScreen, onScreenChange, onLogout }: SidebarProps) {
  const [usersOpen, setUsersOpen] = useState(['user_list', 'user_form', 'profile_list', 'profile_form'].includes(currentScreen));
  const menuItems = [
    { id: 'dashboard', label: 'Dashboard', icon: Home },
    { id: 'ledger_book', label: 'Razão', icon: BookOpen },
    { id: 'livro_movimentacao', label: 'Livro de Movimentação', icon: ScrollText },
    { id: 'user_list', label: 'Cadastro de usuários', icon: ShieldCheck },
    { id: 'entities', label: 'Pessoas', icon: Users },
    { id: 'categories', label: 'Categorias', icon: Tag },
    { id: 'account_list', label: 'Contas', icon: Landmark },
    { id: 'transfer_list', label: 'Transferências', icon: ArrowLeftRight },
    { id: 'income_list', label: 'Receitas', icon: TrendingUp },
    { id: 'expense_list', label: 'Despesas', icon: TrendingDown },
    { id: 'family', label: 'Family Hub', icon: Heart },
    { id: 'reports', label: 'Relatórios', icon: PieChart },
    { id: 'import_invoice', label: 'Notas Fiscais', icon: FileText },
    { id: 'import_ofx', label: 'Importar OFX', icon: FileDown },
    { id: 'notification_settings', label: 'Notificações', icon: Bell },
    { id: 'general_settings', label: 'Configurações', icon: Settings2 },
    { id: 'platform_admin', label: 'Administração da plataforma', icon: Building2 },
  ];

  const activeScreen = currentScreen === 'user_form' ? 'user_list' : currentScreen;

  return (
    <aside className="w-64 h-full bg-white border-r border-border-subtle flex flex-col pt-8">
      <div className="px-6 mb-10 flex items-center gap-3">
        <div className="w-10 h-10 bg-brand-blue rounded-xl flex items-center justify-center text-white shadow-lg shadow-brand-blue/20">
          <Landmark size={24} strokeWidth={2.5} />
        </div>
        <div>
          <h1 className="text-xl font-display font-extrabold tracking-tight text-slate-900">Organomeno</h1>
          <p className="text-[10px] text-slate-400 font-bold uppercase tracking-widest leading-none"> Financeiro</p>
        </div>
      </div>

      <nav className="flex-1 px-4 space-y-1.5 overflow-y-auto custom-scrollbar">
        {menuItems.filter(item => item.id === 'user_list' ? pode('usuarios:ler') || pode('perfis:ler') : podeAcessarTela(item.id as Screen)).map((item) => item.id === 'user_list' ? (
          <div key={item.id}>
            <button aria-expanded={usersOpen} onClick={() => setUsersOpen(!usersOpen)} className={cn("w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold", ['user_list', 'user_form', 'profile_list', 'profile_form'].includes(currentScreen) ? 'bg-blue-50 text-blue-600' : 'text-slate-500 hover:bg-slate-50')}>
              <ShieldCheck size={20} /><span className="flex-1 text-left">Cadastro de usuários</span><ChevronRight size={16} className={usersOpen ? 'rotate-90' : ''} />
            </button>
            {usersOpen && <div className="ml-8 mt-1 space-y-1 border-l border-slate-100 pl-2">
              {[{ id: 'user_list', label: 'Usuários' }, { id: 'profile_list', label: 'Perfis de acesso' }].filter(child => podeAcessarTela(child.id as Screen)).map(child => <button key={child.id} onClick={() => onScreenChange(child.id as Screen)} className={cn('w-full text-left px-3 py-2 rounded-lg text-sm font-semibold', (child.id === 'user_list' ? ['user_list', 'user_form'] : ['profile_list', 'profile_form']).includes(currentScreen) ? 'bg-brand-blue text-white' : 'text-slate-500 hover:bg-slate-50')}>{child.label}</button>)}
            </div>}
          </div>
        ) : (
          <button
            key={item.id}
            onClick={() => onScreenChange(item.id as Screen)}
            className={cn(
              "w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold transition-all duration-200 group",
              activeScreen === item.id
                ? "bg-brand-blue text-white shadow-md shadow-brand-blue/15" 
                : "text-slate-500 hover:bg-slate-50 hover:text-slate-900"
            )}
          >
            <item.icon size={20} className={cn("transition-transform group-hover:scale-110", activeScreen === item.id ? "text-white" : "text-slate-400")} />
            <span className="flex-1 text-left">{item.label}</span>
          </button>
        ))}
      </nav>

      <div className="p-4 space-y-4 border-t border-border-subtle">
        {pode('lancamentos:escrever') && <button
          onClick={() => onScreenChange('register')}
          className="w-full bg-blue-600 hover:bg-blue-700 text-white font-bold py-3 px-4 rounded-xl flex items-center justify-center gap-2 transition-all shadow-lg shadow-blue-100 active:scale-95"
        >
          <PlusCircle size={18} />
          <span>Add Transaction</span>
        </button>}

        <div className="space-y-1">
          <button className="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold text-slate-500 hover:bg-slate-50 hover:text-slate-900 transition-colors">
            <HelpCircle size={20} />
            <span>Help Center</span>
          </button>
          <button 
            onClick={onLogout}
            className="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold text-slate-500 hover:bg-red-50 hover:text-red-600 transition-colors"
          >
            <LogOut size={20} />
            <span>Logout</span>
          </button>
        </div>
      </div>
    </aside>
  );
}

interface TopbarProps {
  onLogout: () => void;
  currentScreen: Screen;
  onScreenChange: (screen: Screen) => void;
}

export function Topbar({ currentScreen, onScreenChange, onLogout }: TopbarProps) {
  const usuario = sessaoAtual();
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const accountMenu = useRef<HTMLDivElement>(null);
  const accountButton = useRef<HTMLButtonElement>(null);
  const nome = usuario?.nome?.trim() || 'Minha conta';
  const partesNome = nome.split(/\s+/);
  const iniciais = (partesNome[0][0] + (partesNome.length > 1 ? partesNome[partesNome.length - 1][0] : '')).toLocaleUpperCase('pt-BR');
  const perfil = usuario?.nomePerfil || usuario?.papel || '';
  const accountOptions = [
    { screen: 'account_settings' as Screen, label: 'Minha conta', icon: UserRound },
    { screen: 'account_security' as Screen, label: 'Alterar senha', icon: KeyRound },
    { screen: 'notification_settings' as Screen, label: 'Preferências de notificações', icon: Bell },
    { screen: 'general_settings' as Screen, label: 'Configurações', icon: Settings },
  ].filter(item => podeAcessarTela(item.screen));

  useEffect(() => { setAccountMenuOpen(false); }, [currentScreen]);
  useEffect(() => {
    if (!accountMenuOpen) return;
    const closeOutside = (event: PointerEvent) => {
      if (!accountMenu.current?.contains(event.target as Node)) setAccountMenuOpen(false);
    };
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') { setAccountMenuOpen(false); accountButton.current?.focus(); }
    };
    document.addEventListener('pointerdown', closeOutside);
    document.addEventListener('keydown', onKeyDown);
    return () => { document.removeEventListener('pointerdown', closeOutside); document.removeEventListener('keydown', onKeyDown); };
  }, [accountMenuOpen]);

  const openAccountMenu = (focusLast = false) => {
    setAccountMenuOpen(true);
    requestAnimationFrame(() => {
      const items = accountMenu.current?.querySelectorAll<HTMLButtonElement>('[role="menuitem"]');
      if (items?.length) items[focusLast ? items.length - 1 : 0].focus();
    });
  };

  const navItems = [
    { id: 'dashboard', label: 'Dashboard' },
    { id: 'ledger_book', label: 'Transactions' },
    { id: 'accounts', label: 'Accounts' },
    { id: 'ledger', label: 'Budget' },
  ];

  const isDetailView = currentScreen === 'transaction_detail';

  return (
    <header className="h-16 bg-white border-b border-border-subtle flex items-center justify-between px-8 sticky top-0 z-30 font-sans">
      <div className="flex items-center gap-12">
        <div className="flex items-center gap-4">
          {isDetailView && (
            <button 
              onClick={() => onScreenChange('ledger_book')}
              className="p-2 -ml-2 text-slate-400 hover:bg-slate-50 rounded-full transition-colors"
            >
              <ArrowLeft size={20} />
            </button>
          )}
          <h2 className="text-lg font-display font-black text-slate-900 tracking-tight">Organomeno</h2>
        </div>
        
        {!isDetailView && (
          <nav className="hidden md:flex items-center gap-8">
            {navItems.filter(item => podeAcessarTela(item.id as Screen)).map((item) => (
              <button 
                key={item.id}
                onClick={() => onScreenChange(item.id as Screen)}
                className={cn(
                  "text-sm font-bold transition-all relative py-5",
                  (currentScreen === item.id || (currentScreen === 'ledger_book' && item.id === 'ledger_book')) 
                    ? "text-blue-600 after:absolute after:bottom-0 after:left-0 after:right-0 after:h-0.5 after:bg-blue-600" 
                    : "text-slate-400 hover:text-slate-900"
                )}
              >
                {item.label}
              </button>
            ))}
          </nav>
        )}

        {isDetailView && (
          <nav className="hidden md:flex items-center gap-8">
            {navItems.filter(item => podeAcessarTela(item.id as Screen)).map((item) => (
              <button 
                key={item.id}
                className={cn(
                  "text-sm font-bold transition-all relative py-5 text-slate-400 cursor-not-allowed",
                  item.id === 'ledger_book' ? "text-blue-600" : ""
                )}
              >
                {item.label}
              </button>
            ))}
          </nav>
        )}
      </div>

      <div className="flex items-center gap-6">
        <div className="flex items-center gap-4">
          {podeAcessarTela('notification_settings') && <button
            aria-label="Notificações"
            onClick={() => onScreenChange('notification_settings')}
            className="p-2 text-slate-400 hover:bg-slate-50 rounded-full transition-colors relative"
          >
            <Bell size={20} />
          </button>}
          {podeAcessarTela('general_settings') && <button
            aria-label="Configurações"
            onClick={() => onScreenChange('general_settings')}
            className="p-2 text-slate-400 hover:bg-slate-50 rounded-full transition-colors"
          >
            <Settings size={20} />
          </button>}
        </div>

        <div ref={accountMenu} className="relative pl-4 sm:pl-6 border-l border-slate-100" onBlur={event => {
          if (event.relatedTarget && !event.currentTarget.contains(event.relatedTarget as Node)) setAccountMenuOpen(false);
        }}>
          <button ref={accountButton} type="button" aria-label={`Abrir menu da conta de ${nome}`} aria-haspopup="menu" aria-expanded={accountMenuOpen} aria-controls="account-menu"
            onClick={() => setAccountMenuOpen(open => !open)}
            onKeyDown={event => {
              if (event.key === 'ArrowDown' || event.key === 'ArrowUp') { event.preventDefault(); openAccountMenu(event.key === 'ArrowUp'); }
            }}
            className="flex items-center gap-3 rounded-xl p-1.5 text-left hover:bg-slate-50 transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600">
            <span aria-hidden="true" className="w-10 h-10 shrink-0 rounded-full bg-blue-50 border border-blue-100 text-blue-700 flex items-center justify-center text-sm font-black">{iniciais}</span>
            <span className="hidden lg:block max-w-40"><span className="block truncate text-sm font-bold text-slate-900">{nome}</span><span className="block truncate text-xs text-slate-500">{perfil}</span></span>
            <ChevronDown aria-hidden="true" size={16} className={cn('text-slate-400 transition-transform', accountMenuOpen && 'rotate-180')} />
          </button>
          {accountMenuOpen && <div id="account-menu" role="menu" aria-label="Opções da conta" className="absolute right-0 top-full mt-3 w-80 max-w-[calc(100vw-2rem)] rounded-2xl border border-slate-100 bg-white shadow-xl shadow-slate-200/60 overflow-hidden"
            onKeyDown={event => {
              const items = Array.from((event.currentTarget as HTMLDivElement).querySelectorAll<HTMLButtonElement>('[role="menuitem"]'));
              const index = items.indexOf(document.activeElement as HTMLButtonElement);
              let next: number | undefined;
              if (event.key === 'ArrowDown') next = (index + 1) % items.length;
              if (event.key === 'ArrowUp') next = (index - 1 + items.length) % items.length;
              if (event.key === 'Home') next = 0;
              if (event.key === 'End') next = items.length - 1;
              if (next != null) { event.preventDefault(); items[next]?.focus(); }
            }}>
            <div role="presentation" className="px-5 py-4 border-b border-slate-100 bg-slate-50/60">
              <p className="font-bold text-slate-900 truncate" title={nome}>{nome}</p>
              <p className="text-sm text-slate-500 truncate mt-1" title={usuario?.email}>{usuario?.email}</p>
              <div className="flex items-center gap-1.5 text-xs font-semibold text-blue-600 mt-3"><ShieldCheck size={14} /><span className="truncate">{perfil}</span></div>
              {usuario?.nomeGrupoFamiliar && <p className="text-xs text-slate-400 truncate mt-1">{usuario.nomeGrupoFamiliar}</p>}
            </div>
            <div role="presentation" className="p-2">
              {accountOptions.map(item => <button key={item.screen} type="button" role="menuitem" onClick={() => { setAccountMenuOpen(false); onScreenChange(item.screen); }} className="w-full flex items-center gap-3 rounded-xl px-3 py-3 text-sm font-semibold text-slate-600 hover:bg-blue-50 hover:text-blue-600 focus:bg-blue-50 focus:text-blue-600 focus:outline-none"><item.icon size={18} />{item.label}</button>)}
            </div>
            <div role="presentation" className="p-2 border-t border-slate-100"><button type="button" role="menuitem" onClick={() => { setAccountMenuOpen(false); onLogout(); }} className="w-full flex items-center gap-3 rounded-xl px-3 py-3 text-sm font-semibold text-rose-600 hover:bg-rose-50 focus:bg-rose-50 focus:outline-none"><LogOut size={18} />Sair</button></div>
          </div>}
        </div>
      </div>
    </header>
  );
}
