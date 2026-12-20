import { api } from '../api.js';
import {
  h, table, actions, button, openDialog, confirmDialog, attempt, showError, toast,
  sectionHeader, badge, formatMoney, formatHours, formatDateTime, render, localDate,
} from '../ui.js';

const isStaff = (user) => user.rol === 'ADMIN' || user.rol === 'RECEPTIONIST';
const today = () => localDate();

export async function renderBookings(container, user) {
  const results = h('div');
  let lastQuery = isStaff(user) ? { estado: 'PENDING' } : { miembroId: user.miembroId };

  const load = async (params = lastQuery) => {
    lastQuery = params;
    try {
      const rows = await api.list('reservas', params);
      results.replaceChildren(bookingsTable(rows, user, () => load()));
    } catch (error) {
      showError(error);
    }
  };

  render(container, 
    sectionHeader(isStaff(user) ? 'Reservas' : 'Mis reservas',
      button('Nueva reserva', () => openBookingForm(user, {}, () => load()))),
    isStaff(user) ? await staffFilters(load) : null,
    results);
  await load();
}

/** Filtros de ADMIN y RECEPTIONIST: la API acepta uno solo a la vez. */
async function staffFilters(load) {
  let members = [];
  let rooms = [];
  try {
    [members, rooms] = await Promise.all([api.list('miembros'), api.list('salas')]);
  } catch (error) {
    showError(error);
  }
  const byStatus = h('form', { class: 'filters' },
    h('label', { class: 'field' }, h('span', {}, 'Estado'),
      h('select', { name: 'estado' }, ['PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED']
        .map((s) => h('option', { value: s }, badge(s).textContent)))),
    h('button', { class: 'btn btn-ghost', type: 'submit' }, 'Por estado'));
  const byMember = h('form', { class: 'filters' },
    h('label', { class: 'field' }, h('span', {}, 'Miembro'),
      h('select', { name: 'miembroId' }, members.map((m) => h('option', { value: m.id }, m.nombreCompleto)))),
    h('button', { class: 'btn btn-ghost', type: 'submit' }, 'Por miembro'));
  const byRoom = h('form', { class: 'filters' },
    h('label', { class: 'field' }, h('span', {}, 'Sala'),
      h('select', { name: 'salaId' }, rooms.map((r) => h('option', { value: r.id }, `${r.nombre} · ${r.sedeNombre}`)))),
    h('label', { class: 'field' }, h('span', {}, 'Fecha'), h('input', { type: 'date', name: 'fecha', value: today(), required: true })),
    h('button', { class: 'btn btn-ghost', type: 'submit' }, 'Por sala y fecha'));

  byStatus.addEventListener('submit', (e) => { e.preventDefault(); load({ estado: byStatus.elements.estado.value }); });
  byMember.addEventListener('submit', (e) => { e.preventDefault(); load({ miembroId: byMember.elements.miembroId.value }); });
  byRoom.addEventListener('submit', (e) => {
    e.preventDefault();
    load({ salaId: byRoom.elements.salaId.value, fecha: byRoom.elements.fecha.value });
  });
  return h('div', { class: 'filter-bar' }, byStatus, byMember, byRoom);
}

function bookingsTable(rows, user, reload) {
  return table([
    { label: '#', value: (b) => b.id },
    { label: 'Sala', value: (b) => h('div', {}, b.salaNombre, h('small', {}, b.sedeNombre)) },
    { label: 'Miembro', value: (b) => b.miembroNombre },
    { label: 'Horario', value: (b) => `${formatDateTime(b.inicio)} – ${b.fin.slice(11, 16)}` },
    { label: 'Estado', value: (b) => badge(b.estado) },
    { label: 'Total', value: (b) => formatMoney(b.costoTotal) },
    { label: 'Cargo cancelación', value: (b) => (Number(b.cargoCancelacion) > 0 ? formatMoney(b.cargoCancelacion) : '—') },
    { label: '', value: (b) => bookingActions(b, user, reload) },
  ], rows, 'No hay reservas con ese filtro.');
}

