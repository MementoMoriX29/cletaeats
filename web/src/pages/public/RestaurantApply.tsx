// Página para restaurantes: un negocio se registra solo, como en las apps de delivery reales.
// Se crea la cuenta del dueño (con su propia contraseña) y el restaurante queda en revisión: ya puede armar
// su menú, pero no aparece en la app ni puede abrir hasta que soporte apruebe la solicitud.
// El restaurante usa una cuenta aparte de la personal, con el correo del negocio.
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Bike, ClipboardList, UtensilsCrossed } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { errorMessage, fieldErrors } from '../../lib/api';
import { reverseGeocode } from '../../lib/geocode';
import { formatTaxId } from '../../lib/taxId';
import type { Point } from '../../lib/types';
import { KNOWN_CATEGORIES } from '../../components/brand/categoryStyle';
import { Logo } from '../../components/brand/Logo';
import { LocationPicker } from '../../components/map/LocationPicker';
import { Button } from '../../components/ui/Button';
import { Field, Input } from '../../components/ui/Field';
import { PhoneInput } from '../../components/ui/PhoneInput';
import { PasswordInput } from './PasswordInput';

const BENEFITS = [
  { Icon: ClipboardList, title: 'Pedidos en línea', text: 'Te llegan a tu panel con sonido y los aceptás con un toque.' },
  { Icon: Bike, title: 'Repartidores incluidos', text: 'Vos preparás el pedido; un repartidor lo recoge y lo entrega.' },
  { Icon: UtensilsCrossed, title: 'Tu menú, tus reglas', text: 'Precios, productos agotados y cuándo abrir los manejás vos.' },
];

const EMPTY = {
  name: '', tax_id: '', category: '', phone: '', address: '',
  owner_name: '', owner_email: '', owner_phone: '', owner_password: '',
};

