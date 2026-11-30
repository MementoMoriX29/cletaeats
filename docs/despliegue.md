# Despliegue en Oracle Cloud (Always Free)

CletaEats corre en una sola máquina virtual con Docker Compose:

```
Internet ──HTTPS──► Caddy ──┬─► web (archivos compilados)
                            ├─► /api        ──► API (Node, producción) ──► MySQL
                            └─► /socket.io  ──► API
```

- **Caddy** es la única entrada (puertos 80 y 443). Saca y renueva solo el certificado HTTPS de Let's Encrypt, sirve la web y reenvía `/api` y `/socket.io` a la API.
- **La API y MySQL** no publican puertos: solo se alcanzan desde la red interna de Docker.
- **HTTPS es obligatorio.** Android bloquea el tráfico sin cifrar y los navegadores solo dan la ubicación en páginas seguras.

Archivos: [`docker-compose.prod.yml`](../docker-compose.prod.yml), [`deploy/Caddyfile`](../deploy/Caddyfile), [`deploy/env.example`](../deploy/env.example), [`deploy/backup.sh`](../deploy/backup.sh), [`web/Dockerfile`](../web/Dockerfile).

## 1. Cuenta de Oracle Cloud

1. Crear la cuenta en <https://www.oracle.com/cloud/free/>.
2. La **región principal** (*home region*) no se puede cambiar, y las máquinas Always Free solo se crean ahí. Desde Costa Rica: **Mexico Central (Querétaro)** o, si no está, **US East (Ashburn)**.

## 2. Máquina virtual

En la consola: **Compute → Instances → Create instance**.

| Campo | Valor |
|---|---|
| Name | `cletaeats` |
| Image | **Canonical Ubuntu 24.04** |
| Shape | **Ampere → VM.Standard.A1.Flex**, 2 OCPU y 12 GB (Always Free permite hasta 4 OCPU y 24 GB en total) |
| Networking | Crear una VCN nueva con subred pública y **Assign a public IPv4 address** |
| SSH keys | **Generate a key pair for me** y descargar la llave privada (o subir la pública propia) |
| Boot volume | 50 GB (por defecto) |

Si aparece *Out of host capacity*, probar otro *availability domain* o reintentar más tarde.

Anotar la **IP pública** de la instancia.

## 3. Puertos 80 y 443

Hay que abrirlos en **dos** lugares.

**a) Security List de Oracle:** Instance → subred → *Security List* → **Add Ingress Rules**:

| Source CIDR | Protocolo | Puerto destino |
|---|---|---|
| `0.0.0.0/0` | TCP | `80` |
| `0.0.0.0/0` | TCP | `443` |
| `0.0.0.0/0` | UDP | `443` (HTTP/3, opcional) |

**b) Firewall de Ubuntu.** Las imágenes de Oracle traen `iptables` con todo cerrado excepto SSH. Este paso es el error más común:

```bash
ssh -i ~/.ssh/cletaeats.key ubuntu@IP_PUBLICA

# Las reglas nuevas van justo antes del REJECT (su posición cambia según la versión de la imagen)
R=$(sudo iptables -L INPUT --line-numbers | awk '/REJECT/ {print $1; exit}')
sudo iptables -I INPUT $R -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT $R -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo iptables -I INPUT $R -m state --state NEW -p udp --dport 443 -j ACCEPT
sudo netfilter-persistent save
sudo iptables -L INPUT -n --line-numbers     # 80 y 443 tienen que quedar antes del REJECT
```

## 4. Dominio

Con [DuckDNS](https://www.duckdns.org) (gratis): iniciar sesión, crear el subdominio (por ejemplo `cletaeats`) y poner la IP pública de la instancia. Queda `cletaeats.duckdns.org`.

Comprobar desde la computadora: `nslookup cletaeats.duckdns.org` tiene que devolver la IP de la instancia.

## 5. Docker y el proyecto

En la instancia:

```bash
sudo apt update && sudo apt upgrade -y
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit                       # volver a entrar para que tome el grupo docker
```

```bash
ssh -i ~/.ssh/cletaeats.key ubuntu@IP_PUBLICA
git clone -b feature/v2-realista https://github.com/MementoMoriX29/cletaeats.git
cd cletaeats
cp deploy/env.example .env
nano .env
```

En `.env`:
- `DOMAIN`: `cletaeats.duckdns.org`.
- `ACME_EMAIL`: tu correo.
- `MYSQL_ROOT_PASSWORD`, `DB_PASSWORD` y `JWT_SECRET`: uno distinto para cada uno, generado con `openssl rand -base64 36`.

```bash
chmod 600 .env
docker compose -f docker-compose.prod.yml up -d --build      # la primera vez tarda unos minutos
docker compose -f docker-compose.prod.yml exec api npm run db:setup
docker compose -f docker-compose.prod.yml exec api npm run create-admin -- soporte@cletaeats.local "Soporte"
```

Abrir `https://cletaeats.duckdns.org`: la web carga con candado y `https://cletaeats.duckdns.org/api/health` responde `{"status":"ok",…}`.

Si no carga, ver los registros:

```bash
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs web --tail 50    # Caddy: certificado y peticiones
docker compose -f docker-compose.prod.yml logs api --tail 50
```

## 6. Respaldos

```bash
mkdir -p ~/backups
bash deploy/backup.sh                     # probarlo una vez
crontab -e
# agregar:
30 3 * * * cd ~/cletaeats && bash deploy/backup.sh >> ~/backups/backup.log 2>&1
```

Guarda la base (`cletaeats-AAAA-MM-DD.sql.gz`) y las fotos (`fotos-AAAA-MM-DD.tar.gz`) de los últimos 14 días.

Restaurar la base:

```bash
gunzip -c ~/backups/cletaeats-AAAA-MM-DD.sql.gz | \
  docker compose -f docker-compose.prod.yml exec -T -e MYSQL_PWD="$(grep ^MYSQL_ROOT_PASSWORD .env | cut -d= -f2-)" db mysql -u root cletaeats
```

## 7. Actualizar a una versión nueva

```bash
cd ~/cletaeats
git pull
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml exec api npm run db:setup     # recarga procedimientos; no borra datos
```

## 8. App Android

1. En `android/local.properties`:
   ```properties
   API_BASE_URL=https://cletaeats.duckdns.org/api/
   ```
2. En Android Studio: **Build → Generate Signed App Bundle or APK → APK**. Crear la llave (*Create new…*) y guardarla junto con sus contraseñas fuera del repo: sin ella no se pueden publicar actualizaciones.
3. Variante **release**. El APK queda en `android/app/release/app-release.apk`.
4. Publicarlo como un *Release* de GitHub para que se pueda descargar e instalar.

## Notas

- **Inactividad:** Oracle puede reclamar instancias Always Free que pasan 7 días casi sin uso (CPU, red y memoria por debajo del 20 %). Pasar la cuenta a *Pay As You Go* lo evita, y no cobra mientras se use solo lo Always Free.
- **Modo demostración:** con `DEMO=true` los pagos son simulados y la web muestra las tarjetas de prueba. Para una instalación real: `DEMO=false` en `.env`, y en la app `DEMO=false` en `local.properties`.
- **Seguridad:** el `.env` nunca se sube al repo. SSH entra solo con llave. MySQL y la API no están expuestas a internet.
