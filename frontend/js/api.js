import { API_URL } from './config.js';

const TOKEN_KEY = 'coworkhub.token';

/** Error de la API con el cuerpo único {error, codigo, timestamp}. */
export class ApiError extends Error {
  constructor(status, body) {
    super(body?.error || `Error ${status}`);
    this.status = status;
    this.codigo = body?.codigo || String(status);
  }
}

let onUnauthorized = () => {};

export const session = {
  get token() { return sessionStorage.getItem(TOKEN_KEY); },
  set token(value) {
    if (value) sessionStorage.setItem(TOKEN_KEY, value);
    else sessionStorage.removeItem(TOKEN_KEY);
  },
  /** Se llama cuando el backend responde 401 con un token guardado (vencido o inválido). */
  onUnauthorized(handler) { onUnauthorized = handler; },
};

/** Llama a la API con el token y devuelve el JSON (o null si no hay cuerpo). */
export async function request(method, path, body) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (session.token) headers.Authorization = `Bearer ${session.token}`;

  let response;
  try {
    response = await fetch(API_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, { error: `No se pudo conectar con el backend en ${API_URL}`, codigo: 'SIN_CONEXION' });
  }

  const text = await response.text();
  const data = text ? JSON.parse(text) : null;
  if (!response.ok) {
    if (response.status === 401 && session.token && path !== '/auth/login') onUnauthorized();
    throw new ApiError(response.status, data);
  }
  return data;
}

/** Arma ?a=1&b=2 omitiendo los valores vacíos. */
export function query(params) {
  const entries = Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== '');
  return entries.length ? '?' + new URLSearchParams(entries).toString() : '';
}

export const api = {
  login: (usuario, contrasena) => request('POST', '/auth/login', { usuario, contrasena }),
  profile: () => request('GET', '/auth/perfil'),

  list: (resource, params = {}) => request('GET', `/api/${resource}${query(params)}`),
  get: (resource, id) => request('GET', `/api/${resource}/${id}`),
  create: (resource, data) => request('POST', `/api/${resource}`, data),
  update: (resource, id, data) => request('PUT', `/api/${resource}/${id}`, data),
  remove: (resource, id) => request('DELETE', `/api/${resource}/${id}`),

  suspendMember: (id) => request('PATCH', `/api/miembros/${id}/suspender`),
  activateMember: (id) => request('PATCH', `/api/miembros/${id}/activar`),
  consumption: (id, mes) => request('GET', `/api/miembros/${id}/consumo${query({ mes })}`),

  availability: (params) => request('GET', `/api/disponibilidad${query(params)}`),

  bookingAction: (id, action) => request('POST', `/api/reservas/${id}/${action}`),
  addService: (id, servicioId, cantidad) => request('POST', `/api/reservas/${id}/servicios`, { servicioId, cantidad }),
  removeService: (id, servicioId) => request('DELETE', `/api/reservas/${id}/servicios/${servicioId}`),
};
