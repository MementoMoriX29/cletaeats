// Sesión: un solo login para todos los roles. El token se guarda en este navegador y se valida al abrir la app.
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import toast from 'react-hot-toast';
import { get, post, setAuthToken, setUnauthorizedHandler } from '../lib/api';
import { readJson, writeJson } from '../lib/storage';
import { readMode } from '../lib/mode';
import type { Session, User, Vehicle } from '../lib/types';

const STORAGE_KEY = 'cleta.session';

export interface RegisterInput {
  name: string;
  email: string;
  phone: string;
  password: string;
}

// Lo que agrega una persona con cuenta para repartir (los demás datos ya los tiene la cuenta)
export interface CourierApplication {
  national_id: string;
  vehicle: Vehicle;
}

// Un restaurante que se registra solo: datos del negocio y la cuenta de su dueño
export interface RestaurantRegistration {
  name: string;
  tax_id: string;
  category: string;
  phone: string;
  address: string;
  lat: number | undefined;
  lng: number | undefined;
  owner: RegisterInput;
}

interface AuthValue {
  user: User | null;
  token: string | null;
  ready: boolean;
  login: (email: string, password: string) => Promise<User>;
  register: (input: RegisterInput) => Promise<User>;
  applyAsCourier: (input: CourierApplication) => Promise<User>;
  registerRestaurant: (input: RestaurantRegistration) => Promise<User>;
  logout: () => void;
  updateUser: (user: User) => void;
  replaceSession: (session: Session) => void;
}

const AuthContext = createContext<AuthValue | null>(null);

// Pantalla de inicio después de iniciar sesión. Quien también reparte vuelve al modo que usó por última vez.
export const homeFor = (user: User) => {
  if (user.role === 'restaurant') return '/negocio';
  if (user.role === 'admin') return '/admin';
  return user.courier && readMode() === 'courier' ? '/repartidor' : '/';
};

// A dónde puede volver cada cuenta después de ingresar o registrarse (?next=…). Solo rutas propias de su rol.
// El modo repartidor (/repartidor) solo si la persona ya tiene ese perfil; si no, va a su inicio normal.
// La solicitud (/repartidores) sí, porque quien llegó desde ahí quiere terminarla.
export const allowedNext = (user: User, next: string | null) => {
  if (!next?.startsWith('/') || next.startsWith('//')) return null;
  const prefixes: Record<User['role'], string[]> = {
    client: ['/checkout', '/pedidos', '/cuenta', '/restaurante', '/repartidores', ...(user.courier ? ['/repartidor'] : [])],
    restaurant: ['/negocio'],
    admin: ['/admin'],
  };
  return prefixes[user.role].some((prefix) => next.startsWith(prefix)) ? next : null;
};

// El ingreso o el registro empezó en la página para repartir
export const fromCourierApply = (next: string | null) => next?.startsWith('/repartidores') ?? false;

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [session, setSession] = useState<Session | null>(() => {
    const stored = readJson<Session | null>(STORAGE_KEY, null);
    setAuthToken(stored?.token ?? null);
    return stored;
  });
  const [ready, setReady] = useState(() => !session);

  const applySession = useCallback((next: Session | null) => {
    setAuthToken(next?.token ?? null);
    writeJson(STORAGE_KEY, next);
    setSession(next);
  }, []);

  const logout = useCallback(() => {
    applySession(null);
    queryClient.clear();
  }, [applySession, queryClient]);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      applySession(null);
      queryClient.clear();
      toast('Tu sesión terminó. Iniciá sesión de nuevo.', { id: 'session-ended' });
    });
  }, [applySession, queryClient]);

  // Revalida la sesión guardada (puede haber sido suspendida o cerrada desde otro dispositivo)
  useEffect(() => {
    const stored = readJson<Session | null>(STORAGE_KEY, null);
    if (!stored) return;
    get<User>('/me')
      .then((user) => applySession({ token: stored.token, user }))
      .catch(() => undefined)
      .finally(() => setReady(true));
  }, [applySession]);

  const value = useMemo<AuthValue>(() => ({
    user: session?.user ?? null,
    token: session?.token ?? null,
    ready,
    async login(email, password) {
      const next = await post<Session>('/auth/login', { email, password });
      queryClient.clear();
      applySession(next);
      return next.user;
    },
    async register(input) {
      const next = await post<Session>('/auth/register', input);
      applySession(next);
      return next.user;
    },
    // Cuenta del dueño + restaurante en revisión
    async registerRestaurant(input) {
      const next = await post<Session>('/auth/register-restaurant', input);
      queryClient.clear();
      applySession(next);
      return next.user;
    },
    // Con sesión de cliente: la misma cuenta pide repartir
    async applyAsCourier(input) {
      const { user } = await post<{ user: User }>('/me/courier-application', input);
      if (session) applySession({ ...session, user });
      return user;
    },
    logout,
    updateUser(user) {
      if (session) applySession({ ...session, user });
    },
    replaceSession: applySession,
  }), [session, ready, applySession, logout, queryClient]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => {
  const value = useContext(AuthContext);
  if (!value) throw new Error('useAuth fuera de AuthProvider');
  return value;
};
