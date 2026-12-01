// Mediciones de rendimiento de CletaEats en producción (RQ-4 del paper).
//
// Uso (Node 18 o superior, sin dependencias):
//   node medir.js                                        → contra https://cletaeats.duckdns.org
//   node medir.js --base https://otro-dominio
//   node medir.js --base http://localhost:3000 --solo-api   → dentro del contenedor de la API (sin red)
//
// La API limita a 300 peticiones por minuto por IP: el script reparte las pruebas en fases de menos de
// 300 peticiones y espera 61 s entre fases, así ninguna respuesta es un 429 por el límite.
// Al final guarda los resultados en resultados-<fecha>.json y muestra las tablas en Markdown.

const args = process.argv.slice(2);
const opt = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};
const BASE = opt('--base', 'https://cletaeats.duckdns.org').replace(/\/$/, '');
const API = `${BASE}/api`;
const SOLO_API = args.includes('--solo-api');
const EMAIL = 'maria.garcia@example.com';
const PASSWORD = 'Password123';
const LUGAR = { lat: 10.0065, lng: -84.1232 }; // Mercedes Norte, Heredia: ~1,3 km de Soda La Casona
const VENTANA_MS = Number(process.env.MEDIR_ESPERA_MS ?? 61_000);

const esperar = (ms) => new Promise((r) => setTimeout(r, ms));
const percentil = (ordenados, p) => ordenados[Math.min(ordenados.length - 1, Math.ceil((p / 100) * ordenados.length) - 1)];
const redondear = (n) => Math.round(n * 10) / 10;

// Una petición: tiempo hasta los encabezados (TTFB) y hasta el final del cuerpo
async function medirUna(url, init = {}) {
  const t0 = performance.now();
  const res = await fetch(url, init);
  const tHeaders = performance.now();
  const cuerpo = await res.arrayBuffer();
  const tFin = performance.now();
  return { status: res.status, ttfb: tHeaders - t0, total: tFin - t0, bytes: cuerpo.byteLength };
}

function resumir(muestras) {
  const ok = muestras.filter((m) => m.status < 400);
  const t = ok.map((m) => m.total).sort((a, b) => a - b);
  if (!t.length) return { n: muestras.length, errores: muestras.length };
  return {
    n: muestras.length,
    errores: muestras.length - ok.length,
    media: redondear(t.reduce((a, b) => a + b, 0) / t.length),
    p50: redondear(percentil(t, 50)),
    p95: redondear(percentil(t, 95)),
    p99: redondear(percentil(t, 99)),
    min: redondear(t[0]),
    max: redondear(t[t.length - 1]),
    ttfb_p50: redondear(percentil(ok.map((m) => m.ttfb).sort((a, b) => a - b), 50)),
    bytes: ok[0].bytes,
  };
}

// Peticiones en serie: 3 de calentamiento (no se cuentan) y n muestras
async function enSerie(nombre, n, url, init) {
  for (let i = 0; i < 3; i++) await medirUna(url, init);
  const muestras = [];
  for (let i = 0; i < n; i++) muestras.push(await medirUna(url, init));
  const r = { prueba: nombre, ...resumir(muestras) };
  if (r.errores) console.log(`  ¡Ojo! ${nombre}: ${r.errores} respuestas con error (estado ${muestras.find((m) => m.status >= 400).status})`);
  console.log(`  ${nombre}: p50 ${r.p50} ms, p95 ${r.p95} ms (${r.n} muestras, ${r.errores} errores)`);
  return r;
}

// Carga concurrente: rondas de `concurrencia` peticiones simultáneas
async function concurrente(concurrencia, rondas, url) {
  const muestras = [];
  const t0 = performance.now();
  for (let i = 0; i < rondas; i++) {
    muestras.push(...await Promise.all(Array.from({ length: concurrencia }, () =>
      medirUna(url).catch(() => ({ status: 599, ttfb: 0, total: 0, bytes: 0 })))));
  }
  const segundos = (performance.now() - t0) / 1000;
  const r = { concurrencia, ...resumir(muestras), rps: redondear(muestras.length / segundos) };
  console.log(`  ${concurrencia} simultáneas: p50 ${r.p50} ms, p95 ${r.p95} ms, ${r.rps} pet/s, ${r.errores} errores`);
  return r;
}

async function fase(titulo, fn, esperarDespues = true) {
  console.log(`\n${titulo}`);
  const r = await fn();
  if (esperarDespues) {
    console.log(`  (esperando ${VENTANA_MS / 1000} s para no tocar el límite de 300 peticiones por minuto)`);
    await esperar(VENTANA_MS);
  }
  return r;
}

