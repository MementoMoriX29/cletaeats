// Mapa base (OpenStreetMap estándar, sin llave de API) y punto de partida: Heredia centro.
// Las teselas de OpenStreetMap se pueden usar con atribución y tráfico moderado:
// https://operations.osmfoundation.org/policies/tiles/
import type { Point } from '../../lib/types';

export const HEREDIA: Point = { lat: 9.9985, lng: -84.1172 };

export const TILE_URL = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
export const TILE_ATTRIBUTION =
  '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>';
