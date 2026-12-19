import './icons-data.js'

export function iconSvg(name, size = 20, cls = '') {
  const body = window.ICON_PATHS && window.ICON_PATHS[name]
    ? window.ICON_PATHS[name]
    : '<circle cx="12" cy="12" r="8"/><path d="M12 8v4M12 16h.01"/>'
  const s = size || 20
  return `<svg class="icon${cls ? ' ' + cls : ''}" width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${body}</svg>`
}
