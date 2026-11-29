// Marca: un pin de mapa con una rueda de bicicleta (la "cleta") adentro.
// Mismo dibujo en la app Android (Brand.kt), el ícono de la app y el favicon.
export function WheelMark({ className = 'h-8 w-[23px]' }: { className?: string }) {
  return (
    <svg viewBox="0 0 168 236" className={className} aria-hidden="true">
      <path d="M84 236C58 204 0 150 0 84A84 84 0 1 1 168 84C168 150 110 204 84 236Z" fill="#0E6B4E" />
      <circle cx="84" cy="84" r="50" fill="none" stroke="#fff" strokeWidth="9.5" />
      <path d="M95.7 95.7L114.2 114.2M72.3 95.7L53.8 114.2M72.3 72.3L53.8 53.8M95.7 72.3L114.2 53.8" stroke="#fff" strokeWidth="5.2" />
      <circle cx="84" cy="84" r="14" fill="#fff" />
      <circle cx="84" cy="84" r="5.2" fill="#0E6B4E" />
    </svg>
  );
}

// compact: en pantallas chicas muestra solo el ícono
export function Logo({ suffix, className = '', compact = false }: { suffix?: string; className?: string; compact?: boolean }) {
  return (
    <span className={`inline-flex items-center gap-2 ${className}`}>
      <WheelMark />
      <span className={compact ? 'hidden flex-col sm:flex' : 'flex flex-col'}>
        <span className="font-wide text-[19px] font-extrabold leading-none tracking-tight text-ink">Cleta<span className="text-brand-600">Eats</span></span>
        {suffix && <span className="mt-1 text-[11px] font-bold uppercase leading-none tracking-[0.08em] text-brand-700">{suffix}</span>}
      </span>
    </span>
  );
}
