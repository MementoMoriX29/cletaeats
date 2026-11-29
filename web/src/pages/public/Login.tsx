// Un solo login para clientes, restaurantes, repartidores y soporte: el rol sale de la cuenta.
import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { allowedNext, fromCourierApply, homeFor, useAuth } from '../../context/AuthContext';
import { errorMessage, fieldErrors } from '../../lib/api';
import { DEMO } from '../../lib/demo';
import { Field, Input } from '../../components/ui/Field';
import { Button } from '../../components/ui/Button';
import { AuthShell } from './AuthShell';
import { PasswordInput } from './PasswordInput';

// Lo básico de un correo (algo@algo.algo, sin espacios); el servidor revisa el resto
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const DEMO_ACCOUNTS = [
  { label: 'Cliente', email: 'maria.garcia@example.com' },
  { label: 'Restaurante', email: 'lacasona@example.com' },
  { label: 'Repartidor', email: 'andres.jimenez@example.com' },
];

export default function Login() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const next = params.get('next');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [fields, setFields] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(false);

  const clearField = (name: string) => setFields((current) => {
    const rest = { ...current };
    delete rest[name];
    return rest;
  });

  if (user) return <Navigate to={allowedNext(user, next) ?? homeFor(user)} replace />;

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setError('');
    // Lo obvio se revisa antes de ir al servidor, y el aviso queda debajo del campo que hay que corregir
    const local: Record<string, string> = {};
    if (!EMAIL.test(email.trim())) local.email = 'Ingresá un correo válido';
    if (!password) local.password = 'Escribí tu contraseña';
    setFields(local);
    if (Object.keys(local).length) return;
    setLoading(true);
    try {
      const account = await login(email.trim(), password);
      navigate(allowedNext(account, next) ?? homeFor(account), { replace: true });
    } catch (err) {
      const server = fieldErrors(err);
      setFields(server);
      if (!Object.keys(server).length) setError(errorMessage(err, 'No pudimos iniciar tu sesión'));
      setLoading(false);
    }
  };

  return (
    <AuthShell
      title="Ingresá a tu cuenta"
      subtitle={fromCourierApply(next) ? 'Usá la misma cuenta con la que pedís comida. Después completás tu solicitud para repartir.' : undefined}
      footer={(
        <>
          <p>¿No tenés cuenta? <Link to={`/registro${next ? `?next=${encodeURIComponent(next)}` : ''}`} className="font-semibold text-brand-700 underline underline-offset-2">Creá una</Link></p>
        </>
      )}
    >
      <form onSubmit={submit} className="space-y-4" noValidate>
        <Field label="Correo" error={fields.email}>
          {(props) => <Input {...props} type="email" autoComplete="email" required value={email} onChange={(e) => { setEmail(e.target.value); clearField('email'); }} />}
        </Field>
        <Field label="Contraseña" error={fields.password}>
          {(props) => <PasswordInput {...props} autoComplete="current-password" required value={password} onChange={(e) => { setPassword(e.target.value); clearField('password'); }} />}
        </Field>
        {error && <p role="alert" className="rounded-lg bg-danger-50 px-3 py-2 text-sm text-danger-700">{error}</p>}
        <Button type="submit" block size="lg" loading={loading}>Ingresar</Button>
      </form>

      {DEMO && (
        <details className="mt-6 rounded-xl bg-canvas px-4 py-3 text-sm">
          <summary className="cursor-pointer font-semibold text-ink-2">Cuentas de prueba de la demo</summary>
          <p className="mt-2 text-ink-2">Contraseña de todas: <span className="font-semibold text-ink">Password123</span></p>
          <ul className="mt-2 space-y-1">
            {DEMO_ACCOUNTS.map((account) => (
              <li key={account.email}>
                <button type="button" className="text-left hover:underline" onClick={() => { setEmail(account.email); setPassword('Password123'); }}>
                  <span className="font-semibold">{account.label}:</span> {account.email}
                </button>
              </li>
            ))}
          </ul>
        </details>
      )}
    </AuthShell>
  );
}
