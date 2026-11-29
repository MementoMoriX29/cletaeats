// Página para repartidores: qué ofrece CletaEats y la solicitud. Como en Uber, se reparte con la misma cuenta
// con la que se pide comida: primero se ingresa (o se crea la cuenta) y después solo faltan la cédula y el
// vehículo. Soporte revisa la solicitud antes de habilitarla.
import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Bike, CalendarClock, Check, HandCoins } from 'lucide-react';
import { homeFor, useAuth } from '../../context/AuthContext';
import { errorMessage, fieldErrors } from '../../lib/api';
import { saveMode } from '../../lib/mode';
import type { Vehicle } from '../../lib/types';
import { Field, Input } from '../../components/ui/Field';
import { Button, ButtonLink } from '../../components/ui/Button';
import { Segmented } from '../../components/ui/Segmented';
import { Logo } from '../../components/brand/Logo';

const BENEFITS = [
  { Icon: HandCoins, title: 'Ganás por cada entrega', text: 'La tarifa de envío completa y el 100 % de las propinas.' },
  { Icon: CalendarClock, title: 'Vos decidís cuándo', text: 'Te conectás cuando querés y tomás los pedidos que te sirven.' },
  { Icon: Bike, title: 'En bici, scooter o moto', text: 'Vos elegís qué pedidos tomar según la distancia.' },
];

// Después de ingresar o de crear la cuenta, vuelve aquí para terminar la solicitud
const RETURN_HERE = `?next=${encodeURIComponent('/repartidores')}`;

export default function CourierApply() {
  const { user, applyAsCourier } = useAuth();
  const navigate = useNavigate();
  const [nationalId, setNationalId] = useState('');
  const [vehicle, setVehicle] = useState<Vehicle>(user?.courier?.vehicle ?? 'bicicleta');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  if (user && user.role !== 'client') return <Navigate to={homeFor(user)} replace />;
  // Ya pidió repartir (y no fue rechazado): a su pantalla de repartidor
  if (user?.courier && user.courier.status !== 'rejected') return <Navigate to="/repartidor" replace />;

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    setErrors({});
    setLoading(true);
    try {
      await applyAsCourier({ national_id: nationalId, vehicle });
      saveMode('courier');
      navigate('/repartidor', { replace: true });
    } catch (err) {
      const fields = fieldErrors(err);
      setErrors(fields);
      if (!Object.keys(fields).length) setError(errorMessage(err, 'No pudimos enviar tu solicitud'));
      setLoading(false);
    }
  };

  // Paso en el que va la persona: sin sesión, la cuenta; con sesión, los datos de repartidor
  const current = user ? 1 : 0;
  const steps = [
    { label: 'Tu cuenta de CletaEats', detail: user?.email },
    { label: 'Cédula y vehículo' },
    { label: 'Soporte revisa tu solicitud' },
  ];

  return (
    <div className="min-h-dvh bg-white">
      <header className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <Link to="/" aria-label="CletaEats, inicio"><Logo suffix="Repartidores" /></Link>
        {user
          ? <Link to="/" className="text-sm font-semibold hover:underline">Volver a pedir</Link>
          : <Link to={`/ingresar${RETURN_HERE}`} className="text-sm font-semibold hover:underline">Ingresar</Link>}
      </header>
      <main className="mx-auto grid max-w-6xl gap-12 px-4 pb-20 pt-8 lg:grid-cols-[1fr_420px] lg:pt-16">
        <section>
          <h1 className="max-w-xl font-wide text-4xl font-extrabold leading-[1.05] tracking-tight sm:text-5xl">
            Repartí en Heredia cuando querás
          </h1>
          <p className="mt-4 max-w-lg text-lg text-ink-2">
            Llevá pedidos de restaurantes de tu zona y cobrá cada semana. Sin horarios fijos.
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
          <h2 className="text-xl font-bold">{user ? 'Enviá tu solicitud' : 'Cómo empezar'}</h2>
          <p className="mt-1 text-sm text-ink-2">
            {user
              ? 'Ya tenés cuenta, así que solo faltan tus datos de repartidor.'
              : 'Repartís con la misma cuenta con la que pedís comida.'}
            {user?.courier?.status === 'rejected' && ' Tu solicitud anterior no fue aprobada; podés enviarla de nuevo.'}
          </p>

          <ol className="mt-5 space-y-3" aria-label="Pasos para repartir">
            {steps.map((step, index) => {
              const done = index < current;
              return (
                <li key={step.label} className="flex items-start gap-3" aria-current={index === current ? 'step' : undefined}>
                  <span className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-xs font-bold ${
                    done ? 'bg-brand-600 text-white' : index === current ? 'bg-ink text-white' : 'bg-canvas text-ink-3'}`}>
                    {done ? <Check className="h-3.5 w-3.5" aria-hidden="true" /> : index + 1}
                  </span>
                  <span className="min-w-0 text-sm leading-6">
                    <span className={index === current ? 'font-semibold' : done ? 'text-ink-2' : 'text-ink-3'}>{step.label}</span>
                    {done && <span className="sr-only"> (listo)</span>}
                    {done && step.detail && <span className="block truncate text-ink-3">{step.detail}</span>}
                  </span>
                </li>
              );
            })}
          </ol>

          {user ? (
            <form onSubmit={submit} className="mt-6 space-y-4 border-t border-line pt-6" noValidate>
              <Field label="Cédula" hint="9 dígitos, o 11–12 si es DIMEX." error={errors.national_id}>
                {(props) => <Input {...props} inputMode="numeric" placeholder="1-2345-0678" value={nationalId} onChange={(e) => setNationalId(e.target.value)} />}
              </Field>
              <div>
                <p className="mb-1.5 text-sm font-semibold">Vehículo</p>
                <Segmented label="Vehículo" value={vehicle} onChange={setVehicle}
                  options={[{ value: 'bicicleta', label: 'Bicicleta' }, { value: 'scooter', label: 'Scooter' }, { value: 'moto', label: 'Moto' }]} />
              </div>
              {error && <p role="alert" className="rounded-lg bg-danger-50 px-3 py-2 text-sm text-danger-700">{error}</p>}
              <Button type="submit" block size="lg" loading={loading}>Enviar solicitud</Button>
            </form>
          ) : (
            <div className="mt-6 space-y-3 border-t border-line pt-6">
              <ButtonLink to={`/ingresar${RETURN_HERE}`} block size="lg">Ingresar con mi cuenta</ButtonLink>
              <ButtonLink to={`/registro${RETURN_HERE}`} variant="outline" block size="lg">Crear una cuenta</ButtonLink>
            </div>
          )}
        </section>
      </main>
    </div>
  );
}
