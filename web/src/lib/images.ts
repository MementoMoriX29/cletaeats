// Fotos que suben los restaurantes: se revisan en el navegador para avisar rápido, pero el servidor
// igual las vuelve a validar y las procesa (no confía en lo que diga el navegador).
export const IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp'];
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

export const imageProblem = (file: File) => {
  if (!IMAGE_TYPES.includes(file.type)) return 'Subí una foto JPG, PNG o WebP';
  if (file.size > MAX_IMAGE_BYTES) return 'La foto pesa más de 5 MB';
  return null;
};
