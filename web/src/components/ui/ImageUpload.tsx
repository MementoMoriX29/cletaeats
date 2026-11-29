// Elegir una foto: muestra la actual (o la vista previa de la elegida) con botones para cambiarla o quitarla.
// Quien lo usa decide cuándo subirla.
import { useEffect, useId, useMemo, useRef, useState, type ReactNode } from 'react';
import { ImagePlus, Trash2 } from 'lucide-react';
import { IMAGE_TYPES, imageProblem } from '../../lib/images';
import { Button } from './Button';
import { Spinner } from './Spinner';

interface ImageUploadProps {
  label: string;
  hint?: string;
  imageUrl: string | null;
  /** Foto elegida que todavía no se subió (por ejemplo, de un producto que aún no existe) */
  pendingFile?: File | null;
  onSelect: (file: File) => void;
  onRemove?: () => void;
  busy?: boolean;
  error?: string | null;
  /** Clases del recuadro, con la proporción: aspect-[16/9], aspect-[4/3]… */
  frameClass: string;
  placeholder: ReactNode;
}

export function ImageUpload({ label, hint, imageUrl, pendingFile, onSelect, onRemove, busy, error, frameClass, placeholder }: ImageUploadProps) {
  const input = useRef<HTMLInputElement>(null);
  const id = useId();
  const [problem, setProblem] = useState<string | null>(null);
  const preview = useMemo(() => (pendingFile ? URL.createObjectURL(pendingFile) : null), [pendingFile]);
  useEffect(() => () => {
    if (preview) URL.revokeObjectURL(preview);
  }, [preview]);

  const shown = preview ?? imageUrl;
  const message = problem ?? error;

  return (
    <div>
      <label htmlFor={id} className="mb-1.5 block text-sm font-semibold">{label}</label>
      <div className={`relative overflow-hidden rounded-xl bg-canvas ring-1 ring-line ${frameClass}`}>
        {shown ? <img src={shown} alt="" className="h-full w-full object-cover" /> : placeholder}
        {busy && <div className="absolute inset-0 flex items-center justify-center bg-white/60"><Spinner /></div>}
      </div>
      <input ref={input} id={id} type="file" accept={IMAGE_TYPES.join(',')} className="sr-only"
        onChange={(event) => {
          const file = event.target.files?.[0];
          event.target.value = ''; // permite volver a elegir el mismo archivo
          if (!file) return;
          const found = imageProblem(file);
          setProblem(found);
          if (!found) onSelect(file);
        }} />
      <div className="mt-2 flex flex-wrap items-center gap-2">
        <Button size="sm" variant="outline" icon={<ImagePlus className="h-4 w-4" />} disabled={busy} onClick={() => input.current?.click()}>
          {shown ? 'Cambiar foto' : 'Subir foto'}
        </Button>
        {shown && onRemove && (
          <Button size="sm" variant="ghost" icon={<Trash2 className="h-4 w-4" />} disabled={busy} onClick={onRemove}>Quitar</Button>
        )}
      </div>
      {message
        ? <p role="alert" className="mt-1.5 text-sm text-danger-600">{message}</p>
        : hint && <p className="mt-1.5 text-sm text-ink-3">{hint}</p>}
    </div>
  );
}
