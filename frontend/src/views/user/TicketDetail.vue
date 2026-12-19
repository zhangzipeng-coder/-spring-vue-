<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/account/tickets">我的工单</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">工单详情</span></nav>
    <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:60%"></div></div>
    <div v-else-if="error || !ticket" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error || '工单不存在或无权访问' }}</div><RouterLink class="link-btn" to="/account/tickets">返回工单列表</RouterLink></div>
    <template v-else>
      <div class="card card-pad mb-16">
        <div class="flex items-center justify-between gap-12 flex-wrap">
          <div>
            <div class="flex items-center gap-8 flex-wrap">
              <span class="badge" :class="statusClass(ticket.status)"><span class="dot"></span>{{ statusLabel(ticket.status) }}</span>
              <span class="badge badge--outline badge--sm">{{ ticket.source === 'AI' ? 'AI 会话转入' : '手动创建' }}</span>
              <span class="text-xs text-muted">{{ categoryLabel(ticket.category) }} · {{ ticket.ticketNo }}</span>
            </div>
            <h1 style="font-size:21px;margin-top:10px">{{ ticket.subject }}</h1>
            <div class="text-xs text-muted mt-8">创建于 {{ fmtDate(ticket.createdAt) }}<template v-if="ticket.closedAt"> · 关闭于 {{ fmtDate(ticket.closedAt) }}</template></div>
          </div>
          <div class="flex gap-8">
            <RouterLink class="btn btn-outline btn-sm" to="/account/tickets"><Icon name="arrow-left" :size="15" />返回列表</RouterLink>
            <button v-if="ticket.status !== 'CLOSED'" class="btn btn-danger-soft btn-sm" type="button" @click="closeOpen = true"><Icon name="x-circle" :size="15" />关闭工单</button>
          </div>
        </div>
        <div v-if="ticket.status === 'CLOSED'" class="alert alert--info mt-12" style="padding:10px 12px;font-size:12.5px"><Icon name="info" :size="16" /><div>工单已关闭，不可再留言或重新打开。</div></div>
        <div v-else class="alert alert--brand mt-12" style="padding:10px 12px;font-size:12.5px"><Icon name="clock" :size="16" /><div>人工留言为异步处理，将在工作时间内回复，非实时在线。管理员回复后你会在此页面看到回复内容。</div></div>
      </div>

      <div class="two-col" style="grid-template-columns:minmax(0,1fr) 300px">
        <div class="card" style="display:flex;flex-direction:column;min-height:460px">
          <div class="panel__head"><h3><Icon name="message-square" :size="17" /> 对话记录</h3><span class="text-xs text-muted">{{ 1 + messages.length }} 条消息</span></div>
          <div style="flex:1;overflow-y:auto;padding:18px;display:flex;flex-direction:column;gap:14px;max-height:520px;background:var(--surface-soft)">
            <div class="flex gap-8 items-start" style="justify-content:flex-end">
              <div style="max-width:80%"><div class="ai-bubble-user">{{ ticket.description }}</div><div class="text-xs text-muted text-right mt-8" style="margin-top:5px">我 · {{ fmtDate(ticket.createdAt) }}</div></div>
              <span class="avatar avatar--brand avatar--sm">我</span>
            </div>
            <div v-for="m in messages" :key="m.id" class="flex gap-8 items-start" :style="{ flexDirection: m.senderType === 'USER' ? 'row-reverse' : 'row' }">
              <span class="avatar avatar--sm" :class="m.senderType === 'USER' ? 'avatar--brand' : 'avatar--sky'">{{ m.senderType === 'USER' ? '我' : '客' }}</span>
              <div style="max-width:80%">
                <div v-if="m.senderType === 'USER'" class="ai-bubble-user">{{ m.content }}</div>
                <div v-else class="ai-bubble-ai">{{ m.content }}</div>
                <div class="text-xs text-muted" :style="{ textAlign: m.senderType === 'USER' ? 'right' : 'left', marginTop: '5px' }">{{ m.senderType === 'USER' ? '我' : '人工客服' }} · {{ fmtDate(m.createdAt) }}</div>
              </div>
            </div>
          </div>
          <div style="padding:14px 16px;border-top:1px solid var(--line-soft);background:#fff">
            <textarea v-model="reply" class="textarea" maxlength="2000" rows="3" :disabled="ticket.status === 'CLOSED'" :placeholder="ticket.status === 'CLOSED' ? '工单已关闭，无法继续留言' : '补充说明或回复客服（1-2000 字）'"></textarea>
            <div class="flex items-center justify-between gap-8 mt-8">
              <span class="hint">{{ reply.length }}/2000</span>
              <button class="btn btn-primary btn-sm" type="button" :disabled="ticket.status === 'CLOSED' || sending || !reply.trim()" @click="sendReply"><Icon v-if="sending" name="loader" :size="15" cls="spin" /><Icon v-else name="send" :size="15" />发送留言</button>
            </div>
          </div>
        </div>
        <aside>
          <div class="card card-pad mb-16">
            <h3 style="font-size:15px" class="mb-12">工单信息</h3>
            <div class="kv" style="grid-template-columns:78px minmax(0,1fr)">
              <span class="text-muted">工单号</span><span style="font-family:var(--font-mono);font-size:12px">{{ ticket.ticketNo }}</span>
              <span class="text-muted">状态</span><span>{{ statusLabel(ticket.status) }}</span>
              <span class="text-muted">类型</span><span>{{ categoryLabel(ticket.category) }}</span>
              <span class="text-muted">来源</span><span>{{ ticket.source === 'AI' ? 'AI 会话转入' : '手动创建' }}</span>
              <span class="text-muted">最近留言</span><span>{{ fmtDate(ticket.lastMessageAt) }}</span>
            </div>
          </div>
          <div v-if="ticket.contextSnapshot" class="card card-pad">
            <h3 style="font-size:15px" class="mb-12"><Icon name="bot" :size="16" style="vertical-align:-3px" /> AI 场景快照</h3>
            <div class="code-block" style="max-height:260px;overflow-y:auto;font-family:var(--font-sans);font-size:12.5px;white-space:pre-wrap">{{ ticket.contextSnapshot }}</div>
            <div class="hint mt-8">仅包含最近几条可见对话，已排除失败与被替代的回答。</div>
          </div>
        </aside>
      </div>

      <Modal :open="closeOpen" title="关闭工单" @close="closeOpen = false">
        <p class="text-sm" style="line-height:1.8">关闭后工单将进入终态，你和管理员都不能再继续留言或重新打开。确认问题已解决或需要撤销该工单吗？</p>
        <template #foot><button class="btn btn-ghost" type="button" @click="closeOpen = false">暂不关闭</button><button class="btn btn-danger" type="button" :disabled="closing" @click="closeTicket">确认关闭</button></template>
      </Modal>
    </template>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '../../components/Icon.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const route = useRoute()
