export function fmtMoney(value) {
  const n = Number(value || 0)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

export function money(value) {
  return '¥' + fmtMoney(value)
}

export function fmtNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

export function fmtPercent(value, digits = 2) {
  if (value === null || value === undefined) return '—'
  return (Number(value) * 100).toFixed(digits) + '%'
}

export function fmtRate(value, digits = 4) {
  if (value === null || value === undefined) return '—'
  return Number(value).toFixed(digits)
}

export function fmtDate(value, withTime = true) {
  if (!value) return '—'
  const s = String(value)
  return withTime ? s.slice(0, 16) : s.slice(0, 10)
}

export function fmtLatency(ms) {
  if (ms === null || ms === undefined) return '—'
  return ms >= 1000 ? (ms / 1000).toFixed(2) + ' s' : ms + ' ms'
}

export function stars(rating) {
  return Math.round(Number(rating || 0))
}

export function statusLabel(status) {
  const map = {
    PENDING_PAYMENT: '待支付', PAID: '待发货', SHIPPED: '待收货', COMPLETED: '已完成', CANCELLED: '已取消',
    DRAFT: '草稿', ON_SALE: '在售', OFF_SHELF: '已下架',
    ENABLED: '启用', DISABLED: '禁用',
    VISIBLE: '显示中', HIDDEN: '已隐藏',
    OPEN: '待处理', WAITING_USER: '待用户确认', PROCESSING: '处理中', CLOSED: '已关闭',
    ARCHIVED: '已归档', PUBLISHED: '已发布', BUILDING: '构建中', ACTIVE: '生效中', SUPERSEDED: '历史版本', FAILED: '失败',
    RUNNING: '运行中', SUCCESS: '已完成',
    USER: '普通用户', ADMIN: '管理员',
    MANUAL: '手动创建', AI: 'AI 会话',
    PRODUCT: '商品咨询', ORDER: '订单问题', ACCOUNT: '账户问题', COMPLAINT: '投诉建议', OTHER: '其他',
    FAQ: '常见问题', POLICY: '政策规则', GUIDE: '使用指南'
  }
  return map[status] || status || '—'
}

export function orderActionsLabel(action) {
  return { PAY: '模拟支付', CANCEL: '取消订单', CONFIRM: '确认收货', REVIEW: '去评价', SHIP: '发货' }[action] || action
}

export function categoryIcon(name) {
  const map = { '数码': 'headphones', '家居生活': 'lamp', '食品饮料': 'coffee', '服饰鞋包': 'bag', '美妆个护': 'drop', '运动户外': 'dumbbell', '图书文创': 'book', '母婴玩具': 'toy' }
  return map[name] || 'grid'
}

export function uuid() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
    const r = Math.random() * 16 | 0
    const v = c === 'x' ? r : (r & 0x3 | 0x8)
    return v.toString(16)
  })
}

export function debounce(fn, wait = 300) {
  let timer = null
  return (...args) => {
    clearTimeout(timer)
    timer = setTimeout(() => fn(...args), wait)
  }
}
