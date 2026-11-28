// Modo de la cuenta en este navegador: una persona aprobada como repartidora alterna entre pedir comida
// y repartir con la misma cuenta. Se recuerda para que, al volver a ingresar, abra donde estaba.
import { readJson, writeJson } from './storage';

export type AppMode = 'client' | 'courier';

const KEY = 'cleta.mode';

export const readMode = (): AppMode => (readJson<AppMode>(KEY, 'client') === 'courier' ? 'courier' : 'client');
export const saveMode = (mode: AppMode) => writeJson(KEY, mode);
