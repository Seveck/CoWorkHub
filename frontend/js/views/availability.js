import { api } from '../api.js';
import { h, table, button, showError, sectionHeader, formatMoney, render, localDate } from '../ui.js';
import { openBookingForm } from './bookings.js';

const tomorrow = () => localDate(1);

/** Salas libres de una sede en una fecha y un rango horario, con botón para reservar. */
export async function renderAvailability(container, user) {
  let locations = [];
  let equipment = [];
  try {
    [locations, equipment] = await Promise.all([api.list('sedes'), api.list('equipamientos')]);
  } catch (error) {
    showError(error);
  }

  const field = (label, input) => h('label', { class: 'field' }, h('span', {}, label), input);
  const form = h('form', { class: 'filters' },
    field('Sede', h('select', { name: 'sedeId', required: true },
      locations.map((l) => h('option', { value: l.id }, `${l.nombre} (${l.horaApertura}–${l.horaCierre})`)))),
    field('Fecha', h('input', { type: 'date', name: 'fecha', required: true, value: tomorrow() })),
    field('Desde', h('input', { type: 'time', name: 'horaInicio', required: true, step: 1800, value: '09:00' })),
    field('Hasta', h('input', { type: 'time', name: 'horaFin', required: true, step: 1800, value: '11:00' })),
    field('Capacidad mínima', h('input', { type: 'number', name: 'capacidadMinima', min: 1, placeholder: 'Opcional' })),
    h('fieldset', { class: 'checks' }, h('legend', {}, 'Equipamiento'),
      equipment.map((e) => h('label', {}, h('input', { type: 'checkbox', name: 'equipamiento', value: e.id }), e.nombre))),
    h('button', { class: 'btn', type: 'submit' }, 'Buscar'));
  const results = h('div');

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const f = form.elements;
    const params = {
      sedeId: f.sedeId.value,
      fecha: f.fecha.value,
      horaInicio: f.horaInicio.value,
      horaFin: f.horaFin.value,
      capacidadMinima: f.capacidadMinima.value,
      equipamientoIds: [...form.querySelectorAll('[name=equipamiento]:checked')].map((c) => c.value).join(','),
    };
    try {
      const rooms = await api.availability(params);
      results.replaceChildren(table([
        { label: 'Sala', value: (r) => r.nombre },
        { label: 'Capacidad', value: (r) => r.capacidad },
        { label: 'Tarifa/hora', value: (r) => formatMoney(r.tarifaHora) },
        { label: 'Equipamiento', value: (r) => r.equipamiento.map((e) => e.nombre).join(', ') },
        { label: '', value: (r) => button('Reservar', () => openBookingForm(user, {
          sedeId: params.sedeId, salaId: r.id, fecha: params.fecha,
          horaInicio: params.horaInicio, horaFin: params.horaFin, asistentes: params.capacidadMinima || 1,
        }, () => form.requestSubmit())) },
      ], rooms, 'No hay salas libres con esos criterios.'));
    } catch (error) {
      showError(error);
    }
  });

  render(container, sectionHeader('Disponibilidad'), form, results);
}
