import http from './http'

const pending = new Map()

export function reportExposure(requestId, productId) {
  if (!requestId || !productId) return
  const key = requestId
  let entry = pending.get(key)
  if (!entry) {
    entry = { ids: new Set(), timer: null }
    pending.set(key, entry)
  }
  entry.ids.add(productId)
  if (entry.timer) clearTimeout(entry.timer)
  entry.timer = setTimeout(async () => {
    const ids = Array.from(entry.ids)
    pending.delete(key)
    try {
      await http.post('/recommendations/exposures', { requestId: key, productIds: ids.slice(0, 50) })
    } catch (e) { /* 曝光上报失败不阻断页面 */ }
  }, 350)
}