export default function RestaurantApply() {
  const { user, logout, registerRestaurant } = useAuth();
  const navigate = useNavigate();
  const [values, setValues] = useState(EMPTY);
  const [point, setPoint] = useState<Point | null>(null);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  // La dirección se completa sola al marcar el local en el mapa, salvo que la persona la haya escrito
  const typedAddress = useRef(false);
  const set = (key: keyof typeof EMPTY) => (event: { target: { value: string } }) =>
    setValues((current) => ({ ...current, [key]: event.target.value }));

  useEffect(() => {
    if (!point || typedAddress.current) return;
    const controller = new AbortController();
    const timer = window.setTimeout(async () => {
      const line = await reverseGeocode(point, controller.signal);
      if (line && !controller.signal.aborted && !typedAddress.current) setValues((current) => ({ ...current, address: line }));
    }, 600);
    return () => {
      controller.abort();
      window.clearTimeout(timer);
    };
  }, [point]);

  if (user?.role === 'restaurant') return <Navigate to="/negocio" replace />;

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    setErrors({});
    setLoading(true);
    try {
      await registerRestaurant({
        name: values.name,
        tax_id: values.tax_id,
        category: values.category,
        phone: values.phone,
        address: values.address,
        lat: point?.lat,
        lng: point?.lng,
        owner: { name: values.owner_name, email: values.owner_email, phone: values.owner_phone, password: values.owner_password },
      });
      navigate('/negocio', { replace: true });
    } catch (err) {
      const fields = fieldErrors(err);
      setErrors(fields);
      if (!Object.keys(fields).length) setError(errorMessage(err, 'No pudimos enviar tu solicitud'));
      setLoading(false);
    }
  };

  return (
    <div className="min-h-dvh bg-white">
      <header className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <Link to="/" aria-label="CletaEats, inicio"><Logo suffix="Restaurantes" /></Link>
        {!user && <Link to="/ingresar" className="text-sm font-semibold hover:underline">Ya tengo cuenta</Link>}
      </header>
      <main className="mx-auto grid max-w-6xl gap-12 px-4 pb-20 pt-8 lg:grid-cols-[1fr_460px] lg:pt-16">
        <section>
          <h1 className="max-w-xl font-wide text-4xl font-extrabold leading-[1.05] tracking-tight sm:text-5xl">
            Vendé en CletaEats
          </h1>
          <p className="mt-4 max-w-lg text-lg text-ink-2">
            Recibí pedidos de clientes de Heredia y llegá a más gente sin montar tu propio servicio de entregas.
          </p>
          <ul className="mt-10 max-w-lg space-y-6">
            {BENEFITS.map(({ Icon, title, text }) => (
              <li key={title} className="flex gap-4">
                <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-brand-50 text-brand-700"><Icon className="h-5 w-5" aria-hidden="true" /></span>
                <span><span className="block font-semibold">{title}</span><span className="text-ink-2">{text}</span></span>
              </li>
            ))}
          </ul>
        </section>

        <section className="rounded-2xl p-6 ring-1 ring-line">
          <h2 className="text-xl font-bold">Registrá tu restaurante</h2>
          {user ? (
            <div className="mt-2 space-y-4">
              <p className="text-sm text-ink-2">
                Estás con la cuenta <span className="font-semibold text-ink">{user.email}</span>. El restaurante usa una cuenta aparte, con el correo del negocio.
              </p>
              <Button block size="lg" variant="outline" onClick={logout}>Cerrar sesión y continuar</Button>
            </div>
          ) : (
            <>
              <p className="mt-1 text-sm text-ink-2">Soporte revisa tus datos. Mientras tanto ya podés armar tu menú.</p>
              <form onSubmit={submit} className="mt-6 space-y-6" noValidate>
                <fieldset>
                  <legend className="mb-4 text-sm font-bold uppercase tracking-wide text-ink-3">Tu restaurante</legend>
                  <div className="space-y-4">
                    <Field label="Nombre comercial" error={errors.name}>
                      {(props) => <Input {...props} value={values.name} onChange={set('name')} maxLength={100} />}
                    </Field>
                    <div className="grid gap-4 sm:grid-cols-2">
                      <Field label="Cédula jurídica" error={errors.tax_id}>
                        {(props) => <Input {...props} inputMode="numeric" placeholder="3-101-123456" value={values.tax_id}
                          onChange={(e) => setValues((c) => ({ ...c, tax_id: formatTaxId(e.target.value) }))} />}
                      </Field>
                      <Field label="Categoría" error={errors.category}>
                        {(props) => (
                          <>
                            <Input {...props} list="apply-categories" value={values.category} onChange={set('category')} maxLength={40} />
                            <datalist id="apply-categories">
                              {KNOWN_CATEGORIES.map((category) => <option key={category} value={category} />)}
                            </datalist>
                          </>
                        )}
                      </Field>
                    </div>
                    <div>
                      <p className="mb-1.5 text-sm font-semibold">Ubicación del local</p>
                      <LocationPicker value={point} onChange={setPoint} className="h-48" emptyHint="Tocá el mapa donde está el local." />
                      {(errors.lat || errors.lng) && <p className="mt-1.5 text-sm text-danger-600">Marcá en el mapa dónde está el local</p>}
                    </div>
                    <Field label="Dirección" error={errors.address}>
                      {(props) => <Input {...props} value={values.address} maxLength={200}
                        onChange={(e) => {
                          typedAddress.current = true;
                          set('address')(e);
                        }} />}
                    </Field>
                    <Field label="Teléfono del local (opcional)" error={errors.phone}>
                      {(props) => <PhoneInput {...props} placeholder="2222-2222" value={values.phone} onChange={(phone) => setValues((c) => ({ ...c, phone }))} />}
                    </Field>
                  </div>
                </fieldset>

                <fieldset className="border-t border-line pt-6">
                  <legend className="sr-only">Tu cuenta</legend>
                  <p aria-hidden="true" className="mb-4 text-sm font-bold uppercase tracking-wide text-ink-3">Tu cuenta</p>
                  <div className="space-y-4">
                    <Field label="Nombre completo" error={errors['owner.name']}>
                      {(props) => <Input {...props} autoComplete="name" value={values.owner_name} onChange={set('owner_name')} />}
                    </Field>
                    <Field label="Correo del negocio" error={errors['owner.email']}>
                      {(props) => <Input {...props} type="email" autoComplete="email" value={values.owner_email} onChange={set('owner_email')} />}
                    </Field>
                    <Field label="Teléfono" error={errors['owner.phone']}>
                      {(props) => <PhoneInput {...props} autoComplete="tel-national" value={values.owner_phone} onChange={(owner_phone) => setValues((c) => ({ ...c, owner_phone }))} />}
                    </Field>
                    <Field label="Contraseña" hint="Al menos 8 caracteres." error={errors['owner.password']}>
                      {(props) => <PasswordInput {...props} autoComplete="new-password" value={values.owner_password} onChange={set('owner_password')} />}
                    </Field>
                  </div>
                </fieldset>

                {error && <p role="alert" className="rounded-lg bg-danger-50 px-3 py-2 text-sm text-danger-700">{error}</p>}
                <Button type="submit" block size="lg" loading={loading}>Enviar solicitud</Button>
              </form>
            </>
          )}
        </section>
      </main>
    </div>
  );
}
