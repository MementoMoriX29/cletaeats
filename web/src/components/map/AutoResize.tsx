// Leaflet calcula su tamaño al crearse. Dentro de un modal o de una sección que se acomoda después
// (animaciones, carga diferida), ese tamaño sale mal y el mapa queda gris o a medias.
// Esto lo vuelve a medir cada vez que cambia el tamaño del contenedor.
import { useEffect } from 'react';
import { useMap } from 'react-leaflet';

export function AutoResize() {
  const map = useMap();
  useEffect(() => {
    const container = map.getContainer();
    const refresh = () => map.invalidateSize();
    const timer = window.setTimeout(refresh, 250);
    if (typeof ResizeObserver === 'undefined') return () => window.clearTimeout(timer);
    const observer = new ResizeObserver(refresh);
    observer.observe(container);
    return () => {
      window.clearTimeout(timer);
      observer.disconnect();
    };
  }, [map]);
  return null;
}
