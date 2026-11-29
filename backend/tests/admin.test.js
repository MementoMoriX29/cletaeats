// Panel de soporte: indicadores, repartidores, restaurantes, clientes y pedidos.
const {
  api, auth, unique, uniquePhone, uniqueNationalId, login, registerClient, createAdmin, createCourier, addAddress,
  placeOrder, DEMO_PASSWORD,
} = require('./helpers');

let admin;
const adminApi = (method, path) => api()[method](`/api/admin${path}`).set(auth(admin.token));

const applyAsCourier = async () => {
  const res = await api().post('/api/auth/register-courier').send({
    name: 'Solicitante Prueba', email: unique('solicitud'), phone: uniquePhone(), password: DEMO_PASSWORD,
    national_id: uniqueNationalId(),
  });
  return res.body;
};

beforeAll(async () => {
  admin = await createAdmin();
});

test('solo administradores', async () => {
  const client = await registerClient();
  expect((await api().get('/api/admin/overview').set(auth(client.token))).status).toBe(403);
  expect((await api().get('/api/admin/overview')).status).toBe(401);
});

test('indicadores con series completas para los gráficos', async () => {
  const res = await adminApi('get', '/overview?days=7');
  expect(res.status).toBe(200);
  expect(res.body.daily).toHaveLength(7);
  expect(res.body.daily[6].date).toMatch(/^\d{4}-\d{2}-\d{2}$/);
  expect(res.body.hourly).toHaveLength(24);
  expect(res.body.kpis).toEqual(expect.objectContaining({
    orders_today: expect.any(Number), sales_period: expect.any(Number), courier_applications: expect.any(Number),
  }));
  const { revenue_split: split } = res.body;
  expect(split.restaurants + split.couriers + split.platform).toBe(split.total);
  expect((await adminApi('get', '/overview?days=5')).status).toBe(400);
});

describe('repartidores', () => {
  test('aprueba y rechaza solicitudes', async () => {
    const [first, second] = [await applyAsCourier(), await applyAsCourier()];
    const pending = await adminApi('get', '/couriers?status=pending');
    expect(pending.body.map((c) => c.id)).toEqual(expect.arrayContaining([first.user.id, second.user.id]));

    const approved = await adminApi('post', `/couriers/${first.user.id}/approve`);
    expect(approved.body).toMatchObject({ status: 'active', approved_at: expect.any(String) });
    const session = await login(first.user.email);
    await api().put('/api/courier/availability').set(auth(session.token)).send({ online: true }).expect(200);

    expect((await adminApi('post', `/couriers/${second.user.id}/reject`)).body.status).toBe('rejected');
    const again = await adminApi('post', `/couriers/${second.user.id}/reject`);
    expect(again.status).toBe(409);
    expect((await adminApi('post', `/couriers/${second.user.id}/fire`)).status).toBe(404);
  });

  test('con 4 amonestaciones queda suspendido; al reactivarlo se reinician', async () => {
    const courier = await createCourier(admin.token);
    const { id } = courier.user;
    for (let i = 1; i <= 3; i++) {
      const res = await adminApi('post', `/couriers/${id}/warnings`).send({ reason: `Amonestación número ${i}` });
      expect(res.body).toMatchObject({ status: 'active', warnings_count: i });
    }
    const fourth = await adminApi('post', `/couriers/${id}/warnings`).send({ reason: 'Amonestación número 4' });
    expect(fourth.body).toMatchObject({ status: 'suspended', warnings_count: 4, availability: 'offline' });
    // Suspendido como repartidor: ve su estado y no puede repartir, pero sigue pudiendo pedir comida
    const me = await api().get('/api/courier/me').set(auth(courier.token));
    expect(me.body.profile.status).toBe('suspended');
    expect((await api().get('/api/courier/offers').set(auth(courier.token))).status).toBe(403);
    expect((await api().get('/api/orders').set(auth(courier.token))).status).toBe(200);

    const reactivated = await adminApi('post', `/couriers/${id}/reactivate`);
    expect(reactivated.body).toMatchObject({ status: 'active', warnings_count: 0 });
    expect((await adminApi('get', `/couriers/${id}/warnings`)).body).toHaveLength(4);
    await login(courier.user.email);
  });

  test('no suspende a un repartidor que está entregando', async () => {
    const courier = await createCourier(admin.token);
    const client = await registerClient();
    const { id: addressId } = await addAddress(client.token);
    const order = await placeOrder(client.token, { addressId });
    const owner = await login('lacasona@example.com');
    await api().post(`/api/orders/${order.id}/accept`).set(auth(owner.token)).send({}).expect(200);
    await api().post(`/api/orders/${order.id}/claim`).set(auth(courier.token)).expect(200);

    const res = await adminApi('post', `/couriers/${courier.user.id}/suspend`);
    expect(res.status).toBe(409);
    expect(res.body.code).toBe('COURIER_HAS_ACTIVE_ORDER');

    const active = await adminApi('get', '/orders?filter=active');
    expect(active.body.find((o) => o.id === order.id)).toMatchObject({ status: 'accepted', courier_name: 'Repartidor de Prueba' });
    await adminApi('post', `/orders/${order.id}/cancel`).send({ reason: 'Prueba' }).expect(200);
    expect((await adminApi('post', `/couriers/${courier.user.id}/suspend`)).body.status).toBe('suspended');
  });
});

