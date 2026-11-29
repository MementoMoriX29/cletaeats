// Recibe una sola foto en el campo "image" (multipart/form-data), en memoria y con límites estrictos.
// El contenido se valida después en imageService: aquí solo se filtra por tamaño y tipo declarado.
const multer = require('multer');
const { AppError, badRequest } = require('../utils/errors');

const MAX_BYTES = 5 * 1024 * 1024;
const DECLARED_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp']);

const parser = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: MAX_BYTES, files: 1, fields: 0, parts: 1 },
  fileFilter: (_req, file, callback) => {
    if (!DECLARED_TYPES.has(file.mimetype)) {
      return callback(badRequest('Subí una foto JPG, PNG o WebP', { code: 'INVALID_IMAGE' }));
    }
    callback(null, true);
  },
}).single('image');

const uploadImage = (req, res, next) => {
  parser(req, res, (err) => {
    if (err instanceof AppError) return next(err);
    if (err?.code === 'LIMIT_FILE_SIZE') return next(new AppError(413, 'La foto pesa más de 5 MB', 'TOO_LARGE'));
    if (err) return next(badRequest('Mandá una sola foto en el campo "image"', { code: 'INVALID_IMAGE' }));
    if (!req.file) return next(badRequest('Elegí una foto', { code: 'INVALID_IMAGE' }));
    next();
  });
};

module.exports = { uploadImage, MAX_BYTES };
