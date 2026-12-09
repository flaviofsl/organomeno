import React, { useCallback, useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { AccountSettings } from './components/AccountSettings';
import { Sidebar, Topbar } from './components/Navigation';
import { cn } from './lib/utils';
import { Dashboard } from './components/Dashboard';
import { Ledger } from './components/Ledger';
import { RegisterEntry } from './components/RegisterEntry';
import { Accounts } from './components/Accounts';
import { FamilyHub } from './components/FamilyHub';
import { FamilyStructure } from './components/FamilyStructure';
import { Providers } from './components/Providers';
import { Dependents } from './components/Dependents';
import { Categories } from './components/Categories';
import { ImportOFX } from './components/ImportOFX';
import { MovementBook } from './components/MovementBook';
import { LedgerBook } from './components/LedgerBook';
import { TransactionDetail } from './components/TransactionDetail';
import { RegisterCategory } from './components/RegisterCategory';
import { RegisterAccount } from './components/RegisterAccount';
import { LedgerPrintPreview } from './components/LedgerPrintPreview';
import { MaintainTransaction } from './components/MaintainTransaction';
import { AddFamilyMember } from './components/AddFamilyMember';
import { NotificationSettings } from './components/NotificationSettings';
import { GeneralSettings } from './components/GeneralSettings';
import { PeopleEntities } from './components/PeopleEntities';
import { CategoryList } from './components/CategoryList';
import { AccountList } from './components/AccountList';
import { AccountForm } from './components/AccountForm';
import { TransferList } from './components/TransferList';
import { TransferForm } from './components/TransferForm';
import { ImportInvoice } from './components/ImportInvoice';
import { usuarioAtual, encerrarSessao } from './lib/api';
import { pode, podeAcessarTela, sessaoAtual } from './lib/access';
import { ProfileList, ProfileForm } from './components/ProfileManagement';
import { UserList } from './components/UserList';
import { UserForm } from './components/UserForm';
import { IncomeList } from './components/IncomeList';
import { ExpenseList } from './components/ExpenseList';
import { RegisterUser } from './components/RegisterUser';
import { Login } from './components/Login';
import { ForgotPassword } from './components/ForgotPassword';
import { ResetPassword } from './components/ResetPassword';
import { PlatformAdmin } from './components/PlatformAdmin';
import { NavigateFn, Screen } from './types';
import { pathToScreen, screenToPath } from './lib/routing';

function idFromUrl(): number | undefined {
  const id = new URLSearchParams(window.location.search).get('id');
  if (!id) return undefined;
  const parsed = Number(id);
  return Number.isFinite(parsed) ? parsed : undefined;
}

export default function App() {
  const [currentScreen, setCurrentScreen] = useState<Screen>(() =>
    pathToScreen(window.location.pathname)
  );

  const [sessionError, setSessionError] = useState<string | null>(null);
  const [checkingSession, setCheckingSession] = useState(true);
  const [, refreshSession] = useState(0);
  const isAuthScreen = currentScreen === 'login' || currentScreen === 'register_user' || currentScreen === 'forgot_password' || currentScreen === 'reset_password';

  const navigateTo = useCallback<NavigateFn>((screen, query) => {
    setCurrentScreen(screen);
    let path = screenToPath(screen);
    if (query && Object.keys(query).length > 0) {
      path += `?${new URLSearchParams(query).toString()}`;
    }
    const current = `${window.location.pathname}${window.location.search}`;
    if (current !== path) {
      window.history.pushState({ screen }, '', path);
    }
  }, []);

  useEffect(() => {
    const onPopState = () => {
      setCurrentScreen(pathToScreen(window.location.pathname));
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  useEffect(() => {
    let disposed = false;
    const expire = () => {
      localStorage.removeItem('auth_token');
      localStorage.removeItem('user_info');
      if (!disposed) { refreshSession(n => n + 1); navigateTo('login'); }
    };
    const verify = async () => {
      if (!localStorage.getItem('auth_token')) {
        if (!isAuthScreen) expire();
        setCheckingSession(false);
        return;
      }
      try {
        const usuario = await usuarioAtual();
        if (!disposed) setSessionError(null);
        if (!disposed) { localStorage.setItem('user_info', JSON.stringify(usuario)); refreshSession(n => n + 1); }
      } catch {
        if (!disposed && !localStorage.getItem('auth_token')) expire();
        else if (!disposed) setSessionError('Não foi possível validar sua sessão. Verifique a conexão e recarregue a página.');
      } finally { if (!disposed) setCheckingSession(false); }
    };
    if (!isAuthScreen) setCheckingSession(true);
    verify();
    window.addEventListener('session-expired', expire);
    window.addEventListener('permissions-changed', verify);
    window.addEventListener('account-updated', verify);
    window.addEventListener('focus', verify);
    return () => {
      disposed = true;
      window.removeEventListener('session-expired', expire);
      window.removeEventListener('permissions-changed', verify);
      window.removeEventListener('account-updated', verify);
      window.removeEventListener('focus', verify);
    };
  }, [currentScreen, navigateTo]);

  const logout = async () => {
    try { await encerrarSessao(); } catch { /* A sessão local é sempre encerrada. */ } finally {
      localStorage.removeItem('auth_token'); localStorage.removeItem('user_info'); navigateTo('login');
    }
  };

  const renderScreen = () => {
    if (!isAuthScreen && checkingSession) return <p className="p-8 text-slate-500">Verificando acesso...</p>;
    if (!isAuthScreen && sessionError) return <p role="alert" className="p-8 text-rose-600">{sessionError}</p>;
    if (!isAuthScreen && !sessaoAtual()) return null;
    if (!isAuthScreen && (!podeAcessarTela(currentScreen) || (currentScreen === 'profile_form' && idFromUrl() == null && !pode('perfis:escrever')))) return (
      <div role="alert" className="harmony-card p-8 space-y-3"><h2 className="text-2xl font-bold text-slate-900">Acesso não permitido</h2><p className="text-slate-500">Seu perfil não permite acessar esta tela. Selecione uma opção disponível no menu ou solicite acesso ao administrador.</p></div>
    );
    switch (currentScreen) {
      case 'dashboard':
        return <Dashboard />;
      case 'ledger':
        return <Ledger />;
      case 'register':
        return <RegisterEntry onNavigate={navigateTo} />;
      case 'accounts':
        return <Accounts onNavigate={navigateTo} />;
      case 'family':
        return <FamilyHub onNavigate={navigateTo} />;
      case 'family_structure':
        return <FamilyStructure onNavigate={navigateTo} />;
      case 'providers':
        return <Providers onNavigate={navigateTo} />;
      case 'dependents':
        return <Dependents onNavigate={navigateTo} />;
      case 'categories':
        return <Categories onNavigate={navigateTo} />;
      case 'register_category':
        return <RegisterCategory onNavigate={navigateTo} categoriaId={idFromUrl()} />;
      case 'register_account':
        return <RegisterAccount onNavigate={navigateTo} />;
      case 'ledger_print_preview':
        return <LedgerPrintPreview onNavigate={navigateTo} />;
      case 'maintain_transaction':
        return <MaintainTransaction onNavigate={navigateTo} />;
      case 'add_family_member':
        return <AddFamilyMember onNavigate={navigateTo} membroId={idFromUrl()} />;
      case 'notification_settings':
        return <NotificationSettings onNavigate={navigateTo} />;
      case 'general_settings':
        return <GeneralSettings onNavigate={navigateTo} />;
      case 'entities':
        return <PeopleEntities onNavigate={navigateTo} />;
      case 'category_list':
        return <CategoryList onNavigate={navigateTo} />;
      case 'category_form':
        return <RegisterCategory onNavigate={navigateTo} categoriaId={idFromUrl()} />;
      case 'account_list':
        return <AccountList onNavigate={navigateTo} />;
      case 'account_form':
        return <AccountForm onNavigate={navigateTo} contaId={idFromUrl()} />;
      case 'transfer_list':
        return <TransferList onNavigate={navigateTo} />;
      case 'transfer_form':
        return <TransferForm onNavigate={navigateTo} transferenciaId={idFromUrl()} />;
      case 'import_invoice':
        return <ImportInvoice onNavigate={navigateTo} />;
      case 'account_settings':
        return <AccountSettings onNavigate={navigateTo} />;
      case 'account_security':
        return <AccountSettings onNavigate={navigateTo} security />;
      case 'profile_list':
        return <ProfileList onNavigate={navigateTo} />;
      case 'profile_form':
        return <ProfileForm onNavigate={navigateTo} perfilId={idFromUrl()} />;
      case 'user_list':
        return <UserList onNavigate={navigateTo} />;
      case 'user_form':
        return <UserForm onNavigate={navigateTo} usuarioId={idFromUrl()} />;
      case 'income_list':
        return <IncomeList onNavigate={navigateTo} />;
      case 'expense_list':
        return <ExpenseList onNavigate={navigateTo} />;
      case 'register_income':
        return <RegisterEntry onNavigate={navigateTo} defaultType="income" />;
      case 'register_expense':
        return <RegisterEntry onNavigate={navigateTo} defaultType="expense" />;
      case 'livro_movimentacao':
        return <MovementBook />;
      case 'ledger_book':
        return <LedgerBook onNavigate={navigateTo} />;
      case 'transaction_detail':
        return <TransactionDetail onNavigate={navigateTo} />;
      case 'import_ofx':
        return <ImportOFX />;
      case 'register_user':
        return <RegisterUser onNavigate={navigateTo} />;
      case 'login':
        return <Login onNavigate={navigateTo} />;
      case 'forgot_password':
        return <ForgotPassword onNavigate={navigateTo} />;
      case 'platform_admin':
        return <PlatformAdmin />;
      case 'reset_password':
        return <ResetPassword onNavigate={navigateTo} />;
      default:
        return <Dashboard />;
    }
  };

  return (
    <div className="flex h-screen w-full bg-harmony-gray overflow-hidden">
      {/* Sidebar - Fixed */}
      {!isAuthScreen && <Sidebar currentScreen={currentScreen} onScreenChange={navigateTo} onLogout={logout} />}

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 relative h-full">
        {!isAuthScreen && <Topbar currentScreen={currentScreen} onScreenChange={navigateTo} onLogout={logout} />}
        
        <main className={cn("flex-1 overflow-y-auto custom-scrollbar", !isAuthScreen ? "p-8" : "p-4 flex items-center justify-center")}>
          <div className={cn("w-full mx-auto", !isAuthScreen ? "max-w-6xl" : "max-w-4xl")}>
            <AnimatePresence mode="wait">
              <motion.div
                key={currentScreen}
                initial={{ opacity: 0, x: 10 }}
                animate={{ opacity: 1, x: 0 }}
                exit={{ opacity: 0, x: -10 }}
                transition={{ duration: 0.25, ease: "easeOut" }}
              >
                {renderScreen()}
              </motion.div>
            </AnimatePresence>
          </div>
        </main>
        
        {/* Subtle Decorative Elements */}
        <div className="absolute bottom-0 right-0 p-8 pointer-events-none opacity-[0.03] select-none uppercase font-display font-black text-9xl tracking-tighter leading-none">
          Harmony
        </div>
      </div>
    </div>
  );
}
