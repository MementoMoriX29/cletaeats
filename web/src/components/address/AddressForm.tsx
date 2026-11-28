// Formulario de dirección, como en las apps de delivery: primero el punto en el mapa, y la dirección
// se completa sola a partir de ese punto. En Costa Rica se agregan señas para el repartidor.
import { lazy, Suspense, useEffect, useRef, useState, type FormEvent } from 'react';
import type { Point } from '../../lib/types';
import { reverseGeocode } from '../../lib/geocode';
import { Field, Input } from '../ui/Field';
import { Button } from '../ui/Button';
import { Skeleton } from '../ui/Skeleton';

// El mapa (Leaflet) se descarga recién cuando se abre el formulario
const LocationPicker = lazy(() => import('../map/LocationPicker').then((m) => ({ default: m.LocationPicker })));

export interface AddressValues {
  label: string;
  line: string;
  details: string;
  point: Point | null;
}

interface AddressFormProps {
  initial?: Partial<AddressValues>;
  /** Cliente con cuenta: guarda la dirección con un nombre. Sin cuenta: solo hace falta el punto. */
  withLabel?: boolean;
  submitLabel: string;
  saving?: boolean;
  serverErrors?: Record<string, string>;
  onSubmit: (values: AddressValues & { point: Point }) => void;
}

const LABELS = ['Casa', 'Trabajo', 'Universidad'];

export function AddressForm({ initial, withLabel = true, submitLabel, saving, serverErrors = {}, onSubmit }: AddressFormProps) {
  const [values, setValues] = useState<AddressValues>({
    label: initial?.label ?? 'Casa',
    line: initial?.line ?? '',
    details: initial?.details ?? '',
    point: initial?.point ?? null,
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [looking, setLooking] = useState(false);
  // Si la persona escribió la dirección a mano, mover el punto ya no se la cambia
  const typed = useRef(Boolean(initial?.line));
  const formRef = useRef<HTMLFormElement>(null);
  const set = (patch: Partial<AddressValues>) => setValues((current) => ({ ...current, ...patch }));

  // Cada vez que se mueve el punto, se busca la dirección (con una pausa para no consultar en cada clic)
  useEffect(() => {
    if (!values.point || typed.current) return;
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      setLooking(true);
      const line = await reverseGeocode(values.point!, controller.signal);
      if (!controller.signal.aborted) {
        if (line && !typed.current) setValues((current) => ({ ...current, line }));
        setLooking(false);
      }
    }, 600);
    return () => {
      controller.abort();
      window.clearTimeout(timer);
    };
  }, [values.point]);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    const next: Record<string, string> = {};
    if (!values.point) next.point = 'Marcá en el mapa dónde hay que entregar';
    if (withLabel && values.line.trim().length < 5) next.line = 'Escribí la dirección';
    if (withLabel && !values.label.trim()) next.label = 'Ponele un nombre';
    setErrors(next);
    if (Object.keys(next).length || !values.point) {
      // Lleva a la vista el primer campo con error (el botón queda abajo y si no, parece que no pasó nada)
      requestAnimationFrame(() => {
        formRef.current?.querySelector<HTMLElement>('[aria-invalid="true"], [data-error]')
          ?.scrollIntoView({ behavior: 'smooth', block: 'center' });
      });
      return;
    }
    onSubmit({ ...values, line: values.line.trim() || 'Punto marcado en el mapa', point: values.point });
  };

  const error = (key: string) => errors[key] ?? serverErrors[key];
  const pointError = error('point') ?? error('lat');

  return (
    <form ref={formRef} onSubmit={submit} className="space-y-4" noValidate>
      <div>
        <Suspense fallback={<Skeleton className="h-64" />}>
          <LocationPicker value={values.point} onChange={(point) => set({ point })} />
        </Suspense>
        {pointError && <p data-error className="mt-1.5 text-sm text-danger-600">{pointError}</p>}
      </div>

      <Field label="Dirección" hint={looking ? 'Buscando la dirección…' : values.point ? 'Revisala y agregá una referencia si hace falta.' : undefined}
        error={error('line')}>
        {(props) => (
          <Input {...props} value={values.line} maxLength={200} autoComplete="street-address"
            onChange={(e) => {
              typed.current = true;
              set({ line: e.target.value });
            }} />
        )}
      </Field>

      <Field label="Señas para el repartidor (opcional)" hint="Color de la casa, portón, número de apartamento." error={error('details')}>
        {(props) => (
          <Input {...props} value={values.details} maxLength={150} onChange={(e) => set({ details: e.target.value })} />
        )}
      </Field>

      {withLabel && (
        <Field label="Guardar como" error={error('label')}>
          {(props) => (
            <div className="space-y-2">
              <div className="flex flex-wrap gap-2">
                {LABELS.map((label) => (
                  <button key={label} type="button" onClick={() => set({ label })}
                    className={`h-8 rounded-full px-3 text-sm font-semibold ring-1 ring-inset ${values.label === label ? 'bg-ink text-white ring-ink' : 'ring-line-strong hover:bg-canvas'}`}>
                    {label}
                  </button>
                ))}
              </div>
              {!LABELS.includes(values.label) ? (
                <Input {...props} value={values.label} maxLength={30} onChange={(e) => set({ label: e.target.value })} />
              ) : (
                <button type="button" onClick={() => set({ label: '' })} className="text-sm font-semibold text-brand-700 underline underline-offset-2">
                  Otro nombre
                </button>
              )}
            </div>
          )}
        </Field>
      )}

      <Button type="submit" block size="lg" loading={saving}>{submitLabel}</Button>
    </form>
  );
}
