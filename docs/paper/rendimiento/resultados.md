# Rendimiento en producción (RQ-4)

Mediciones del 30 de noviembre de 2026, a eso de las 21:45 hora de Costa Rica, con [`medir.js`](medir.js).

**Servidor:** Oracle Cloud Always Free, región Mexico Central (Querétaro).
- VM.Standard.A1.Flex (ARM Ampere) con 2 OCPU y 12 GB de RAM, Ubuntu 24.04.
- Docker Compose con Caddy (HTTPS), la API (Node 22 + Express 5) y MySQL 8.0.
- La base tiene los datos de demostración: 8 restaurantes y unos 300 pedidos.

| Corrida | Desde dónde | Qué mide |
|---|---|---|
| **A · cliente** | Una computadora en Atenas, Alajuela, Costa Rica, por Wi-Fi residencial, contra `https://cletaeats.duckdns.org` | Lo que vive un usuario: red, TLS, Caddy, API y MySQL |
| **B · servidor** | Dentro del contenedor de la API, contra `http://localhost:3000` | Solo el procesamiento: API y MySQL, sin red, TLS ni Caddy |

En las dos corridas:
- Cada endpoint tiene 3 peticiones de calentamiento que no se cuentan, seguidas de 40 a 50 muestras en serie que reutilizan la conexión.
- El login lleva solo 5 muestras porque la API lo limita a 20 intentos cada 15 minutos.
- Las fases se separan 61 s para no tocar el límite general de 300 peticiones por minuto por IP. Por eso ninguna respuesta fue un 429.

## Latencia por endpoint (ms, mediana p50 y percentil 95)

| Endpoint | A p50 | A p95 | B p50 | B p95 | Parte del p50 que es red |
|---|---|---|---|---|---|
| `GET /api/health` | 138,3 | 206,8 | 2,0 | 4,3 | 98,6 % |
| `GET /api/restaurants` (con distancia y envío) | 130,0 | 220,0 | 3,7 | 6,8 | 97,2 % |
| `GET /api/restaurants/1` (menú) | 169,8 | 208,6 | 3,5 | 5,8 | 97,9 % |
| `POST /api/orders/quote` (cotización) | 190,2 | 206,2 | 4,5 | 6,6 | 97,6 % |
| `GET /api/orders` (historial) | 175,1 | 206,1 | 4,6 | 9,7 | 97,4 % |
| `POST /api/auth/login` (bcrypt, 5 muestras) | 214,2 | 837,8 | 95,7 | n/d | 55,3 % |
| `GET /` (HTML de la web) | 190,6 | 224,2 | n/a | n/a | n/a |
| Bundle JS principal (68,5 KB) | 175,2 | 215,1 | n/a | n/a | n/a |

- **Primera petición** desde el cliente, con DNS, TCP y TLS: 635 ms. Las siguientes reutilizan la conexión.
- **Piso de red:** el tiempo mínimo observado desde el cliente fue de unos 110 ms. Es el viaje de ida y vuelta entre Costa Rica y Querétaro por Wi-Fi.

## Carga concurrente sobre `GET /api/restaurants`

| Simultáneas | Peticiones | A p50 | A p95 | A pet/s | B p50 | B p95 | B pet/s | Errores (A / B) |
|---|---|---|---|---|---|---|---|---|
| 10 | 100 | 172,3 | 479,8 | 47,7 | 19,3 | 31,0 | 348,0 | 0 / 0 |
| 25 | 100 | 158,9 | 397,0 | 101,3 | 43,7 | 72,9 | 358,5 | 0 / 0 |
| 50 | 250 | 202,5 | 825,3 | 135,6 | 75,7 | 123,2 | 426,6 | 0 / 0 |
| 100 | 200 | 329,5 | 1129,6 | 80,0 | 189,5 | 263,6 | 360,0 | 0 / 0 |

## Lectura

1. **La latencia percibida la domina la red, no la aplicación.**
   - En todos los endpoints de datos, el servidor responde en menos de 5 ms en la mediana, y más del 97 % del tiempo que ve el usuario es red.
   - La excepción es el login. bcrypt, con costo 12, toma unos 96 ms a propósito, para encarecer los ataques de fuerza bruta.
2. **Cero errores en las ocho pruebas de carga**, hasta 100 peticiones simultáneas.
3. **El servidor procesa del orden de 350 a 430 peticiones por segundo** sobre el endpoint más consultado. Es una estimación conservadora: en la corrida B el generador de carga compite por los mismos 2 núcleos que la API y MySQL.
4. **Desde el cliente, el rendimiento se detiene en unas 136 pet/s** y baja con 100 conexiones simultáneas, mientras el servidor, medido aparte, no se satura. El cuello de botella está en el cliente y en su red, porque cada conexión simultánea es un handshake TLS nuevo sobre Wi-Fi.
5. **El límite de 300 peticiones por minuto por IP** protege la API del abuso desde una sola dirección, pero no limita la capacidad total: los usuarios reales llegan desde IPs distintas.
