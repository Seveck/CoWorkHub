// Utilidades de interfaz: creación de elementos, avisos, diálogos, formularios y tablas.

/** Crea un elemento: h('button', { class: 'btn', onclick }, 'Texto'). */
export function h(tag, attrs = {}, ...children) {
  const element = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs || {})) {
    if (value === undefined || value === null || value === false) continue;
    if (key.startsWith('on')) element.addEventListener(key.slice(2), value);
    else if (key === 'class') element.className = value;
    else if (value === true) element.setAttribute(key, '');
    else element.setAttribute(key, value);
  }
  for (const child of children.flat()) {
    if (child === undefined || child === null || child === false) continue;
    element.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
  return element;
}

/** Reemplaza el contenido del contenedor, ignorando los hijos null o false. */
export function render(container, ...children) {
  container.replaceChildren(...children.flat().filter((c) => c !== null && c !== undefined && c !== false));
}

/** Fecha local yyyy-MM-dd, desplazada en días (toISOString daría la fecha UTC). */
export function localDate(offsetDays = 0) {
  const date = new Date();
  date.setDate(date.getDate() + offsetDays);
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function toast(message, type = 'ok') {
  const container = document.getElementById('toasts');
  const item = h('div', { class: `toast toast-${type}`, role: 'status' }, message);
  container.append(item);
  setTimeout(() => item.remove(), type === 'error' ? 7000 : 4000);
}

export function showError(error) {
  const code = error.codigo ? ` (${error.codigo})` : '';
  toast(`${error.message}${code}`, 'error');
}

/** Ejecuta una acción mostrando el error si falla. Devuelve true si salió bien. */
export async function attempt(action, successMessage) {
  try {
    await action();
    if (successMessage) toast(successMessage);
    return true;
  } catch (error) {
    showError(error);
    return false;
  }
}

/** Diálogo modal con un formulario. onSubmit recibe los datos; si devuelve true se cierra. */
export function openDialog(title, body, { submitLabel = 'Guardar', onSubmit } = {}) {
  const dialog = h('dialog', { class: 'dialog' });
  const form = h('form', { method: 'dialog' },
    h('header', {}, h('h2', {}, title)),
    h('div', { class: 'dialog-body' }, body),
    h('footer', {},
      h('button', { type: 'button', class: 'btn btn-ghost', onclick: () => dialog.close() }, onSubmit ? 'Cancelar' : 'Cerrar'),
      onSubmit ? h('button', { type: 'submit', class: 'btn' }, submitLabel) : null));
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    if (!onSubmit) return dialog.close();
    const button = form.querySelector('button[type=submit]');
    button.disabled = true;
    try {
      if (await onSubmit(form)) dialog.close();
    } finally {
      button.disabled = false;
    }
  });
  dialog.append(form);
  dialog.addEventListener('close', () => dialog.remove());
  document.body.append(dialog);
  dialog.showModal();
  return dialog;
}

export function confirmDialog(message) {
  return new Promise((resolve) => {
    let accepted = false;
    const dialog = openDialog('Confirmar', h('p', {}, message), {
      submitLabel: 'Aceptar',
      onSubmit: () => { accepted = true; return true; },
    });
    dialog.addEventListener('close', () => resolve(accepted));
  });
}

/**
 * Campos de formulario a partir de definiciones:
 * { name, label, type: text|number|email|password|time|date|datetime-local|select|multiselect|checkbox,
 *   options: [{ value, label }], required, min, max, step, placeholder }
 */
export function formFields(fields, values = {}) {
  return fields.map((field) => {
    const value = values[field.name];
    let input;
    if (field.type === 'select' || field.type === 'multiselect') {
      input = h('select', { name: field.name, required: field.required, multiple: field.type === 'multiselect' },
        field.type === 'select' && !field.required ? h('option', { value: '' }, field.placeholder || '—') : null,
        (field.options || []).map((option) => {
          const selected = field.type === 'multiselect'
            ? (value || []).map(String).includes(String(option.value))
            : String(value ?? '') === String(option.value);
          return h('option', { value: option.value, selected }, option.label);
        }));
    } else if (field.type === 'checkbox') {
      input = h('input', { type: 'checkbox', name: field.name, checked: value !== false });
    } else {
      input = h('input', {
        type: field.type || 'text', name: field.name, value: value ?? '', required: field.required,
        min: field.min, max: field.max, step: field.step, placeholder: field.placeholder,
      });
    }
    return h('label', { class: field.type === 'checkbox' ? 'field field-check' : 'field' },
      h('span', {}, field.label), input);
  });
}

/** Lee el formulario y convierte cada campo a su tipo (números, booleanos, listas). */
export function readForm(form, fields) {
  const data = {};
  for (const field of fields) {
    const input = form.elements[field.name];
    if (!input) continue;
    if (field.type === 'checkbox') data[field.name] = input.checked;
    else if (field.type === 'multiselect') data[field.name] = [...input.selectedOptions].map((o) => Number(o.value));
    else if (field.type === 'number' || field.numeric) data[field.name] = input.value === '' ? null : Number(input.value);
    else data[field.name] = input.value === '' ? null : input.value;
  }
  return data;
}

/** Tabla: columns = [{ label, value: (row) => texto o nodo }]. */
export function table(columns, rows, emptyMessage = 'No hay registros.') {
  if (!rows.length) return h('p', { class: 'empty' }, emptyMessage);
  return h('div', { class: 'table-wrap' },
    h('table', {},
      h('thead', {}, h('tr', {}, columns.map((c) => h('th', {}, c.label)))),
      h('tbody', {}, rows.map((row) => h('tr', {}, columns.map((c) => h('td', {}, c.value(row))))))));
}

export function actions(...buttons) {
  return h('div', { class: 'row-actions' }, buttons.filter(Boolean));
}

export function button(label, onclick, variant = '') {
  return h('button', { type: 'button', class: `btn btn-sm ${variant}`.trim(), onclick }, label);
}

const money = new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 });
export const formatMoney = (value) => money.format(Number(value || 0));
export const formatHours = (value) => `${Number(value || 0).toLocaleString('es-CO', { maximumFractionDigits: 2 })} h`;
export function formatDateTime(value) {
  if (!value) return '';
  const [date, time] = value.split('T');
  return `${date} ${time.slice(0, 5)}`;
}

const STATUS_LABELS = {
  PENDING: 'Pendiente', CONFIRMED: 'Confirmada', COMPLETED: 'Completada', CANCELLED: 'Cancelada',
  ACTIVE: 'Activo', SUSPENDED: 'Suspendido',
};
export function badge(status) {
  return h('span', { class: `badge badge-${status.toLowerCase()}` }, STATUS_LABELS[status] || status);
}

/** Encabezado de sección con título y botones. */
export function sectionHeader(title, ...buttons) {
  return h('div', { class: 'section-header' }, h('h2', {}, title), h('div', { class: 'section-tools' }, buttons));
}
