import React from 'react';
import { Plus } from 'lucide-react';
import { podeAcessarTela } from '../lib/access';
import { Screen } from '../types';
import { MovementBook } from './MovementBook';

interface LedgerBookProps {
  onNavigate: (screen: Screen) => void;
}

export function LedgerBook({ onNavigate }: LedgerBookProps) {
  return <MovementBook actions={podeAcessarTela('register') ? (
    <button type="button" onClick={() => onNavigate('register')} className="flex items-center gap-2 px-5 py-3 border border-slate-200 bg-white hover:bg-slate-50 rounded-xl text-sm font-bold text-slate-700">
      <Plus size={18} />Lançamento Manual
    </button>
  ) : undefined} />;
}
