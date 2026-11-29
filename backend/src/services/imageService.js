// Fotos que suben los restaurantes (portada y platos).
// Nunca se guarda el archivo tal como llega: se decodifica con sharp (si no es una imagen real, se rechaza),
// se recorta al tamaño que usa la app y se vuelve a codificar como WebP. Eso quita los metadatos (EXIF con
// ubicación GPS, por ejemplo) y cualquier contenido escondido en el archivo original. El nombre lo pone el
// servidor (UUID aleatorio), así nadie puede elegir rutas ni sobrescribir archivos ajenos.
const crypto = require('crypto');
const fs = require('fs/promises');
const path = require('path');
const sharp = require('sharp');
const env = require('../config/env');
const { badRequest } = require('../utils/errors');

const PUBLIC_PREFIX = '/api/uploads/';
const STORED_NAME = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.webp$/;

// Tamaños finales: portada 16:9 y platos 4:3, suficientes para pantallas de alta densidad
const SIZES = {
  cover: { width: 1200, height: 675 },
  product: { width: 800, height: 600 },
};

const ACCEPTED_FORMATS = new Set(['jpeg', 'png', 'webp']);

// Devuelve la ruta pública de la foto guardada
const save = async (buffer, kind) => {
  const size = SIZES[kind];
  let image;
  try {
    // limitInputPixels evita que una imagen gigante (o una "bomba" de descompresión) agote la memoria
    const source = sharp(buffer, { limitInputPixels: 50_000_000, failOn: 'error' });
    const { format } = await source.metadata();
    if (!ACCEPTED_FORMATS.has(format)) throw new Error('formato');
    image = await source
      .rotate() // respeta la orientación de la foto del celular antes de descartar los metadatos
      .resize(size.width, size.height, { fit: 'cover', position: 'attention', withoutEnlargement: false })
      .webp({ quality: 80 })
      .toBuffer();
  } catch {
    throw badRequest('El archivo no es una imagen JPG, PNG o WebP válida', { code: 'INVALID_IMAGE' });
  }
  await fs.mkdir(env.uploadsDir, { recursive: true });
  const name = `${crypto.randomUUID()}.webp`;
  await fs.writeFile(path.join(env.uploadsDir, name), image, { flag: 'wx' });
  return PUBLIC_PREFIX + name;
};

// Borra una foto anterior. Solo toca archivos que la API misma creó (nombre UUID dentro de la carpeta).
const remove = async (url) => {
  if (!url?.startsWith(PUBLIC_PREFIX)) return;
  const name = url.slice(PUBLIC_PREFIX.length);
  if (!STORED_NAME.test(name)) return;
  await fs.unlink(path.join(env.uploadsDir, name)).catch((err) => {
    if (err.code !== 'ENOENT') console.error(err);
  });
};

module.exports = { save, remove, SIZES };
