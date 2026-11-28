// Modo repartidor: pensado para el celular, con navegación abajo. Es la misma cuenta con la que se pide
// comida; desde el encabezado se vuelve al modo cliente.
import { Suspense, useEffect } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Home, LogOut, ShoppingBag, UserRound, Wallet } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { get } from '../../lib/api';
import { saveMode } from '../../lib/mode';
import type { CourierDashboard } from '../../lib/types';
import { Logo } from '../brand/Logo';
import { IconButton } from '../ui/Button';
import { PageSpinner } from '../ui/Spinner';

const TABS = [
  { to: '/repartidor', label: 'Inicio', Icon: Home, end: true },
  { to: '/repartidor/ganancias', label: 'Ganancias', Icon: Wallet, end: false },
  { to: '/repartidor/cuenta', label: 'Cuenta', Icon: UserRound, end: false },
];

export function CourierLayout() {
  const { logout } = useAuth();
  // El estado de la solicitud sale del servidor (soporte la puede aprobar mientras la pantalla está abierta)
  const { data } = useQuery({ queryKey: ['courier'], queryFn: () => get<CourierDashboard>('/courier/me') });
  const active = data?.profile.status === 'active';

  useEffect(() => saveMode('courier'), []);

  return (
    <div className="flex min-h-dvh flex-col bg-canvas">
      <header className="sticky top-0 z-40 border-b border-line bg-white">
        <div className="mx-auto flex h-14 max-w-lg items-center justify-between gap-2 px-4">
          <Logo suffix="Repartidores" />
          <div className="flex items-center gap-1">
            <Link to="/" onClick={() => saveMode('client')}
              className="inline-flex h-9 items-center gap-1.5 rounded-full px-3 text-sm font-semibold hover:bg-canvas">
              <ShoppingBag className="h-4 w-4" aria-hidden="true" /> Pedir comida
            </Link>
            <IconButton label="Cerrar sesión" onClick={logout}><LogOut className="h-5 w-5" /></IconButton>
          </div>
        </div>
      </header>
      <main className="mx-auto w-full max-w-lg flex-1 px-4 pb-28 pt-4">
        <Suspense fallback={<PageSpinner />}><Outlet /></Suspense>
      </main>
      {active && (
        <nav aria-label="Secciones" className="fixed inset-x-0 bottom-0 z-40 border-t border-line bg-white pb-[env(safe-area-inset-bottom)]">
          <div className="mx-auto grid max-w-lg grid-cols-3">
            {TABS.map(({ to, label, Icon, end }) => (
              <NavLink key={to} to={to} end={end}
                className={({ isActive }) => `flex flex-col items-center gap-0.5 py-2.5 text-xs font-semibold ${isActive ? 'text-brand-700' : 'text-ink-3'}`}>
                <Icon className="h-5 w-5" aria-hidden="true" />{label}
              </NavLink>
            ))}
          </div>
        </nav>
      )}
    </div>
  );
}
