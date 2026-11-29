// Cédula jurídica: 3101123456 → 3-101-123456 mientras se escribe
export const formatTaxId = (value: string) => {
  const digits = value.replace(/\D/g, '').slice(0, 10);
  return [digits.slice(0, 1), digits.slice(1, 4), digits.slice(4)].filter(Boolean).join('-');
};
