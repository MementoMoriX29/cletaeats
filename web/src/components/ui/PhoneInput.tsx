// Campo de teléfono de Costa Rica: se formatea mientras se escribe y no deja escribir de más
// (sin maxLength, para que pegar "+506 8888 8888" no se corte antes de quitarle el código de país).
import type { InputHTMLAttributes } from 'react';
import { formatPhone } from '../../lib/phone';
import { Input } from './Field';

type PhoneInputProps = Omit<InputHTMLAttributes<HTMLInputElement>, 'value' | 'onChange' | 'type'> & {
  value: string;
  onChange: (value: string) => void;
};

export function PhoneInput({ value, onChange, placeholder = '8888-8888', ...rest }: PhoneInputProps) {
  return (
    <Input {...rest} type="tel" inputMode="numeric" placeholder={placeholder}
      value={value} onChange={(event) => onChange(formatPhone(event.target.value))} />
  );
}
