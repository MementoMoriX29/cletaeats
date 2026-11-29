// Fotos de los restaurantes: solo imágenes reales, procesadas y servidas de forma segura.
const sharp = require('sharp');
const { api, auth, login, registerClient, SEED } = require('./helpers');

const photo = (width = 1600, height = 1200, format = 'png') =>
  sharp({ create: { width, height, channels: 3, background: '#0E6B4E' } })[format]().toBuffer();

const firstProductId = async (token) => (await api().get('/api/merchant/menu').set(auth(token))).body[0].products[0].id;

let owner;
beforeAll(async () => {
  owner = await login(SEED.restaurant1Owner);
});

test('portada: se recorta a 1200×675 en WebP, se sirve con nosniff y la anterior se borra al cambiarla', async () => {
  const first = await api().put('/api/merchant/store/image').set(auth(owner.token))
    .attach('image', await photo(), { filename: 'portada.png', contentType: 'image/png' });
  expect(first.status).toBe(200);
  expect(first.body.image_url).toMatch(/^\/api\/uploads\/[0-9a-f-]{36}\.webp$/);

  const served = await api().get(first.body.image_url).buffer(true).parse((res, done) => {
    const chunks = [];
    res.on('data', (chunk) => chunks.push(chunk));
    res.on('end', () => done(null, Buffer.concat(chunks)));
  });
  expect(served.status).toBe(200);
  expect(served.headers['content-type']).toBe('image/webp');
  expect(served.headers['x-content-type-options']).toBe('nosniff');
  const meta = await sharp(served.body).metadata();
  expect(meta).toMatchObject({ format: 'webp', width: 1200, height: 675 });
  expect(meta.exif).toBeUndefined();

  // La ve el público en la ficha del restaurante
  const store = await api().get(`/api/restaurants/${first.body.id}`);
  expect(store.body.image_url).toBe(first.body.image_url);

  const second = await api().put('/api/merchant/store/image').set(auth(owner.token))
    .attach('image', await photo(800, 800, 'jpeg'), { filename: 'otra.jpg', contentType: 'image/jpeg' });
  expect(second.body.image_url).not.toBe(first.body.image_url);
  expect((await api().get(first.body.image_url)).status).toBe(404);

  const removed = await api().delete('/api/merchant/store/image').set(auth(owner.token));
  expect(removed.body.image_url).toBeNull();
  expect((await api().get(second.body.image_url)).status).toBe(404);
});

test('foto de un plato: aparece en el menú público y se puede quitar', async () => {
  const productId = await firstProductId(owner.token);
  const res = await api().put(`/api/merchant/products/${productId}/image`).set(auth(owner.token))
    .attach('image', await photo(), { filename: 'plato.png', contentType: 'image/png' });
  expect(res.status).toBe(200);
  expect(res.body).toMatchObject({ id: productId, image_url: expect.stringMatching(/^\/api\/uploads\//) });

  const menu = (await api().get('/api/restaurants/1')).body.menu.flatMap((section) => section.products);
  expect(menu.find((p) => p.id === productId).image_url).toBe(res.body.image_url);

  const cleared = await api().delete(`/api/merchant/products/${productId}/image`).set(auth(owner.token));
  expect(cleared.body.image_url).toBeNull();
});

test('rechaza archivos que no son imágenes aunque digan serlo, tipos no permitidos y fotos de más de 5 MB', async () => {
  const fake = await api().put('/api/merchant/store/image').set(auth(owner.token))
    .attach('image', Buffer.from('<script>alert(1)</script>'), { filename: 'foto.png', contentType: 'image/png' });
  expect(fake.status).toBe(400);
  expect(fake.body.code).toBe('INVALID_IMAGE');

  const svg = await api().put('/api/merchant/store/image').set(auth(owner.token))
    .attach('image', Buffer.from('<svg xmlns="http://www.w3.org/2000/svg"><script>alert(1)</script></svg>'),
      { filename: 'logo.svg', contentType: 'image/svg+xml' });
  expect(svg.status).toBe(400);

  const huge = await api().put('/api/merchant/store/image').set(auth(owner.token))
    .attach('image', Buffer.alloc(5 * 1024 * 1024 + 1, 1), { filename: 'enorme.jpg', contentType: 'image/jpeg' });
  expect(huge.status).toBe(413);

  const none = await api().put('/api/merchant/store/image').set(auth(owner.token));
  expect(none.status).toBe(400);
});

test('solo el dueño cambia las fotos de su menú; los demás no pueden subir', async () => {
  const productId = await firstProductId(owner.token);
  const other = await login(SEED.restaurant2Owner);
  const foreign = await api().put(`/api/merchant/products/${productId}/image`).set(auth(other.token))
    .attach('image', await photo(), { filename: 'plato.png', contentType: 'image/png' });
  expect(foreign.status).toBe(404);

  const client = await registerClient();
  const asClient = await api().put('/api/merchant/store/image').set(auth(client.token))
    .attach('image', await photo(), { filename: 'portada.png', contentType: 'image/png' });
  expect(asClient.status).toBe(403);
  expect((await api().put('/api/merchant/store/image')
    .attach('image', await photo(), { filename: 'portada.png', contentType: 'image/png' })).status).toBe(401);
});

test('la carpeta de fotos no expone otra cosa que las fotos', async () => {
  for (const path of ['/api/uploads/', '/api/uploads/..%2Fpackage.json', '/api/uploads/../../package.json',
    '/api/uploads/.env', '/api/uploads/00000000-0000-0000-0000-000000000000.webp']) {
    expect((await api().get(path)).status).toBe(404);
  }
});
