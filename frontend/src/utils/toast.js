import { reactive } from 'vue'

export const toastState = reactive({ items: [] })
let seq = 0

export function toast(message, type = 'success', duration = 2600) {
  const id = ++seq
  toastState.items.push({ id, message, type })
  setTimeout(() => {
    const idx = toastState.items.findIndex(x => x.id === id)
    if (idx > -1) toastState.items.splice(idx, 1)
  }, duration)
}

export function toastError(err, fallback = '操作失败，请稍后重试') {
  toast(err?.message || fallback, 'danger', 3200)
}
