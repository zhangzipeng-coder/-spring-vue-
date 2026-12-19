<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">我的工单</span></nav>
    <div class="page-title-row">
      <div><h1>我的工单</h1><div class="sub">AI 无法解决的问题可以提交人工留言；人工将在工作时间内处理，非实时在线</div></div>
      <button class="btn btn-primary btn-sm" type="button" @click="openCreate()"><Icon name="plus" :size="15" />新建工单</button>
    </div>
    <div style="display:grid;grid-template-columns:220px minmax(0,1fr);gap:20px;align-items:start">
      <AccountNav />
      <div>
        <div class="card mb-16"><div class="panel__body" style="padding:0 18px"><div class="tabs" style="border-bottom:0">
          <button v-for="t in tabs" :key="t.value" class="tab" :class="{ 'is-active': tab === t.value }" type="button" @click="switchTab(t.value)">{{ t.label }}</button>
        </div></div></div>
        <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:60%"></div></div>
        <div v-else-if="error" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
        <EmptyState v-else-if="!tickets.length" icon="ticket" :title="tab === 'ALL' ? '还没有工单记录' : '该状态下暂无工单'" desc="如果 AI 客服未能解决你的问题，可以新建工单留下问题，人工会在工作时间回复。">
          <button class="btn btn-primary btn-sm mt-8" type="button" @click="openCreate()">新建工单</button>
        </EmptyState>
        <template v-else>
          <div v-for="t in tickets" :key="t.id" class="card card-pad-sm mb-12" style="cursor:pointer" @click="router.push('/account/tickets/' + t.id)">
            <div class="flex items-center justify-between gap-12 flex-wrap">
              <div class="flex items-center gap-8 flex-wrap">
                <span class="badge" :class="statusClass(t.status)"><span class="dot"></span>{{ statusLabel(t.status) }}</span>
                <span class="badge badge--outline badge--sm">{{ sourceLabel(t.source) }}</span>
                <span class="text-xs text-muted">{{ categoryLabel(t.category) }}</span>
                <span v-if="t.unreadCount > 0" class="count-badge">{{ t.unreadCount }} 条新回复</span>
              </div>
              <span class="text-xs text-muted" style="font-family:var(--font-mono)">{{ t.ticketNo }}</span>
            </div>
            <div class="fw-600 mt-8" style="font-size:15px">{{ t.subject }}</div>
            <div class="flex items-center justify-between gap-12 mt-8 flex-wrap">
              <span class="text-xs text-muted">最近更新：{{ fmtDate(t.updatedAt) }}<template v-if="t.lastMessageAt"> · 最近留言：{{ fmtDate(t.lastMessageAt) }}</template></span>
              <span class="link-btn">查看详情<Icon name="chevron-right" :size="14" /></span>
            </div>
          </div>
          <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />
        </template>
      </div>
    </div>

    <Modal :open="createOpen" title="新建工单" sub="人工留言为异步处理，将在工作时间内回复" @close="createOpen = false">
      <div v-if="form.sessionId" class="alert alert--brand mb-12" style="padding:9px 11px;font-size:12.5px"><Icon name="bot" :size="16" /><div>来自 AI 会话 #{{ form.sessionId }}，提交后系统会自动附带最近几条对话作为场景快照。</div></div>
      <div class="form-grid">
        <div class="field"><label class="label">工单类型</label>
          <select v-model="form.category" class="select">
            <option value="PRODUCT">商品咨询</option><option value="ORDER">订单问题</option><option value="ACCOUNT">账户问题</option><option value="COMPLAINT">投诉建议</option><option value="OTHER">其他</option>
          </select>
        </div>
        <div class="field"><label class="label">主题（2-100 字）</label><input v-model.trim="form.subject" class="input" maxlength="100" placeholder="一句话概括你的问题" /></div>
        <div class="field span-2"><label class="label">问题描述（5-2000 字）</label><textarea v-model="form.description" class="textarea" maxlength="2000" style="min-height:120px" placeholder="请描述你遇到的问题、相关订单或商品信息，不要填写密码、验证码或银行卡号。"></textarea><div class="hint">{{ form.description.length }}/2000</div></div>
      </div>
      <div v-if="createError" class="alert alert--danger mt-12" style="padding:9px 11px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>{{ createError }}</div></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="createOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="creating" @click="submitCreate"><Icon v-if="creating" name="loader" :size="16" cls="spin" />提交工单</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import AccountNav from '../../components/AccountNav.vue'
import EmptyState from '../../components/EmptyState.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const router = useRouter()
const tabs = [{ value: 'ALL', label: '全部' }, { value: 'OPEN', label: '待处理' }, { value: 'PROCESSING', label: '处理中' }, { value: 'WAITING_USER', label: '待我确认' }, { value: 'CLOSED', label: '已关闭' }]
const tab = ref('ALL')
const tickets = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const loading = ref(true)
const error = ref('')
const createOpen = ref(false)
const creating = ref(false)
const createError = ref('')
const form = reactive({ category: 'OTHER', subject: '', description: '', sessionId: null })

const statusClass = s => ({ OPEN: 'badge--yellow', PROCESSING: 'badge--sky', WAITING_USER: 'badge--brand', CLOSED: 'badge--gray' }[s] || '')
const sourceLabel = s => s === 'AI' ? 'AI 会话转入' : '手动创建'
const categoryLabel = c => ({ PRODUCT: '商品咨询', ORDER: '订单问题', ACCOUNT: '账户问题', COMPLAINT: '投诉建议', OTHER: '其他' }[c] || c)

function switchTab(v) { tab.value = v; page.value = 1; load() }
async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = { page: page.value, size }
    if (tab.value !== 'ALL') params.status = tab.value
    const data = await http.get('/tickets', { params })
    tickets.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '工单加载失败' } finally { loading.value = false }
}
function openCreate(prefill) {
  Object.assign(form, { category: prefill?.category || 'OTHER', subject: prefill?.subject || '', description: prefill?.description || '', sessionId: prefill?.sessionId || null })
  createError.value = ''
  createOpen.value = true
}
async function submitCreate() {
  if (form.subject.length < 2 || form.subject.length > 100) { createError.value = '主题长度需为 2-100 字'; return }
  if (form.description.trim().length < 5 || form.description.trim().length > 2000) { createError.value = '问题描述长度需为 5-2000 字'; return }
  creating.value = true
  createError.value = ''
  try {
    const body = { category: form.category, subject: form.subject, description: form.description.trim() }
    if (form.sessionId) body.sessionId = form.sessionId
    const res = await http.post('/tickets', body)
    createOpen.value = false
    toast('工单已提交，人工将在工作时间内回复', 'success')
    router.push('/account/tickets/' + res.id)
  } catch (e) { createError.value = e.message || '工单提交失败' } finally { creating.value = false }
}
onMounted(async () => {
  let prefill = null
  try {
    const raw = sessionStorage.getItem('sg_ticket_prefill')
    if (raw) { prefill = JSON.parse(raw); sessionStorage.removeItem('sg_ticket_prefill') }
  } catch (e) { prefill = null }
  await load()
  if (prefill) openCreate(prefill)
})
</script>