(async () => {
  const inicio = new Date();
  const q = `lat=${LUGAR.lat}&lng=${LUGAR.lng}`;
  console.log(`CletaEats, mediciones de rendimiento contra ${BASE}\n${inicio.toISOString()} · Node ${process.version}`);

  // Primera conexión: incluye DNS, TCP y TLS (las siguientes reutilizan la conexión)
  const primera = await medirUna(`${API}/health`);
  console.log(`\nPrimera petición (con DNS, TCP y TLS): ${redondear(primera.total)} ms`);

  const latencia = await fase('1. Latencia por endpoint, sin sesión', async () => {
    const r = [];
    r.push(await enSerie('GET /api/health', 50, `${API}/health`));
    r.push(await enSerie('GET /api/restaurants (con distancia)', 50, `${API}/restaurants?${q}`));
    r.push(await enSerie('GET /api/restaurants/1 (menú)', 50, `${API}/restaurants/1?${q}`));
    if (!SOLO_API) {
      const html = await (await fetch(`${BASE}/`)).text();
      const js = html.match(/src="(\/assets\/[^"]+\.js)"/)?.[1];
      r.push(await enSerie('GET / (HTML de la web)', 30, `${BASE}/`));
      if (js) r.push(await enSerie('GET bundle JS principal', 30, `${BASE}${js}`));
    }
    return r;
  });

  const conSesion = await fase('2. Endpoints con sesión', async () => {
    const r = [];
    // Login: bcrypt es lento a propósito; el límite de login es 20 por 15 min, por eso solo 5 muestras sin calentamiento
    const logins = [];
    let token;
    for (let i = 0; i < 5; i++) {
      const t0 = performance.now();
      const res = await fetch(`${API}/auth/login`, {
        method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ email: EMAIL, password: PASSWORD }),
      });
      const body = await res.json().catch(() => ({}));
      logins.push({ status: res.status, ttfb: 0, total: performance.now() - t0, bytes: 0 });
      token = body.token ?? token;
      if (res.status === 429) throw new Error('El servidor limitó los intentos de login (20 cada 15 min). Esperá 15 minutos y volvé a correrlo.');
    }
    r.push({ prueba: 'POST /api/auth/login (bcrypt)', ...resumir(logins) });
    console.log(`  POST /api/auth/login: p50 ${r[0].p50} ms (5 muestras)`);
    if (!token) throw new Error('No se pudo iniciar sesión como María');
    const auth = { authorization: `Bearer ${token}` };
    r.push(await enSerie('POST /api/orders/quote (cotización)', 40, `${API}/orders/quote`, {
      method: 'POST', headers: { ...auth, 'content-type': 'application/json' },
      body: JSON.stringify({ restaurant_id: 1, items: [{ product_id: 103, quantity: 2 }], delivery: { line: 'Mercedes Norte', ...LUGAR } }),
    }));
    r.push(await enSerie('GET /api/orders (historial)', 40, `${API}/orders`, { headers: auth }));
    return r;
  });

  const url = `${API}/restaurants?${q}`;
  const carga = [];
  carga.push(...await fase('3. Carga concurrente: GET /api/restaurants', async () => [
    await concurrente(10, 10, url),
    await concurrente(25, 4, url),
  ]));
  carga.push(await fase('4. Carga concurrente: 50 simultáneas', () => concurrente(50, 5, url)));
  carga.push(await fase('5. Carga concurrente: 100 simultáneas', () => concurrente(100, 2, url), false));

  const resultados = { base: BASE, fecha: inicio.toISOString(), node: process.version, primera_conexion_ms: redondear(primera.total), latencia, conSesion, carga };

  const fila = (r) => `| ${r.prueba} | ${r.n} | ${r.p50} | ${r.p95} | ${r.p99} | ${r.errores} |`;
  console.log(`\n### Latencia (ms)\n| Prueba | n | p50 | p95 | p99 | Errores |\n|---|---|---|---|---|---|`);
  [...latencia, ...conSesion].forEach((r) => console.log(fila(r)));
  console.log(`\n### Carga concurrente sobre GET /api/restaurants\n| Simultáneas | Peticiones | p50 (ms) | p95 (ms) | Pet/s | Errores |\n|---|---|---|---|---|---|`);
  carga.forEach((r) => console.log(`| ${r.concurrencia} | ${r.n} | ${r.p50} | ${r.p95} | ${r.rps} | ${r.errores} |`));
  // Si la carpeta no se puede escribir (por ejemplo, dentro del contenedor), se imprime el JSON
  const archivo = `resultados-${inicio.toISOString().slice(0, 16).replace(/[:T]/g, '-')}.json`;
  try {
    require('fs').writeFileSync(archivo, JSON.stringify(resultados, null, 2));
    console.log(`\nResultados guardados en ${archivo}`);
  } catch {
    console.log(`\nNo se pudo guardar ${archivo} en esta carpeta; aquí van los resultados completos:\n${JSON.stringify(resultados)}`);
  }
})().catch((e) => { console.error('\nError:', e.message); process.exit(1); });
