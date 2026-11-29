# CletaEats · Android

App nativa para pedir comida, con la misma cuenta y el mismo diseño que la [web](../web).

**Stack:** Kotlin · Jetpack Compose · Material 3 · Retrofit + OkHttp · Room · DataStore · osmdroid (OpenStreetMap) · Coil

## Qué hace

| Pantalla | Qué hace | API |
|---|---|---|
| Ingresar y registrarse | Un solo inicio de sesión para clientes y repartidores, y registro de clientes. | `POST auth/login`, `auth/register` |
| Inicio | Restaurantes con envío y tiempo estimado hasta la dirección elegida, búsqueda y categorías. | `GET restaurants?lat=&lng=`, `GET restaurants/categories` |
| Dirección de entrega | Direcciones guardadas y dirección nueva marcando el punto en el mapa (o "Mi ubicación"); la dirección se completa sola. | `GET/POST/PUT/DELETE me/addresses` |
| Menú | Productos por sección con foto, agotados y aviso si el restaurante está cerrado. | `GET restaurants/{id}` |
| Carrito y pago | Carrito de un solo restaurante (guardado en Room), propina, tarjeta, SINPE Móvil o efectivo. El total lo calcula el servidor. | `POST orders/quote`, `POST orders` |
| Seguimiento | Estado, hora estimada, mapa con el repartidor en vivo, llamada al repartidor, cancelar, calificar y reportar un problema. | `GET orders/{id}` (cada 5 s mientras está en curso), `POST orders/{id}/cancel · rating · incidents` |
| Mis pedidos y cuenta | Historial, "Pedir de nuevo", datos de la cuenta, direcciones, contraseña y cerrar sesión. | `GET orders`, `GET/PUT me`, `PUT me/password` |
| Repartí con nosotros | Solicitud para repartir con la misma cuenta: cédula y vehículo; soporte la revisa. | `POST me/courier-application` |
| Modo repartidor | Conectarse, pedidos disponibles cerca, aceptar, "Ya lo retiré", cobrar en efectivo y entregar, con "Cómo llegar" en Google Maps. La ubicación (GPS) se envía cada 4 s mientras está conectado; en la demo se puede simular el recorrido. | `GET courier/me`, `PUT courier/availability`, `GET courier/offers`, `POST courier/location`, `POST orders/{id}/claim · pickup · deliver` |
| Ganancias | Hoy, esta semana y desde que empezó, calificación e historial de entregas. | `GET courier/history` |

Una sola app con dos modos, como Uber: el cliente pasa al modo repartidor desde Cuenta y vuelve con "Pedir comida"; la app recuerda el modo al abrirse. Restaurantes y soporte trabajan solo en la web, como en las apps reales (Uber Eats Manager y el panel interno).

## Diseño

La app y la web son el mismo producto: mismos textos, colores, letra, íconos y componentes.

- **Colores:** `ui/theme/Color.kt` usa los mismos nombres que `web/tailwind.config.js` (`Brand600` es `brand-600`).
- **Letra:** Archivo, la misma de la web (`res/font/archivo.ttf`, variable en grosor y ancho, recortada al alfabeto latino). Los títulos usan la versión ancha, como `font-wide`.
- **Íconos:** los de Lucide, como la web, generados en `ui/icons/Lucide.kt` desde la misma versión (0.468.0).
- **Componentes:** `presentation/components` tiene los equivalentes de `web/src/components/ui` (botones redondos, campos con la etiqueta arriba, etiquetas de estado, ventanas que se abren desde abajo y avisos flotantes arriba).
- **Modo demo:** `BuildConfig.DEMO` (por defecto `true`, como `VITE_DEMO`) muestra la tarjeta de prueba y desactiva las llamadas. Para una instalación real: `DEMO=false` en `local.properties`.

Las licencias de la letra (SIL OFL 1.1) y de los íconos (ISC) van en `assets/licenses`.

## Decisiones

- **El dinero lo calcula el servidor.** La app manda productos, cantidades, dirección y propina; recibe la cotización y, al confirmar, manda el total que vio la persona. Si cambió (precio o envío), el servidor avisa en lugar de cobrar otro monto.
- **La tarjeta no sale del celular.** La pasarela simulada (`core/payment/CardGateway.kt`, igual a la de la web) valida el número (Luhn y largo según la marca) y lo cambia por un token; al servidor solo llegan el token, la marca y los últimos 4 dígitos. Tarjeta de prueba: `4242 4242 4242 4242`; terminada en `0002` simula un rechazo.
- **Mapa sin llave de API.** osmdroid con las teselas de OpenStreetMap, identificando la app como pide su política de uso. La dirección aproximada sale de Nominatim con un cliente HTTP aparte: el token de CletaEats nunca viaja a otros servidores.
- **El permiso de ubicación se pide recién al tocar "Mi ubicación"**, y sin permiso igual se puede marcar el punto a mano.
- **Carrito de un solo restaurante**, como en Uber Eats: si se agrega algo de otro, la app pregunta antes de empezar uno nuevo. Al cambiar de cuenta, el carrito y la dirección se borran.

## Configuración

Creá `android/local.properties` (no se sube al repo):

```properties
sdk.dir=/ruta/a/Android/Sdk
# Debug: 10.0.2.2 es el localhost de tu computadora visto desde el emulador.
# En un celular físico, usá la IP de tu computadora en la red local.
API_BASE_URL_DEBUG=http://10.0.2.2:3000/api/
# Release: el dominio desplegado (solo HTTPS)
API_BASE_URL=https://tu-dominio/api/
```

- **Debug** permite HTTP para probar contra el backend local; **release** solo acepta HTTPS (`res/xml/network_security_config.xml`).
- El token de sesión no se escribe en los logs (`redactHeader`) ni se respalda en la nube (`allowBackup=false`).
- En el emulador, la ubicación por defecto está en California: para probar "Mi ubicación", cambiala a Heredia en *Extended controls → Location*, o tocá el mapa.

## Pruebas

```bash
./gradlew testDebugUnitTest   # pasarela de pago: marcas, largo, Luhn y vencimiento
```