function bookingActions(booking, user, reload) {
  const staff = isStaff(user);
  const active = booking.estado === 'PENDING' || booking.estado === 'CONFIRMED';
  return actions(
    button('Detalle', () => showDetail(booking.id, user, reload), 'btn-ghost'),
    staff && booking.estado === 'PENDING' ? button('Confirmar', () => runAction(booking, 'confirmar', reload)) : null,
    staff && booking.estado === 'CONFIRMED' ? button('Completar', () => runAction(booking, 'completar', reload)) : null,
    active ? button('Cancelar', () => cancelBooking(booking, reload), 'btn-danger') : null);
}

async function runAction(booking, action, reload) {
  const message = action === 'confirmar' ? 'Reserva confirmada' : 'Reserva completada';
  if (await attempt(() => api.bookingAction(booking.id, action), message)) reload();
}

async function cancelBooking(booking, reload) {
  if (!(await confirmDialog(`¿Cancelar la reserva #${booking.id}? Con menos de 24 h se cobra el 50 % de la sala.`))) return;
  try {
    const result = await api.bookingAction(booking.id, 'cancelar');
    toast(`${result.detalle} Cargo: ${formatMoney(result.cargoCancelacion)}.`);
    reload();
  } catch (error) {
    showError(error);
  }
}

/** Detalle de la reserva con sus servicios; en PENDING permite agregar y quitar servicios. */
async function showDetail(bookingId, user, reload) {
  let booking;
  let services = [];
  try {
    [booking, services] = await Promise.all([api.get('reservas', bookingId), api.list('servicios-adicionales')]);
  } catch (error) {
    return showError(error);
  }
  const body = h('div');
  const render = (b) => {
    const editable = b.estado === 'PENDING';
    const serviceSelect = h('select', { name: 'servicioId' }, services.map((s) => h('option', { value: s.id }, `${s.nombre} (${formatMoney(s.precioUnitario)})`)));
    const quantity = h('input', { type: 'number', min: 1, value: 1, class: 'input-sm' });
    body.replaceChildren(
      h('dl', { class: 'details' },
        h('dt', {}, 'Sala'), h('dd', {}, `${b.salaNombre} · ${b.sedeNombre}`),
        h('dt', {}, 'Miembro'), h('dd', {}, b.miembroNombre),
        h('dt', {}, 'Horario'), h('dd', {}, `${formatDateTime(b.inicio)} – ${b.fin.slice(11, 16)}`),
        h('dt', {}, 'Asistentes'), h('dd', {}, b.asistentes),
        h('dt', {}, 'Estado'), h('dd', {}, badge(b.estado)),
        h('dt', {}, 'Horas del plan usadas'), h('dd', {}, formatHours(b.horasIncluidas)),
        h('dt', {}, 'Costo sala'), h('dd', {}, formatMoney(b.costoSala)),
        h('dt', {}, 'Costo servicios'), h('dd', {}, formatMoney(b.costoServicios)),
        h('dt', {}, 'Total'), h('dd', {}, h('strong', {}, formatMoney(b.costoTotal))),
        Number(b.cargoCancelacion) > 0 ? [h('dt', {}, 'Cargo de cancelación'), h('dd', {}, formatMoney(b.cargoCancelacion))] : null),
      h('h3', {}, 'Servicios'),
      table([
        { label: 'Servicio', value: (i) => i.servicioNombre },
        { label: 'Cantidad', value: (i) => i.cantidad },
        { label: 'Precio', value: (i) => formatMoney(i.precioUnitarioAplicado) },
        { label: 'Subtotal', value: (i) => formatMoney(i.subtotal) },
        { label: '', value: (i) => (editable ? button('Quitar', async () => {
          try {
            render(await api.removeService(b.id, i.servicioId));
            reload();
          } catch (error) {
            showError(error);
          }
        }, 'btn-danger') : '') },
      ], b.servicios, 'Sin servicios adicionales.'),
      editable ? h('div', { class: 'inline-form' }, serviceSelect, quantity, button('Agregar servicio', async () => {
        try {
          render(await api.addService(b.id, Number(serviceSelect.value), Number(quantity.value)));
          reload();
        } catch (error) {
          showError(error);
        }
      })) : h('p', { class: 'hint' }, 'Los servicios solo se pueden cambiar mientras la reserva está pendiente.'));
  };
  render(booking);
  openDialog(`Reserva #${booking.id}`, body);
}

