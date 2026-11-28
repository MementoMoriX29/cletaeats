// Autenticación y autorización de las rutas.
const { authenticateToken } = require('../services/tokenService');
const { forbidden } = require('../utils/errors');

// Exige "Authorization: Bearer <token>" y deja la cuenta en req.user.
const authenticate = async (req, _res, next) => {
  const [scheme, token] = (req.headers.authorization ?? '').split(' ');
  req.user = await authenticateToken(scheme === 'Bearer' ? token : null);
  next();
};

const requireRole = (...roles) => (req, _res, next) => {
  if (!roles.includes(req.user?.role)) return next(forbidden());
  next();
};

// Modo repartidor: la persona pidió repartir (con cualquier estado de solicitud, para poder verlo).
const requireCourier = (req, _res, next) => {
  if (req.user?.role !== 'client' || !req.user.courier) {
    return next(forbidden('Esta cuenta no tiene perfil de repartidor'));
  }
  next();
};

// Para repartir, la solicitud tiene que estar aprobada (y no suspendida).
const requireActiveCourier = (req, _res, next) => {
  if (req.user?.courier?.status !== 'active') {
    return next(forbidden('Tu perfil de repartidor todavía no está habilitado para esta acción'));
  }
  next();
};

module.exports = { authenticate, requireRole, requireCourier, requireActiveCourier };
