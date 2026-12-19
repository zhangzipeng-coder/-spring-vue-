<template>
  <div>
    <div class="admin-page-head">
      <div>
        <h2>AI 工单管理</h2>
        <div class="sub">处理由 AI 客服会话转交或用户手动创建的工单，回复会实时同步到用户端「我的工单」</div>
      </div>
      <span class="pill-soft"><Icon name="headset" :size="12" /> 工单来源：AI 会话摘要 / 人工创建</span>
    </div>

    <div class="kpi-strip mb-16">
      <div class="kpi-mini"><span><Icon name="clock" :size="13" />待处理</span><b>{{ counts.OPEN === null ? '—' : counts.OPEN }}<small>需尽快响应</small></b></div>
      <div class="kpi-mini"><span><Icon name="loader" :size="13" />处理中</span><b>{{ counts.PROCESSING === null ? '—' : counts.PROCESSING }}<small>已回复待继续跟进</small></b></div>
      <div class="kpi-mini"><span><Icon name="bell" :size="13" />待用户确认</span><b>{{ counts.WAITING_USER === null ? '—' : counts.WAITING_USER }}<small>等待用户回复或确认</small></b></div>
      <div class="kpi-mini"><span><Icon name="check-circle" :size="13" />已关闭</span><b>{{ counts.CLOSED === null ? '—' : counts.CLOSED }}<small>共 {{ counts.ALL === null ? '—' : counts.ALL }} 张工单</small></b></div>
    </div>

    <div class="panel mb-16">
      <div class="panel__body" style="padding:12px 16px">
        <div class="toolbar-row">
          <div class="filter-pills">
            <button v-for="f in STATUS_FILTERS" :key="f.key" class="pill" :class="{ 'is-active': filters.status === f.key }" type="button" style="height:30px;font-size:12.5px" @click="setStatus(f.key)">
              {{ f.label }}<span class="count">{{ counts[f.countKey] === null ? '—' : counts[f.countKey] }}</span>
            </button>
          </div>
          <div class="flex gap-8 items-center flex-wrap">
            <select v-model="filters.category" class="select select--sm" style="width:118px" aria-label="按工单类型筛选" @change="search">
              <option value="">全部类型</option>
              <option value="PRODUCT">商品咨询</option>
              <option value="ORDER">订单问题</option>
              <option value="ACCOUNT">账户问题</option>
              <option value="COMPLAINT">投诉建议</option>
              <option value="OTHER">其他</option>
            </select>
            <select v-model="filters.source" class="select select--sm" style="width:118px" aria-label="按来源筛选" @change="search">
              <option value="">全部来源</option>
              <option value="AI">AI 会话</option>
              <option value="MANUAL">人工创建</option>
            </select>
            <input v-model.trim="filters.keyword" class="input input--sm" style="width:170px" placeholder="主题 / 工单号 / 用户名" @keyup.enter="search" />
            <button class="btn btn-primary btn-sm" type="button" @click="search"><Icon name="search" :size="14" />查询</button>
            <button class="btn btn-ghost btn-sm" type="button" @click="resetFilters">重置</button>
          </div>
        </div>
      </div>
    </div>

    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" type="button" @click="loadPage">重试</button></div>

    <div class="ticket-layout">
      <div>
        <div v-if="loading && !list.length" class="panel"><div class="text-center text-muted" style="padding:36px 0">加载中…</div></div>
        <div v-else-if="!list.length" class="panel">
          <div class="empty" style="padding:34px 14px">
            <div class="empty__art"><Icon name="ticket" :size="34" /></div>
            <h4>没有符合条件的工单</h4>
            <p>切换状态或来源筛选条件试试，或等待用户在 AI 客服 / 我的工单中创建。</p>
          </div>
        </div>
        <div v-else class="ticket-list">
          <button v-for="t in list" :key="t.id" class="ticket-card" :class="{ 'is-active': t.id === selectedId }" type="button" @click="onSelect(t.id)">
            <div class="ticket-card__top">
              <span class="badge badge--sm" :class="statusBadge(t.status)"><span class="dot"></span>{{ ticketStatusLabel(t.status) }}</span>
              <span class="tag">{{ categoryLabel(t.category) }}</span>
              <span v-if="t.source === 'AI'" class="badge badge--sky badge--sm"><Icon name="bot" :size="11" /> AI 摘要</span>
              <span v-else class="badge badge--gray badge--sm">人工创建</span>
              <span class="ticket-card__no">{{ t.ticketNo }}</span>
            </div>
            <div class="ticket-card__subject">{{ t.subject }}</div>
            <div class="ticket-card__foot">
              <span>用户：{{ t.username || ('#' + t.userId) }}</span>
              <span v-if="t.unreadCount > 0" class="badge badge--rose badge--sm">{{ t.unreadCount }} 条未读</span>
              <span class="time">{{ fmtDate(t.updatedAt) }}</span>
            </div>
          </button>
        </div>
        <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; loadPage() }" />
      </div>

      <div>
        <div v-if="loadingDetail && !detail" class="ticket-thread">
          <div class="empty" style="padding:70px 24px"><div class="empty__art"><Icon name="loader" :size="34" cls="spin" /></div><h4>正在加载工单详情…</h4></div>
        </div>
        <div v-else-if="!detail || !ticket" class="ticket-thread">
          <div class="empty" style="padding:70px 24px">
            <div class="empty__art"><Icon name="message-square" :size="40" /></div>
            <h4>请选择工单</h4>
            <p>点击左侧工单卡片查看问题描述、AI 会话快照与完整对话，并对用户进行回复或关闭工单。</p>
          </div>
        </div>
        <div v-else class="ticket-thread">
          <div class="ticket-thread__head">
            <div class="ticket-admin-head">
              <div>
                <h3>{{ ticket.subject }}</h3>
                <div class="ticket-thread__meta">
                  <span class="badge badge--sm" :class="statusBadge(ticket.status)"><span class="dot"></span>{{ ticketStatusLabel(ticket.status) }}</span>
                  <span class="tag">{{ categoryLabel(ticket.category) }}</span>
                  <span class="badge badge--sm" :class="ticket.source === 'AI' ? 'badge--sky' : 'badge--gray'"><Icon :name="ticket.source === 'AI' ? 'bot' : 'user'" :size="11" />{{ ticket.source === 'AI' ? 'AI 摘要转工单' : '人工创建' }}</span>
                  <span class="mono">{{ ticket.ticketNo }}</span>
                  <span class="num">创建 {{ fmtDate(ticket.createdAt) }}</span>
                </div>
              </div>
              <div class="ticket-user-card">
                <span class="avatar avatar--brand avatar--sm">{{ userInitial }}</span>
                <div>
                  <div class="fw-600" style="font-size:12.5px;color:var(--ink-800)">{{ userDisplay }}</div>
                  <div class="caption">@{{ detail.user?.username || '未知' }} · 用户 ID {{ ticket.userId }}</div>
                </div>
              </div>
            </div>
          </div>

          <div ref="threadBody" class="ticket-thread__body">
            <div v-if="ticket.contextSnapshot" class="ticket-origin">
              <div class="ticket-origin__label"><Icon name="bot" :size="14" />AI 会话快照（由用户确认转工单时摘录，供客服参考）</div>{{ ticket.contextSnapshot }}
            </div>
            <div v-if="!threadItems.length" class="note" style="text-align:center;padding:16px">暂无留言记录</div>
            <div v-for="it in threadItems" :key="it.key" class="ticket-msg" :class="{ 'ticket-msg--me': it.from === 'USER' }">
              <span class="ticket-msg__avatar" :class="it.from === 'USER' ? 'ticket-msg__avatar--me' : 'ticket-msg__avatar--admin'">{{ it.avatar }}</span>
              <div class="ticket-msg__body">
                <div class="ticket-msg__meta">
                  <span class="badge badge--sm" :class="it.from === 'USER' ? 'badge--brand' : 'badge--sky'">{{ it.roleLabel }}</span>
                  <b>{{ it.name }}</b>
                  <span v-if="it.isDesc" class="tag">工单描述</span>
                  <span class="num">{{ fmtDate(it.createdAt) }}</span>
                </div>
                <div class="ticket-msg__bubble">{{ it.content }}</div>
              </div>
            </div>
          </div>

          <div class="ticket-thread__foot">
            <div v-if="ticket.status === 'CLOSED'" class="ticket-closed-bar">
              <Icon name="lock" :size="15" />工单已关闭（{{ fmtDate(ticket.closedAt) }}），用户与客服均无法继续留言。
            </div>
            <template v-else>
              <div v-if="ticket.status === 'WAITING_USER'" class="ticket-closed-bar mb-12" style="background:var(--brand-25);color:var(--brand-700);border-color:var(--brand-100)">
                <Icon name="clock" :size="15" />已回复用户，等待用户确认或补充；期间可继续回复或关闭工单。
              </div>
              <div v-else-if="ticket.status === 'OPEN'" class="ticket-closed-bar mb-12" style="background:var(--yellow-50);color:var(--yellow-700);border-color:var(--yellow-100)">
                <Icon name="clock" :size="15" />用户新提交的工单，尚未回复；发送回复后状态变为「待用户确认」。
              </div>
              <div class="ai-suggest">
                <button v-for="q in QUICK_REPLIES" :key="q.label" class="suggest-chip" type="button" @click="reply = q.text"><Icon :name="q.icon" :size="13" />{{ q.label }}</button>
              </div>
              <div class="ai-composer">
                <textarea v-model="reply" rows="2" maxlength="2000" placeholder="输入回复内容，发送后同步展示在用户端「我的工单」中…" aria-label="客服回复" @keydown.ctrl.enter.prevent="sendReply"></textarea>
                <div class="ai-composer__foot">
                  <span class="ai-composer__hint"><Icon name="info" :size="13" />以管理员身份回复 · Ctrl + Enter 发送 · 1-2000 字</span>
                  <div class="flex items-center gap-8">
                    <button class="btn btn-ghost btn-sm" type="button" :disabled="sending || closing" @click="closeOpen = true"><Icon name="lock" :size="14" />关闭工单</button>
                    <button class="ai-composer__send" type="button" aria-label="发送回复" :disabled="sending || !reply.trim()" @click="sendReply">
                      <Icon :name="sending ? 'loader' : 'send'" :size="17" :cls="sending ? 'spin' : ''" />
                    </button>
                  </div>
                </div>
              </div>
            </template>
          </div>
        </div>
      </div>
    </div>

    <Modal :open="closeOpen" title="关闭工单" :sub="ticket ? ticket.ticketNo + ' · ' + ticket.subject : ''" @close="closeOpen = false">
      <p class="text-sm" style="line-height:1.8">关闭后工单状态变为「已关闭」，用户端与客服端都无法继续留言；该操作不可撤销。若只是等待用户确认，建议保持工单打开。</p>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="closeOpen = false">取消</button>
        <button class="btn btn-danger" type="button" :disabled="closing" @click="confirmClose"><Icon v-if="closing" name="loader" :size="16" cls="spin" />确认关闭</button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const STATUS_FILTERS = [
  { key: '', label: '全部', countKey: 'ALL' },
  { key: 'OPEN', label: '待处理', countKey: 'OPEN' },
  { key: 'PROCESSING', label: '处理中', countKey: 'PROCESSING' },
  { key: 'WAITING_USER', label: '待用户确认', countKey: 'WAITING_USER' },
  { key: 'CLOSED', label: '已关闭', countKey: 'CLOSED' }
]
const QUICK_REPLIES = [
  { label: '已收到，正在核实', icon: 'chat', text: '您好，已收到您的反馈，我们正在为您核实，请稍候。' },
  { label: '已登记处理', icon: 'ticket', text: '您好，您的问题已登记处理，处理进度会同步更新在本工单中，请耐心等待。' },
  { label: '处理完成引导', icon: 'check-circle', text: '感谢您的耐心等待，您的问题已处理完成。如后续还有疑问，欢迎随时联系我们。' }
]
const ticketStatusLabel = s => ({ OPEN: '待处理', PROCESSING: '处理中', WAITING_USER: '待用户确认', CLOSED: '已关闭' }[s] || statusLabel(s))
const statusBadge = s => ({ OPEN: 'badge--yellow', PROCESSING: 'badge--sky', WAITING_USER: 'badge--brand', CLOSED: 'badge--gray' }[s] || 'badge--gray')
const categoryLabel = c => statusLabel(c)