/**
 * Formulario de nueva reserva. prefill puede traer { sedeId, salaId, fecha, horaInicio, horaFin }.
 * ADMIN y RECEPTIONIST eligen el miembro; un MEMBER reserva a su nombre.
 */
export async function openBookingForm(user, prefill = {}, onCreated = () => {}) {
  let locations; let rooms; let services; let members = [];
  try {
    [locations, rooms, services] = await Promise.all([api.list('sedes'), api.list('salas'), api.list('servicios-adicionales')]);
    if (isStaff(user)) members = (await api.list('miembros', { estado: 'ACTIVE' }));
  } catch (error) {
    return showError(error);
  }

  const location = h('select', { name: 'sedeId', required: true },
    locations.map((l) => h('option', { value: l.id, selected: String(l.id) === String(prefill.sedeId) }, l.nombre)));
  const room = h('select', { name: 'salaId', required: true });
  const fillRooms = () => {
    room.replaceChildren(...rooms
      .filter((r) => r.activa && String(r.sedeId) === location.value)
      .map((r) => h('option', { value: r.id, selected: String(r.id) === String(prefill.salaId) },
        `${r.nombre} · ${r.capacidad} pers. · ${formatMoney(r.tarifaHora)}/h`)));
  };
  location.addEventListener('change', fillRooms);
  fillRooms();

  const serviceRows = h('div', { class: 'service-rows' });
  const addServiceRow = () => {
    const row = h('div', { class: 'inline-form' },
      h('select', { name: 'servicioId' }, services.map((s) => h('option', { value: s.id }, `${s.nombre} (${formatMoney(s.precioUnitario)})`))),
      h('input', { type: 'number', name: 'cantidad', min: 1, value: 1, class: 'input-sm' }),
      button('Quitar', () => row.remove(), 'btn-ghost'));
    serviceRows.append(row);
  };

  const field = (label, input) => h('label', { class: 'field' }, h('span', {}, label), input);
  const body = h('div', {},
    h('div', { class: 'form-grid' },
      isStaff(user)
        ? field('Miembro', h('select', { name: 'miembroId', required: true },
          members.map((m) => h('option', { value: m.id }, `${m.nombreCompleto} (${m.planNombre})`))))
        : null,
      field('Sede', location),
      field('Sala', room),
      field('Fecha', h('input', { type: 'date', name: 'fecha', required: true, value: prefill.fecha || today() })),
      field('Hora de inicio', h('input', { type: 'time', name: 'horaInicio', required: true, step: 1800, value: prefill.horaInicio || '09:00' })),
      field('Hora de fin', h('input', { type: 'time', name: 'horaFin', required: true, step: 1800, value: prefill.horaFin || '10:00' })),
      field('Asistentes', h('input', { type: 'number', name: 'asistentes', min: 1, required: true, value: prefill.asistentes || 1 }))),
    h('h3', {}, 'Servicios adicionales'),
    serviceRows,
    button('Agregar servicio', addServiceRow, 'btn-ghost'),
    h('p', { class: 'hint' }, 'Bloques de 30 minutos, entre 30 min y 8 h, dentro del horario de la sede y con 1 h de anticipación.'));

  openDialog('Nueva reserva', body, {
    submitLabel: 'Reservar',
    onSubmit: async (form) => {
      const f = form.elements;
      const request = {
        salaId: Number(f.salaId.value),
        miembroId: isStaff(user) ? Number(f.miembroId.value) : undefined,
        inicio: `${f.fecha.value}T${f.horaInicio.value}:00`,
        fin: `${f.fecha.value}T${f.horaFin.value}:00`,
        asistentes: Number(f.asistentes.value),
        servicios: [...serviceRows.children].map((row) => ({
          servicioId: Number(row.querySelector('[name=servicioId]').value),
          cantidad: Number(row.querySelector('[name=cantidad]').value),
        })),
      };
      try {
        const booking = await api.create('reservas', request);
        toast(`Reserva #${booking.id} creada. Horas del plan: ${formatHours(booking.horasIncluidas)} · Total: ${formatMoney(booking.costoTotal)}`);
        onCreated(booking);
        return true;
      } catch (error) {
        showError(error);
        return false;
      }
    },
  });
}
