import { api } from '../api.js';
import {
  h, table, actions, button, openDialog, confirmDialog, formFields, readForm, attempt, showError,
  sectionHeader, badge, formatHours, render, localDate,
} from '../ui.js';

const currentMonth = () => localDate().slice(0, 7);

export async function renderMembers(container) {
  const filters = h('form', { class: 'filters' },
    h('label', { class: 'field' }, h('span', {}, 'Nombre'), h('input', { name: 'nombre', placeholder: 'Buscar por nombre' })),
    h('label', { class: 'field' }, h('span', {}, 'Estado'),
      h('select', { name: 'estado' },
        h('option', { value: '' }, 'Todos'),
        h('option', { value: 'ACTIVE' }, 'Activos'),
        h('option', { value: 'SUSPENDED' }, 'Suspendidos'))),
    h('button', { class: 'btn', type: 'submit' }, 'Filtrar'));
  const results = h('div');

  const load = async () => {
    try {
      const rows = await api.list('miembros', {
        nombre: filters.elements.nombre.value.trim(),
        estado: filters.elements.estado.value,
      });
      results.replaceChildren(table([
        { label: 'Documento', value: (m) => m.documento },
        { label: 'Nombre', value: (m) => m.nombreCompleto },
        { label: 'Email', value: (m) => m.email },
        { label: 'Plan', value: (m) => m.planNombre },
        { label: 'Usuario', value: (m) => m.usuario || '—' },
        { label: 'Estado', value: (m) => badge(m.estado) },
        { label: '', value: (m) => actions(
          button('Consumo', () => showConsumption(m.id, m.nombreCompleto), 'btn-ghost'),
          button('Editar', () => openForm(m, load), 'btn-ghost'),
          m.estado === 'ACTIVE'
            ? button('Suspender', () => changeStatus(m, 'suspender', load), 'btn-warning')
            : button('Activar', () => changeStatus(m, 'activar', load), 'btn-ghost'),
          button('Eliminar', () => removeMember(m, load), 'btn-danger')) },
      ], rows));
    } catch (error) {
      showError(error);
    }
  };

  filters.addEventListener('submit', (event) => { event.preventDefault(); load(); });
  render(container, 
    sectionHeader('Miembros', button('Registrar miembro', () => openForm(null, load))),
    filters, results);
  await load();
}

async function openForm(member, reload) {
  let plans;
  try {
    plans = await api.list('planes');
  } catch (error) {
    return showError(error);
  }
  const planField = { name: 'planId', label: 'Plan', type: 'select', required: true, numeric: true,
    options: plans.map((p) => ({ value: p.id, label: `${p.nombre} (${p.horasIncluidasMes} h/mes)` })) };
  const fields = member
    ? [
      { name: 'nombreCompleto', label: 'Nombre completo', required: true },
      { name: 'email', label: 'Email', type: 'email', required: true },
      planField,
    ]
    : [
      { name: 'documento', label: 'Documento', required: true, placeholder: 'Solo dígitos' },
      { name: 'nombreCompleto', label: 'Nombre completo', required: true },
      { name: 'email', label: 'Email', type: 'email', required: true },
      planField,
      { name: 'usuario', label: 'Usuario para iniciar sesión', required: true },
      { name: 'contrasena', label: 'Contraseña', type: 'password', required: true },
    ];
  openDialog(member ? 'Editar miembro' : 'Registrar miembro',
    h('div', { class: 'form-grid' }, formFields(fields, member || {})), {
      onSubmit: async (form) => {
        const data = readForm(form, fields);
        const ok = await attempt(
          () => (member ? api.update('miembros', member.id, data) : api.create('miembros', data)),
          member ? 'Miembro actualizado' : 'Miembro registrado');
        if (ok) reload();
        return ok;
      },
    });
}

async function changeStatus(member, action, reload) {
  const call = action === 'suspender' ? api.suspendMember : api.activateMember;
  const message = action === 'suspender' ? 'Miembro suspendido' : 'Miembro activado';
  if (await attempt(() => call(member.id), message)) reload();
}

async function removeMember(member, reload) {
  if (!(await confirmDialog(`¿Eliminar a ${member.nombreCompleto} y su usuario?`))) return;
  if (await attempt(() => api.remove('miembros', member.id), 'Miembro eliminado')) reload();
}

/** Diálogo con el consumo mensual; se puede cambiar el mes. */
export function showConsumption(memberId, name) {
  const month = h('input', { type: 'month', value: currentMonth() });
  const result = h('div', { class: 'consumption' });
  const load = async () => {
    try {
      result.replaceChildren(consumptionCards(await api.consumption(memberId, month.value)));
    } catch (error) {
      showError(error);
    }
  };
  month.addEventListener('change', load);
  openDialog(`Consumo de ${name}`, h('div', {},
    h('label', { class: 'field' }, h('span', {}, 'Mes'), month), result));
  load();
}

export function consumptionCards(c) {
  const card = (label, value, variant = '') => h('div', { class: `stat ${variant}`.trim() },
    h('span', { class: 'stat-label' }, label), h('strong', {}, value));
  return h('div', {},
    h('p', { class: 'hint' }, `Plan ${c.plan} · ${c.mes}`),
    h('div', { class: 'stats' },
      card('Incluidas', formatHours(c.horasIncluidas)),
      card('Usadas', formatHours(c.horasUsadas)),
      card('Restantes', formatHours(c.horasRestantes), 'stat-ok'),
      card('Excedentes', formatHours(c.horasExcedentes), Number(c.horasExcedentes) > 0 ? 'stat-warn' : '')));
}

/** Vista "Mi consumo" para el rol MEMBER. */
export async function renderMyConsumption(container, user) {
  const month = h('input', { type: 'month', value: currentMonth() });
  const result = h('div');
  const load = async () => {
    try {
      result.replaceChildren(consumptionCards(await api.consumption(user.miembroId, month.value)));
    } catch (error) {
      showError(error);
    }
  };
  month.addEventListener('change', load);
  render(container, sectionHeader('Mi consumo'),
    h('label', { class: 'field field-inline' }, h('span', {}, 'Mes'), month), result);
  await load();
}