const ticket = ref(null)
const messages = ref([])
const loading = ref(true)
const error = ref('')
const reply = ref('')
const sending = ref(false)
const closeOpen = ref(false)
const closing = ref(false)
const statusClass = s => ({ OPEN: 'badge--yellow', PROCESSING: 'badge--sky', WAITING_USER: 'badge--brand', CLOSED: 'badge--gray' }[s] || '')
const categoryLabel = c => ({ PRODUCT: '商品咨询', ORDER: '订单问题', ACCOUNT: '账户问题', COMPLAINT: '投诉建议', OTHER: '其他' }[c] || c)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await http.get('/tickets/' + route.params.id)
    ticket.value = data.ticket
    messages.value = data.messages || []
  } catch (e) { error.value = e.message || '工单加载失败'; ticket.value = null } finally { loading.value = false }
}
async function sendReply() {
  const content = reply.value.trim()
  if (!content) return
  sending.value = true
  try {
    const res = await http.post(`/tickets/${route.params.id}/messages`, { content })
    messages.value.push(res.message)
    ticket.value.status = res.status
    ticket.value.lastMessageAt = res.message.createdAt
    reply.value = ''
    toast('留言已发送', 'success')
  } catch (e) { toastError(e) } finally { sending.value = false }
}
async function closeTicket() {
  closing.value = true
  try {
    await http.post(`/tickets/${route.params.id}/close`)
    closeOpen.value = false
    toast('工单已关闭', 'success')
    await load()
  } catch (e) { toastError(e) } finally { closing.value = false }
}
onMounted(load)
</script>