test('un cliente con pedidos se vuelve repartidor con la misma cuenta y no puede repartir su propio pedido', async () => {
  const person = await registerClient();
  const { id: addressId } = await addAddress(person.token);
  const own = await placeOrder(person.token, { addressId });

  await api().post('/api/me/courier-application').set(auth(person.token))
    .send({ national_id: uniqueNationalId(), vehicle: 'moto' }).expect(201);
  const pending = await adminApi('get', '/couriers?status=pending');
  expect(pending.body.find((c) => c.id === person.user.id)).toMatchObject({ status: 'pending', vehicle: 'moto' });
  expect((await adminApi('post', `/couriers/${person.user.id}/approve`)).body.status).toBe('active');

  const clients = await adminApi('get', `/clients?search=${encodeURIComponent(person.user.email)}`);
  expect(clients.body[0]).toMatchObject({ id: person.user.id, courier_status: 'active' });

  await api().post('/api/courier/location').set(auth(person.token)).send({ lat: 9.9985, lng: -84.1172 }).expect(204);
  await api().put('/api/courier/availability').set(auth(person.token)).send({ online: true }).expect(200);
  const owner = await login('lacasona@example.com');
  await api().post(`/api/orders/${own.id}/accept`).set(auth(owner.token)).send({}).expect(200);

  const offers = await api().get('/api/courier/offers').set(auth(person.token));
  expect(offers.body.offers.map((o) => o.id)).not.toContain(own.id);
  const claim = await api().post(`/api/orders/${own.id}/claim`).set(auth(person.token));
  expect(claim.status).toBe(409);
  expect(claim.body.code).toBe('OWN_ORDER');

  // Sigue viendo su pedido como cliente
  const asClient = await api().get(`/api/orders/${own.id}`).set(auth(person.token));
  expect(asClient.status).toBe(200);
  expect(asClient.body.delivery).toBeDefined();
  await adminApi('post', `/orders/${own.id}/cancel`).send({ reason: 'Prueba' }).expect(200);
  await api().put('/api/courier/availability').set(auth(person.token)).send({ online: false }).expect(200);
});

