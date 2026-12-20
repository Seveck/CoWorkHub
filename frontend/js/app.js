import { api, session } from './api.js';
import { h, showError, toast } from './ui.js';
import { renderAvailability } from './views/availability.js';
import { renderBookings } from './views/bookings.js';
import { CATALOG_KEYS, catalogTitle, renderCatalog } from './views/catalogs.js';
import { renderMembers, renderMyConsumption } from './views/members.js';

const ROLE_LABELS = { ADMIN: 'Administrador', RECEPTIONIST: 'Recepción', MEMBER: 'Miembro' };

let user = null;

/** Secciones del menú según el rol. */
function sections() {
  const staff = user.rol === 'ADMIN' || user.rol === 'RECEPTIONIST';
  return [
    { id: 'reservas', label: staff ? 'Reservas' : 'Mis reservas', render: (c) => renderBookings(c, user) },
    { id: 'disponibilidad', label: 'Disponibilidad', render: (c) => renderAvailability(c, user) },
    staff ? { id: 'miembros', label: 'Miembros', render: (c) => renderMembers(c) } : null,
    staff ? null : { id: 'consumo', label: 'Mi consumo', render: (c) => renderMyConsumption(c, user) },
    ...CATALOG_KEYS.map((key) => ({ id: key, label: catalogTitle(key), render: (c) => renderCatalog(c, key, user) })),
  ].filter(Boolean);
}

async function route() {
  if (!user) return;
  const available = sections();
  const current = available.find((s) => `#${s.id}` === location.hash) || available[0];
  document.querySelectorAll('#menu a').forEach((a) => a.classList.toggle('active', a.dataset.id === current.id));
  const container = document.getElementById('content');
  container.replaceChildren(h('p', { class: 'hint' }, 'Cargando…'));
  await current.render(container);
}

function showApp() {
  document.getElementById('login-view').hidden = true;
  document.getElementById('app-view').hidden = false;
  document.getElementById('user-info').replaceChildren(
    h('strong', {}, user.usuario), h('span', { class: 'role' }, ROLE_LABELS[user.rol] || user.rol));
  document.getElementById('menu').replaceChildren(...sections().map((s) =>
    h('a', { href: `#${s.id}`, 'data-id': s.id }, s.label)));
  route();
}

function showLogin(message) {
  user = null;
  session.token = null;
  document.getElementById('app-view').hidden = true;
  document.getElementById('login-view').hidden = false;
  if (message) toast(message, 'error');
}

async function login(event) {
  event.preventDefault();
  const form = event.target;
  const button = form.querySelector('button');
  button.disabled = true;
  try {
    const { token } = await api.login(form.elements.usuario.value.trim(), form.elements.contrasena.value);
    session.token = token;
    user = await api.profile();
    form.reset();
    showApp();
  } catch (error) {
    showError(error);
  } finally {
    button.disabled = false;
  }
}

async function start() {
  document.getElementById('login-form').addEventListener('submit', login);
  document.getElementById('logout').addEventListener('click', () => showLogin());
  window.addEventListener('hashchange', route);
  session.onUnauthorized(() => showLogin('La sesión venció. Inicie sesión de nuevo.'));

  if (session.token) {
    try {
      user = await api.profile();
      return showApp();
    } catch {
      session.token = null;
    }
  }
  showLogin();
}

start();
