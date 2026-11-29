// Teléfono de Costa Rica: 8 dígitos, como 8888-8888. Si se pega con el código de país (+506 8888 8888), se lo quita.
export const formatPhone = (value: string) => {
  let digits = value.replace(/\D/g, '');
  if (digits.length > 8 && digits.startsWith('506')) digits = digits.slice(3);
  digits = digits.slice(0, 8);
  return digits.length > 4 ? `${digits.slice(0, 4)}-${digits.slice(4)}` : digits;
};