describe('restaurantes', () => {
  const newRestaurant = () => ({
    name: 'Panadería La Espiga', tax_id: `3-101-${String(Math.floor(Math.random() * 1e6)).padStart(6, '0')}`,
    category: 'Panadería', description: 'Pan recién horneado todos los días.',
    address: 'Heredia, 100 m sur de la iglesia de San Francisco', lat: 9.9917, lng: -84.1295, phone: '2260-9090',
    prep_minutes: 10, owner: { name: 'Rosa Jiménez Mora', email: unique('panaderia'), phone: uniquePhone() },
  });

  test('alta de un restaurante con la cuenta de su dueño', async () => {
    const data = newRestaurant();
    const res = await adminApi('post', '/restaurants').send(data);
    expect(res.status).toBe(201);
    expect(res.body.temporary_password).toMatch(/^[A-Za-z0-9_-]{12}$/);
    expect(res.body.restaurant).toMatchObject({ name: 'Panadería La Espiga', is_open: false, active: true, owner: { email: data.owner.email } });

    const owner = await login(data.owner.email, res.body.temporary_password);
    expect(owner.user.role).toBe('restaurant');
    const own = await api().get('/api/merchant/store').set(auth(owner.token));
    expect(own.body).toMatchObject({ id: res.body.restaurant.id, is_open: false });

    // Sin menú no puede abrir; con un producto disponible, sí
    const empty = await api().put('/api/merchant/store/open').set(auth(owner.token)).send({ is_open: true });
    expect(empty.status).toBe(409);
    expect(empty.body.code).toBe('MENU_EMPTY');
    await api().post('/api/merchant/products').set(auth(owner.token))
      .send({ section: 'Panes', name: 'Pan casero', price: 1500 }).expect(201);
    await api().put('/api/merchant/store/open').set(auth(owner.token)).send({ is_open: true }).expect(200);

    expect((await adminApi('post', '/restaurants').send({ ...data, owner: { ...data.owner, email: unique('otro') } })).status).toBe(409);
    expect((await adminApi('post', '/restaurants').send({ ...newRestaurant(), owner: data.owner })).status).toBe(409);
  });

  test('deshabilitar un restaurante lo saca del catálogo y no lo deja abrir', async () => {
    const data = newRestaurant();
    const { body } = await adminApi('post', '/restaurants').send(data);
    const { id } = body.restaurant;
    const owner = await login(data.owner.email, body.temporary_password);

    await api().post('/api/merchant/products').set(auth(owner.token))
      .send({ section: 'Panes', name: 'Pan casero', price: 1500 }).expect(201);
    await api().put('/api/merchant/store/open').set(auth(owner.token)).send({ is_open: true }).expect(200);
    expect((await api().get(`/api/restaurants/${id}`)).status).toBe(200);

    const disabled = await adminApi('post', `/restaurants/${id}/deactivate`);
    expect(disabled.body).toMatchObject({ active: false, is_open: false });
    expect((await api().get(`/api/restaurants/${id}`)).status).toBe(404);
    const reopen = await api().put('/api/merchant/store/open').set(auth(owner.token)).send({ is_open: true });
    expect(reopen.status).toBe(409);
    expect(reopen.body.code).toBe('RESTAURANT_DISABLED');

    await adminApi('post', `/restaurants/${id}/activate`).expect(200);
    const edited = await adminApi('put', `/restaurants/${id}`).send({ ...data, name: 'Panadería La Espiga Heredia' });
    expect(edited.body.name).toBe('Panadería La Espiga Heredia');
    expect((await adminApi('put', '/restaurants/999999').send(data)).status).toBe(404);
  });

  test('un restaurante se registra solo: en revisión arma su menú, pero no sale en el catálogo ni puede abrir', async () => {
    const data = newRestaurant();
    const reg = await api().post('/api/auth/register-restaurant')
      .send({ ...data, owner: { ...data.owner, password: 'ClaveSegura2026' } });
    expect(reg.status).toBe(201);
    expect(reg.body.user).toMatchObject({ role: 'restaurant', email: data.owner.email });
    const token = reg.body.token;

    const store = await api().get('/api/merchant/store').set(auth(token));
    expect(store.body).toMatchObject({ status: 'pending', is_open: false });
    const { id } = store.body;
    expect((await api().get(`/api/restaurants/${id}`)).status).toBe(404);
    expect((await api().get('/api/restaurants')).body.map((r) => r.id)).not.toContain(id);

    await api().post('/api/merchant/products').set(auth(token))
      .send({ section: 'Panes', name: 'Pan casero', price: 1500 }).expect(201);
    const open = await api().put('/api/merchant/store/open').set(auth(token)).send({ is_open: true });
    expect(open.status).toBe(409);
    expect(open.body.code).toBe('RESTAURANT_PENDING');

    // Soporte la ve primero en la lista y la aprueba
    const list = await adminApi('get', '/restaurants');
    expect(list.body[0]).toMatchObject({ id, status: 'pending' });
    expect((await adminApi('get', '/overview')).body.kpis.restaurant_applications).toBeGreaterThanOrEqual(1);
    expect((await adminApi('post', `/restaurants/${id}/approve`)).body.status).toBe('approved');
    expect((await adminApi('post', `/restaurants/${id}/approve`)).body.code).toBe('RESTAURANT_ALREADY_REVIEWED');

    await api().put('/api/merchant/store/open').set(auth(token)).send({ is_open: true }).expect(200);
    expect((await api().get(`/api/restaurants/${id}`)).status).toBe(200);
  });

  test('una solicitud rechazada no aparece ni abre; la cédula jurídica y el correo no se repiten', async () => {
    const data = newRestaurant();
    const owner = { ...data.owner, password: 'ClaveSegura2026' };
    const reg = await api().post('/api/auth/register-restaurant').send({ ...data, owner });
    const { id } = (await api().get('/api/merchant/store').set(auth(reg.body.token))).body;

    expect((await adminApi('post', `/restaurants/${id}/reject`)).body.status).toBe('rejected');
    const open = await api().put('/api/merchant/store/open').set(auth(reg.body.token)).send({ is_open: true });
    expect(open.body.code).toBe('RESTAURANT_PENDING');
    expect((await adminApi('post', '/restaurants/999999/approve')).status).toBe(404);

    const again = await api().post('/api/auth/register-restaurant').send({ ...data, owner: { ...owner, email: unique('otra') } });
    expect(again.status).toBe(409);
    const sameEmail = await api().post('/api/auth/register-restaurant').send({ ...newRestaurant(), owner });
    expect(sameEmail.status).toBe(409);
    // Sin contraseña no se registra
    const noPassword = await api().post('/api/auth/register-restaurant').send(newRestaurant());
    expect(noPassword.status).toBe(400);
  });
});

test('clientes: busca y suspende', async () => {
  const client = await registerClient();
  const found = await adminApi('get', '/clients').query({ search: client.user.email });
  expect(found.body).toEqual([expect.objectContaining({ id: client.user.id, orders: 0, status: 'active' })]);
  expect((await adminApi('post', `/clients/${client.user.id}/suspend`)).body.status).toBe('suspended');
  expect((await adminApi('post', '/clients/999999/suspend')).status).toBe(404);
  await adminApi('post', `/clients/${client.user.id}/reactivate`).expect(200);
});
