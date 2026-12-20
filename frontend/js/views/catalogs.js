import { api } from '../api.js';
import {
  h, table, actions, button, openDialog, confirmDialog, formFields, readForm, attempt, showError,
  formatMoney, sectionHeader, render,
} from '../ui.js';

const ROOM_TYPES = [
  { value: 'MEETING_ROOM', label: 'Sala de reuniones' },
  { value: 'PRIVATE_OFFICE', label: 'Oficina privada' },
  { value: 'DESK', label: 'Escritorio' },
];
const roomTypeLabel = (type) => ROOM_TYPES.find((t) => t.value === type)?.label || type;

/** Definición de cada catálogo: recurso de la API, columnas y campos del formulario. */
const CATALOGS = {
  sedes: {
    title: 'Sedes',
    singular: 'sede',
    newTitle: 'Nueva sede',
    columns: [
      { label: 'Nombre', value: (r) => r.nombre },
      { label: 'Ciudad', value: (r) => r.ciudad },
      { label: 'Dirección', value: (r) => r.direccion },
      { label: 'Horario', value: (r) => `${r.horaApertura} a ${r.horaCierre}` },
    ],
    fields: async () => [
      { name: 'nombre', label: 'Nombre', required: true },
      { name: 'ciudad', label: 'Ciudad', required: true },
      { name: 'direccion', label: 'Dirección', required: true },
      { name: 'horaApertura', label: 'Apertura', type: 'time', required: true },
      { name: 'horaCierre', label: 'Cierre', type: 'time', required: true },
    ],
  },
  salas: {
    title: 'Salas',
    singular: 'sala',
    newTitle: 'Nueva sala',
    columns: [
      { label: 'Nombre', value: (r) => r.nombre },
      { label: 'Sede', value: (r) => r.sedeNombre },
      { label: 'Tipo', value: (r) => roomTypeLabel(r.tipo) },
      { label: 'Capacidad', value: (r) => r.capacidad },
      { label: 'Tarifa/hora', value: (r) => formatMoney(r.tarifaHora) },
      { label: 'Equipamiento', value: (r) => r.equipamiento.map((e) => e.nombre).join(', ') },
      { label: 'Estado', value: (r) => h('span', { class: `badge ${r.activa ? 'badge-active' : 'badge-cancelled'}` }, r.activa ? 'Activa' : 'Inactiva') },
    ],
    toForm: (r) => ({ ...r, equipamientoIds: r.equipamiento.map((e) => e.id) }),
    fields: async () => {
      const [locations, equipment] = await Promise.all([api.list('sedes'), api.list('equipamientos')]);
      return [
        { name: 'nombre', label: 'Nombre', required: true },
        { name: 'sedeId', label: 'Sede', type: 'select', required: true, numeric: true,
          options: locations.map((l) => ({ value: l.id, label: l.nombre })) },
        { name: 'tipo', label: 'Tipo', type: 'select', required: true, options: ROOM_TYPES },
        { name: 'capacidad', label: 'Capacidad', type: 'number', min: 1, required: true },
        { name: 'tarifaHora', label: 'Tarifa por hora', type: 'number', min: 0, step: '0.01', required: true },
        { name: 'equipamientoIds', label: 'Equipamiento (Ctrl para varios)', type: 'multiselect',
          options: equipment.map((e) => ({ value: e.id, label: e.nombre })) },
        { name: 'activa', label: 'Activa', type: 'checkbox' },
      ];
    },
  },
  equipamientos: {
    title: 'Equipamiento',
    singular: 'equipamiento',
    newTitle: 'Nuevo equipamiento',
    columns: [{ label: 'Nombre', value: (r) => r.nombre }],
    fields: async () => [{ name: 'nombre', label: 'Nombre', required: true }],
  },
  'servicios-adicionales': {
    title: 'Servicios adicionales',
    singular: 'servicio',
    newTitle: 'Nuevo servicio adicional',
    columns: [
      { label: 'Nombre', value: (r) => r.nombre },
      { label: 'Precio unitario', value: (r) => formatMoney(r.precioUnitario) },
    ],
    fields: async () => [
      { name: 'nombre', label: 'Nombre', required: true },
      { name: 'precioUnitario', label: 'Precio unitario', type: 'number', min: 0, step: '0.01', required: true },
    ],
  },
  planes: {
    title: 'Planes de membresía',
    singular: 'plan',
    newTitle: 'Nuevo plan',
    columns: [
      { label: 'Nombre', value: (r) => r.nombre },
      { label: 'Horas incluidas/mes', value: (r) => r.horasIncluidasMes },
      { label: 'Descuento excedente', value: (r) => `${Number(r.descuentoExcedente)} %` },
      { label: 'Máx. reservas activas', value: (r) => r.maxReservasActivas },
    ],
    fields: async () => [
      { name: 'nombre', label: 'Nombre', required: true },
      { name: 'horasIncluidasMes', label: 'Horas incluidas por mes', type: 'number', min: 0, required: true },
      { name: 'descuentoExcedente', label: 'Descuento sobre excedente (%)', type: 'number', min: 0, max: 100, step: '0.01', required: true },
      { name: 'maxReservasActivas', label: 'Máximo de reservas activas', type: 'number', min: 1, required: true },
    ],
  },
};

export const CATALOG_KEYS = Object.keys(CATALOGS);
export const catalogTitle = (key) => CATALOGS[key].title;

export async function renderCatalog(container, key, user) {
  const catalog = CATALOGS[key];
  const isAdmin = user.rol === 'ADMIN';
  const reload = () => renderCatalog(container, key, user);

  let rows;
  try {
    rows = await api.list(key);
  } catch (error) {
    showError(error);
    rows = [];
  }

  const openForm = async (row) => {
    let fields;
    try {
      fields = await catalog.fields();
    } catch (error) {
      return showError(error);
    }
    const values = row ? (catalog.toForm ? catalog.toForm(row) : row) : {};
    openDialog(row ? `Editar ${catalog.singular}` : catalog.newTitle,
      h('div', { class: 'form-grid' }, formFields(fields, values)), {
      onSubmit: async (form) => {
        const data = readForm(form, fields);
        const ok = await attempt(
          () => (row ? api.update(key, row.id, data) : api.create(key, data)),
          row ? 'Cambios guardados' : 'Registro creado');
        if (ok) reload();
        return ok;
      },
    });
  };

  const remove = async (row) => {
    if (!(await confirmDialog(`¿Eliminar "${row.nombre}"?`))) return;
    if (await attempt(() => api.remove(key, row.id), 'Registro eliminado')) reload();
  };

  const columns = [...catalog.columns];
  if (isAdmin) {
    columns.push({
      label: '',
      value: (row) => actions(button('Editar', () => openForm(row), 'btn-ghost'),
        button('Eliminar', () => remove(row), 'btn-danger')),
    });
  }

  render(container, 
    sectionHeader(catalog.title, isAdmin ? button('Agregar', () => openForm(null)) : null),
    isAdmin ? null : h('p', { class: 'hint' }, 'Solo el administrador puede modificar los catálogos.'),
    table(columns, rows));
}