const filters = reactive({ status: '', category: '', source: '', keyword: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const loading = ref(false)
const error = ref('')
const counts = reactive({ ALL: null, OPEN: null, PROCESSING: null, WAITING_USER: null, CLOSED: null })

const selectedId = ref(null)
const detail = ref(null)
const loadingDetail = ref(false)
const reply = ref('')
const sending = ref(false)
const closeOpen = ref(false)
const closing = ref(false)
const threadBody = ref(null)

const ticket = computed(() => detail.value?.ticket || null)
const userDisplay = computed(() => {
  const d = detail.value
  if (!d) return ''
  return d.user?.nickname || d.user?.username || `用户 #${d.ticket.userId}`
})
const userInitial = computed(() => (userDisplay.value || '用').slice(0, 1))

const threadItems = computed(() => {
  const d = detail.value
  if (!d) return []
  const items = []
  const uname = userDisplay.value
  if (d.ticket.description) {
    items.push({
      key: 'desc', from: 'USER', roleLabel: '用户', name: uname, avatar: (uname || '用').slice(0, 1), isDesc: true,
      content: d.ticket.description, createdAt: d.ticket.createdAt
    })
  }
  for (const m of d.messages || []) {
    const isUser = m.senderType === 'USER'
    items.push({
      key: 'm' + m.id, from: isUser ? 'USER' : 'ADMIN', roleLabel: isUser ? '用户' : '客服', isDesc: false,
      name: isUser ? uname : `客服（管理员 #${m.senderId}）`, avatar: isUser ? (uname || '用').slice(0, 1) : '客',
      content: m.content, createdAt: m.createdAt
    })
  }
  return items
})

function listParams() {
  const params = { page: page.value, size }
  if (filters.status) params.status = filters.status
  if (filters.category) params.category = filters.category
  if (filters.source) params.source = filters.source
  if (filters.keyword) params.keyword = filters.keyword
  return params
}

async function fetchList() {
  const data = await http.get('/admin/tickets', { params: listParams() })
  list.value = data.list || []
  total.value = data.total || 0
}

async function loadCounts() {
  try {
    const keys = ['OPEN', 'PROCESSING', 'WAITING_USER', 'CLOSED']
    const [all, ...rest] = await Promise.all([
      http.get('/admin/tickets', { params: { page: 1, size: 1 } }),
      ...keys.map(s => http.get('/admin/tickets', { params: { status: s, page: 1, size: 1 } }))
    ])
    counts.ALL = all.total || 0
    keys.forEach((s, i) => { counts[s] = rest[i].total || 0 })
  } catch (e) { /* 计数失败不阻断列表 */ }
}

function scrollThread() {
  const el = threadBody.value
  if (el) el.scrollTop = el.scrollHeight
}

async function refreshQuietly() {
  try { await Promise.all([fetchList(), loadCounts()]) } catch (e) { /* 静默刷新失败忽略 */ }
}

async function openTicket(id) {
  selectedId.value = id
  reply.value = ''
  loadingDetail.value = true
  try {
    const d = await http.get(`/admin/tickets/${id}`)
    if (selectedId.value !== id) return
    detail.value = d
    await nextTick()
    scrollThread()
  } catch (e) {
    if (selectedId.value === id) { detail.value = null; toastError(e, '工单详情加载失败') }
  } finally {
    if (selectedId.value === id) loadingDetail.value = false
  }
  if (selectedId.value === id) refreshQuietly()
}

async function loadPage() {
  error.value = ''
  loading.value = true
  try {
    await fetchList()
    const exists = selectedId.value && list.value.some(t => t.id === selectedId.value)
    if (!exists) {
      const first = list.value[0]
      selectedId.value = null
      detail.value = null
      loading.value = false
      if (first) await openTicket(first.id)
    }
  } catch (e) { error.value = e.message || '工单列表加载失败' } finally { loading.value = false }
}

function onSelect(id) {
  if (id === selectedId.value && detail.value) return
  openTicket(id)
}
function setStatus(key) {
  if (filters.status === key) return
  filters.status = key
  search()
}
function search() { page.value = 1; loadPage() }
function resetFilters() {
  Object.assign(filters, { status: '', category: '', source: '', keyword: '' })
  page.value = 1
  loadPage()
}

async function sendReply() {
  const t = ticket.value
  if (!t) return
  const text = reply.value.trim()
  if (!text) { toast('请输入回复内容', 'warn'); return }
  if (text.length > 2000) { toast('回复内容不能超过 2000 字', 'warn'); return }
  sending.value = true
  try {
    const res = await http.post(`/admin/tickets/${t.id}/messages`, { content: text })
    reply.value = ''
    toast(res.status === 'WAITING_USER' ? '回复已发送，工单状态更新为「待用户确认」' : '回复已发送', 'success')
    await openTicket(t.id)
  } catch (e) { toastError(e, '回复发送失败') } finally { sending.value = false }
}

async function confirmClose() {
  const t = ticket.value
  if (!t) return
  closing.value = true
  try {
    await http.post(`/admin/tickets/${t.id}/close`)
    closeOpen.value = false
    toast('工单已关闭，双方均无法继续留言', 'success')
    await openTicket(t.id)
  } catch (e) { closeOpen.value = false; toastError(e, '关闭工单失败') } finally { closing.value = false }
}

onMounted(() => {
  loadCounts()
  loadPage()
})
</script>
