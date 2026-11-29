// Aplicación Express (sin levantar el servidor): la usan server.js y los tests.
const express = require('express');
const cors    = require('cors');
const helmet  = require('helmet');
const db      = require('./config/db');
const env     = require('./config/env');
const { isAllowedOrigin } = require('./config/cors');

const authRoutes       = require('./routes/authRoutes');
const meRoutes         = require('./routes/meRoutes');
const restaurantRoutes = require('./routes/restaurantRoutes');
const orderRoutes      = require('./routes/orderRoutes');
const courierRoutes    = require('./routes/courierRoutes');
const merchantRoutes   = require('./routes/merchantRoutes');
const adminRoutes      = require('./routes/adminRoutes');
const { apiLimiter }   = require('./middleware/rateLimits');
const { errorHandler } = require('./middleware/errorHandler');

const app = express();

// Detrás de un proxy inverso (Caddy): usa la IP real del cliente para el rate limiting
app.set('trust proxy', 1);
app.disable('x-powered-by');

app.use(helmet());

app.use(cors({
  origin: (origin, callback) => callback(null, isAllowedOrigin(origin)),
  methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'],
  allowedHeaders: ['Content-Type', 'Authorization'],
}));

app.use(express.json({ limit: '100kb' }));

// Health check: lo usan Docker y el monitoreo. Verifica también la conexión a la base de datos.
app.get(['/health', '/api/health'], async (_req, res) => {
  try {
    await db.ping();
    res.json({ status: 'ok', service: 'CletaEats API' });
  } catch {
    res.status(503).json({ status: 'error', service: 'CletaEats API', database: 'unreachable' });
  }
});

// Fotos subidas por los restaurantes. Solo se sirven nombres UUID .webp (los que genera la API), así que
// se pueden guardar en caché para siempre. nosniff y una CSP vacía: aunque alguien lograra colar otro
// contenido, el navegador no lo interpretaría como HTML ni ejecutaría nada.
const UPLOADED_FILE = /^\/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.webp$/;
app.use('/api/uploads', (req, res, next) => (UPLOADED_FILE.test(req.path) ? next() : res.status(404).end()));
app.use('/api/uploads', express.static(env.uploadsDir, {
  index: false,
  dotfiles: 'deny',
  redirect: false,
  immutable: true,
  maxAge: '365d',
  setHeaders: (res) => {
    res.set('X-Content-Type-Options', 'nosniff');
    res.set('Content-Security-Policy', "default-src 'none'");
  },
}));
app.use('/api/uploads', (_req, res) => res.status(404).json({ error: 'Foto no encontrada', code: 'NOT_FOUND' }));

app.use('/api', apiLimiter);
app.use('/api/auth',        authRoutes);
app.use('/api/me',          meRoutes);
app.use('/api/restaurants', restaurantRoutes);
app.use('/api/orders',      orderRoutes);
app.use('/api/courier',     courierRoutes);
app.use('/api/merchant',    merchantRoutes);
app.use('/api/admin',       adminRoutes);

app.use((_req, res) => res.status(404).json({ error: 'Ruta no encontrada', code: 'NOT_FOUND' }));
app.use(errorHandler);

module.exports = { app };
