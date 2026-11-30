#!/usr/bin/env bash
# Respaldo diario de la base de datos y de las fotos. Guarda 14 días.
# Uso (desde la raíz del repo en el servidor):  bash deploy/backup.sh
# Con cron, todos los días a las 3:30 a. m.:
#   30 3 * * * cd ~/cletaeats && bash deploy/backup.sh >> ~/backups/backup.log 2>&1
set -euo pipefail

BACKUP_DIR="${BACKUP_DIR:-$HOME/backups}"
KEEP_DAYS=14
STAMP="$(date +%F)"
COMPOSE="docker compose -f docker-compose.prod.yml"

mkdir -p "$BACKUP_DIR"
cd "$(dirname "$0")/.."

# La contraseña se lee del .env y se pasa por variable de entorno, no en la línea de comandos
set -a; source .env; set +a

$COMPOSE exec -T -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" db \
  mysqldump -u root --single-transaction --routines --triggers --events cletaeats \
  | gzip > "$BACKUP_DIR/cletaeats-$STAMP.sql.gz"

$COMPOSE exec -T api tar -czf - -C /app/backend uploads > "$BACKUP_DIR/fotos-$STAMP.tar.gz"

find "$BACKUP_DIR" -name 'cletaeats-*.sql.gz' -mtime +$KEEP_DAYS -delete
find "$BACKUP_DIR" -name 'fotos-*.tar.gz' -mtime +$KEEP_DAYS -delete
echo "$(date -Is) respaldo listo: $BACKUP_DIR/cletaeats-$STAMP.sql.gz"
