// Dirección aproximada de un punto del mapa (geocodificación inversa con Nominatim, de OpenStreetMap).
// Sirve para completar el campo "Dirección" apenas la persona marca el punto, como hacen las apps de delivery.
// Uso gratuito con poco tráfico: máximo una consulta por segundo (https://operations.osmfoundation.org/policies/nominatim/).
import type { Point } from './types';

interface NominatimAddress {
  road?: string;
  pedestrian?: string;
  neighbourhood?: string;
  suburb?: string;
  quarter?: string;
  hamlet?: string;
  village?: string;
  town?: string;
  city?: string;
  municipality?: string;
  county?: string;
}

export async function reverseGeocode(point: Point, signal?: AbortSignal): Promise<string | null> {
  const url = new URL('https://nominatim.openstreetmap.org/reverse');
  url.search = new URLSearchParams({
    format: 'jsonv2',
    lat: String(point.lat),
    lon: String(point.lng),
    zoom: '18',
    addressdetails: '1',
    'accept-language': 'es',
  }).toString();
  try {
    const response = await fetch(url, { signal, headers: { Accept: 'application/json' } });
    if (!response.ok) return null;
    const data = (await response.json()) as { address?: NominatimAddress };
    const a = data.address;
    if (!a) return null;
    // Calle, barrio y distrito o ciudad: lo que una persona de Costa Rica reconoce
    const parts = [
      a.road ?? a.pedestrian,
      a.neighbourhood ?? a.suburb ?? a.quarter ?? a.hamlet,
      a.village ?? a.town ?? a.city ?? a.municipality ?? a.county,
    ].filter((part): part is string => Boolean(part));
    const unique = parts.filter((part, index) => parts.indexOf(part) === index);
    return unique.length ? unique.join(', ') : null;
  } catch {
    return null; // sin conexión o cancelada: la persona la escribe
  }
}
