<template>
  <div class="ai-workspace">
    <aside class="ai-side">
      <div class="ai-side__head">
        <RouterLink class="brand brand--sm" to="/" style="padding:2px 2px 4px">
          <span class="brand__mark"><Icon name="sparkles" :size="17" /></span>
          <div class="brand__text"><div class="brand__name">拾光 AI 客服</div><div class="brand__sub">SHIGUANG ASSISTANT</div></div>
        </RouterLink>
        <button class="btn btn-primary btn-block" type="button" :disabled="streaming" @click="newChat"><Icon name="plus" :size="17" />新建对话</button>
        <div class="flex items-center justify-between"><span class="text-xs text-muted fw-600" style="letter-spacing:.06em">最近会话</span><span class="text-xs text-muted">{{ sessions.length }} 个</span></div>
      </div>
      <div class="ai-side__list">
        <div v-if="sessionsLoading" class="text-xs text-muted" style="padding:12px">加载会话中…</div>
        <div v-else-if="!sessions.length" class="text-xs text-muted" style="padding:12px;line-height:1.7">还没有会话，点击“新建对话”或在右侧直接输入问题开始。</div>
        <button v-for="s in sessions" :key="s.id" type="button" class="ai-session-item" :class="{ 'is-active': s.id === currentSessionId }" @click="selectSession(s.id)">
          <div class="flex items-center justify-between gap-8">
            <span class="ai-session-item__title flex-1">{{ s.title }}</span>
            <span class="icon-btn" style="width:24px;height:24px;border-radius:8px;flex:none" role="button" tabindex="0" title="删除会话" @click.stop="askDelete(s)"><Icon name="trash" :size="13" /></span>
          </div>
          <div class="ai-session-item__meta"><span>{{ s.messageCount || 0 }} 条消息</span><span>{{ fmtDate(s.lastMessageAt || s.createdAt) }}</span></div>
        </button>
      </div>
      <div class="ai-side__foot">
        <div class="ai-side__tip text-xs text-muted" style="line-height:1.7;margin-bottom:8px">AI 会查询知识库与实时数据，但不会直接修改订单、地址或创建工单。</div>
        <RouterLink class="btn btn-outline btn-sm btn-block" to="/"><Icon name="arrow-left" :size="15" />返回商城</RouterLink>
      </div>
    </aside>

    <section class="ai-main">
      <header class="ai-topbar">
        <div class="flex items-center gap-8" style="min-width:0">
          <div style="min-width:0">
            <div class="flex items-center gap-8">
              <h1 style="font-size:16px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:340px">{{ currentTitle }}</h1>
              <button v-if="currentSessionId" class="icon-btn" style="width:28px;height:28px;border-radius:9px" type="button" title="重命名会话" @click="openRename"><Icon name="edit" :size="14" /></button>
            </div>
            <div class="text-xs text-muted" style="margin-top:1px">知识库检索 · 6 个受控工具 · 流式输出 · 会话摘要</div>
          </div>
        </div>
        <div class="ai-topbar__actions flex items-center gap-8">
          <span class="tag tag--brand" style="height:28px"><Icon name="sparkles" :size="13" />AI 导购与咨询</span>
          <button class="btn btn-soft btn-sm" type="button" @click="transferManual"><Icon name="headset" :size="15" />转人工（留言）</button>
        </div>
      </header>

      <div v-if="aiUnavailable" class="ai-disclaimer" style="padding:10px 20px 0">
        <div class="alert alert--warn" style="padding:10px 13px;font-size:12.5px"><Icon name="alert-triangle" :size="17" /><div class="flex-1"><b>AI 客服尚未配置</b>（服务端未设置 <code>SILICONFLOW_API_KEY</code>）。你仍可以浏览商品、查看订单，或点击右上角“转人工（留言）”提交工单。</div></div>
      </div>

      <div ref="messagesRef" class="ai-messages">
        <div v-if="msgLoading" class="flex flex-col gap-12"><div class="skeleton skeleton--text" style="width:40%"></div><div class="skeleton skeleton--text" style="width:70%"></div><div class="skeleton skeleton--text" style="width:55%"></div></div>
        <div v-if="!msgLoading && hasMore && messages.length && !streaming" class="text-center"><button class="btn btn-outline btn-sm" type="button" @click="loadEarlier"><Icon name="chevron-up" :size="14" />加载更早消息</button></div>
        <div v-if="!msgLoading && !messages.length && !streaming" class="ai-empty">
          <span class="home-ai-card__icon" style="width:58px;height:58px;border-radius:18px"><Icon name="bot" :size="28" /></span>
          <h2>你好，我是拾光优选 AI 客服</h2>
          <p>我会查知识、会查实时数据、不会乱办事。平台规则与商品静态说明来自知识库并标注引用；价格、库存、订单与物流只通过受控工具实时查询；取消订单、修改地址等操作请前往对应页面或提交人工工单。</p>
          <div class="ai-suggest" style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;max-width:660px;width:100%;margin-top:8px">
            <button v-for="q in suggestions" :key="q" type="button" class="card card-hover" style="text-align:left;padding:11px 13px;font-size:13px;color:var(--ink-700);display:flex;align-items:center;gap:8px" @click="sendSuggestion(q)">
              <Icon name="message-square" :size="15" style="color:var(--brand-600);flex:none" /><span>{{ q }}</span>
            </button>
          </div>
          <div class="flex gap-8 flex-wrap mt-8" style="justify-content:center">
            <span class="tag tag--brand"><Icon name="book" :size="13" />知识库问答带引用</span>
            <span class="tag tag--sky"><Icon name="activity" :size="13" />实时库存与订单工具</span>
            <span class="tag"><Icon name="ticket" :size="13" />工单草稿需确认提交</span>
            <span class="tag"><Icon name="shield" :size="13" />PII 自动脱敏</span>
          </div>
        </div>

        <template v-for="m in messages" :key="m.id">
          <div v-if="m.role === 'USER'" class="ai-msg-row is-user">
            <div class="ai-msg-content">
              <div class="ai-bubble-user">{{ m.content }}</div>
              <div class="text-xs text-muted">{{ fmtDate(m.createdAt) }}</div>
            </div>
            <span class="avatar avatar--user avatar--sm" style="margin-top:2px">我</span>
          </div>
          <div v-else class="ai-msg-row">
            <span class="ai-avatar"><Icon name="bot" :size="18" /></span>
            <div class="ai-msg-content flex-1" style="max-width:calc(100% - 44px)">
              <div class="ai-msg__meta flex items-center gap-8 flex-wrap">
                <b class="text-sm">拾光 AI 客服</b>
                <span v-if="m.answerMode" class="tag tag--brand" style="height:22px;font-size:11px">{{ modeLabel(m.answerMode) }}</span>
                <span v-if="m.status === 'STOPPED'" class="badge badge--gray badge--sm">已停止生成</span>
                <span v-if="m.status === 'FAILED'" class="badge badge--rose badge--sm">生成失败</span>
                <span v-if="m.model" class="text-xs text-muted">{{ m.model }}</span>
                <span v-if="m.latencyMs" class="text-xs text-muted">· {{ fmtLatency(m.latencyMs) }}</span>
              </div>

              <div v-if="m.toolSteps && m.toolSteps.length" class="ai-tools" style="margin-top:2px">
                <div v-for="(s, si) in m.toolSteps" :key="si" class="ai-trace-step" :class="{ 'is-done': s.status === 'DONE', 'is-failed': s.status === 'FAILED' }">
                  <Icon v-if="s.status === 'RUNNING'" name="loader" :size="14" cls="spin" />
                  <Icon v-else-if="s.status === 'DONE'" name="check-circle" :size="14" style="color:var(--green-500)" />
                  <Icon v-else name="x-circle" :size="14" style="color:var(--rose-500)" />
                  <span>{{ s.label }}</span>
                  <span v-if="s.round" class="text-xs text-muted">第 {{ s.round }} 轮</span>
                </div>
              </div>

              <div class="ai-bubble-ai">
                <div v-if="m.content" class="markdown-body" v-html="renderMarkdown(m.content, m)" @click="onAnswerClick($event, m)"></div>
                <div v-else-if="m.streaming" class="text-sm text-muted" style="display:flex;align-items:center;gap:8px"><Icon name="loader" :size="15" cls="spin" />正在思考并组织回答…</div>
                <span v-if="m.streaming && m.content" class="stream-cursor"></span>
                <AiProducts v-if="m.products && m.products.length" :items="m.products" />
              </div>

              <div v-if="m.citations && m.citations.length" class="ai-cites-row flex gap-8 flex-wrap items-center" style="margin-top:2px">
                <span class="text-xs text-muted">参考来源：</span>
                <button v-for="c in m.citations" :key="c.index" type="button" class="ai-cite-chip tag tag--sky" style="cursor:pointer;gap:5px" @click="citationModal = c"><b>[{{ c.index }}]</b> {{ c.title }}</button>
              </div>

              <template v-if="m.warnings && m.warnings.length">
                <div v-for="w in m.warnings" :key="w" class="alert alert--warn" style="padding:8px 11px;font-size:12px;margin-top:2px"><Icon name="alert-triangle" :size="15" /><div>{{ warningLabel(w) }}</div></div>
              </template>

              <div v-if="m.ticketDraft && !m.ticketDraft.dismissed" class="ai-draft-card" style="margin-top:4px">
                <div v-if="m.ticketDraft.submitted" class="flex items-center justify-between gap-8 flex-wrap">
                  <div class="flex items-center gap-8"><Icon name="check-circle" :size="18" style="color:var(--green-500)" /><b class="text-sm">工单已提交：{{ m.ticketDraft.ticketNo }}</b></div>
                  <button class="btn btn-outline btn-sm" type="button" @click="router.push('/account/tickets/' + m.ticketDraft.ticketId)">查看工单<Icon name="arrow-right" :size="14" /></button>
                </div>
                <template v-else>
                  <div class="flex items-center justify-between gap-8 flex-wrap">
                    <b class="text-sm"><Icon name="ticket" :size="16" style="vertical-align:-3px" /> 人工工单草稿（需你确认后才会提交）</b>
                    <span class="text-xs text-muted">人工留言将在工作时间内处理，非实时在线</span>
                  </div>
                  <div class="form-grid mt-8">
                    <div class="field"><label class="label">工单类型</label>
                      <select v-model="m.ticketDraft.category" class="select select--sm" :disabled="m.ticketDraft.submitting">
                        <option value="PRODUCT">商品咨询</option><option value="ORDER">订单问题</option><option value="ACCOUNT">账户问题</option><option value="COMPLAINT">投诉建议</option><option value="OTHER">其他</option>
                      </select>
                    </div>
                    <div class="field"><label class="label">主题（2-100 字）</label><input v-model="m.ticketDraft.subject" class="input input--sm" maxlength="100" :disabled="m.ticketDraft.submitting" /></div>
                    <div class="field span-2"><label class="label">问题描述（5-2000 字，可编辑）</label><textarea v-model="m.ticketDraft.description" class="textarea textarea--sm" maxlength="2000" :disabled="m.ticketDraft.submitting"></textarea></div>
                  </div>
                  <div class="flex gap-8 mt-12 flex-wrap">
                    <button class="btn btn-primary btn-sm" type="button" :disabled="m.ticketDraft.submitting" @click="confirmTicketDraft(m)"><Icon v-if="m.ticketDraft.submitting" name="loader" :size="15" cls="spin" /><Icon v-else name="check" :size="15" />确认提交工单</button>
                    <button class="btn btn-ghost btn-sm" type="button" :disabled="m.ticketDraft.submitting" @click="m.ticketDraft.dismissed = true">暂不需要</button>
                    <span class="text-xs text-muted" style="align-self:center">只有点击确认后才会调用工单接口创建工单</span>
                  </div>
                </template>
              </div>

              <div v-if="m.status === 'FAILED'" class="ai-error-box alert alert--danger" style="padding:10px 12px;font-size:12.5px;margin-top:2px">
                <Icon name="alert-triangle" :size="16" />
                <div class="flex-1"><b>{{ m.errorMessage || '回答生成失败，请稍后重试' }}</b><span v-if="m.errorCode">（{{ m.errorCode }}）</span><div class="mt-8" v-if="m.errorCode === 'AI_UPSTREAM_AUTH'">上游鉴权失败属于服务端配置问题，请联系管理员检查 API 密钥。</div><div class="mt-8" v-else>可以点击下方“重新生成”重试，或点击右上角“转人工（留言）”。</div></div>
              </div>

              <div v-if="!m.streaming && m.status !== 'STREAMING'" class="ai-actions-row">
                <button v-if="m.content" class="link-btn muted-link" type="button" @click="copyAnswer(m)"><Icon name="copy" :size="14" />复制</button>
                <button v-if="m.status === 'COMPLETED' || m.status === 'STOPPED'" class="link-btn" :style="{ color: m.feedback === 'UP' ? 'var(--green-600)' : '' }" type="button" @click="quickFeedback(m, 'UP')"><Icon name="thumbs-up" :size="14" />{{ m.feedback === 'UP' ? '已赞' : '赞' }}</button>
                <button v-if="m.status === 'COMPLETED' || m.status === 'STOPPED'" class="link-btn" :style="{ color: m.feedback === 'DOWN' ? 'var(--rose-600)' : '' }" type="button" @click="quickFeedback(m, 'DOWN')"><Icon name="thumbs-down" :size="14" />{{ m.feedback === 'DOWN' ? '已踩' : '踩' }}</button>
                <button v-if="m.id === lastAssistantId && ['COMPLETED', 'STOPPED', 'FAILED'].includes(m.status)" class="link-btn muted-link" type="button" :disabled="streaming" @click="regenerate(m)"><Icon name="refresh" :size="14" />重新生成</button>
                <span v-if="m.feedbackReason && m.feedback === 'DOWN'" class="text-xs text-muted">反馈原因：{{ m.feedbackReason }}</span>
              </div>
            </div>
          </div>
        </template>

        <div v-if="streaming && !hasStreamingAssistant && pendingBubbleText" class="ai-msg-row is-user">
          <div class="ai-msg-content"><div class="ai-bubble-user">{{ pendingBubbleText }}</div></div><span class="avatar avatar--user avatar--sm" style="margin-top:2px">我</span>
        </div>
        <div v-if="streaming && !hasStreamingAssistant" class="ai-msg-row">
          <span class="ai-avatar"><Icon name="bot" :size="18" /></span>
          <div class="ai-msg-content"><div class="ai-bubble-ai text-sm text-muted" style="display:flex;align-items:center;gap:8px"><Icon name="loader" :size="15" cls="spin" />正在连接 AI 客服…</div></div>
        </div>
      </div>

      <div class="ai-composer">
        <div v-if="messages.length && !streaming" class="ai-suggest-row">
          <button v-for="q in quickFollowups" :key="q" type="button" class="pill" style="height:30px;font-size:12px" @click="sendSuggestion(q)">{{ q }}</button>
        </div>
        <div class="ai-input-row">
          <textarea ref="inputRef" v-model="input" class="textarea" rows="2" maxlength="2000" :disabled="streaming" :placeholder="streaming ? 'AI 正在生成回答，可点击右侧按钮停止生成…' : '输入你的问题，例如：配送需要多久？500 元以内送长辈送什么？'" @keydown="onKeydown" @input="autoGrow"></textarea>
          <button v-if="streaming" class="btn btn-danger" type="button" @click="stopStream"><Icon name="stop" :size="17" />停止生成</button>
          <button v-else class="btn btn-primary" type="button" :disabled="sending || !input.trim()" @click="send()"><Icon :name="sending ? 'loader' : 'send'" :size="17" :cls="sending ? 'spin' : ''" />发送</button>
        </div>
        <div class="flex items-center justify-between gap-8 flex-wrap mt-8 ai-composer__hint">
          <span class="hint">Enter 发送 · Shift+Enter 换行 · 单条 1-2000 字 · 每分钟最多 10 次、每天最多 100 次</span>
          <span class="hint">AI 回答仅供参考；价格、库存、订单状态只来自实时工具</span>
        </div>
      </div>
    </section>

    <Modal :open="!!citationModal" :title="citationModal ? '来源 [' + citationModal.index + '] ' + citationModal.title : ''" @close="citationModal = null">
      <template v-if="citationModal">
        <div class="text-xs text-muted mb-12">文档版本 #{{ citationModal.versionId }} · 分块 #{{ citationModal.chunkId }}</div>
        <div class="code-block" style="font-family:var(--font-sans);font-size:13px;white-space:pre-wrap;line-height:1.8">{{ citationModal.snippet }}</div>
        <div class="hint mt-12">摘要仅展示片段前 120 字；完整内容以已发布的知识库版本为准。</div>
      </template>
    </Modal>

    <Modal :open="renameOpen" title="重命名会话" @close="renameOpen = false">
      <div class="field"><label class="label">会话标题（1-60 字）</label><input v-model.trim="renameTitle" class="input" maxlength="60" placeholder="输入新的会话标题" @keyup.enter="saveRename" /><div class="hint">{{ renameTitle.length }}/60</div></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="renameOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="renameSaving" @click="saveRename"><Icon v-if="renameSaving" name="loader" :size="16" cls="spin" />保存</button></template>
    </Modal>

    <Modal :open="feedbackModal.open" title="提交点踩反馈" sub="你的反馈会进入 AI 质量案例，帮助我们改进知识库与回答" @close="feedbackModal.open = false">
      <div class="field"><label class="label">反馈原因（选填，0-300 字）</label><textarea v-model="feedbackModal.reason" class="textarea" maxlength="300" placeholder="例如：引用不准确、没有查到我的订单、回答太笼统…"></textarea><div class="hint">{{ feedbackModal.reason.length }}/300</div></div>
      <div class="flex gap-8 flex-wrap mt-8">
        <button v-for="r in ['回答不准确', '没有引用来源', '没有查到实时信息', '答非所问']" :key="r" type="button" class="pill" style="height:30px;font-size:12px" @click="feedbackModal.reason = r">{{ r }}</button>
      </div>
      <template #foot>
        <button v-if="feedbackModal.message?.feedback === 'DOWN'" class="btn btn-ghost" type="button" style="margin-right:auto" :disabled="feedbackSaving" @click="submitFeedbackModal('NONE')"><Icon name="rotate-ccw" :size="15" />撤销反馈</button>
        <button class="btn btn-ghost" type="button" @click="feedbackModal.open = false">取消</button>
        <button class="btn btn-primary" type="button" :disabled="feedbackSaving" @click="submitFeedbackModal('DOWN')"><Icon v-if="feedbackSaving" name="loader" :size="16" cls="spin" />提交反馈</button>
      </template>
    </Modal>

    <Modal :open="!!deleteTarget" title="删除会话" @close="deleteTarget = null">
      <p class="text-sm" style="line-height:1.8">确定删除会话「{{ deleteTarget?.title }}」吗？删除后用户端不再显示该会话与历史消息，已有工单不会受影响。</p>
      <template #foot><button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button><button class="btn btn-danger" type="button" :disabled="deleting" @click="confirmDelete"><Icon v-if="deleting" name="loader" :size="16" cls="spin" />删除会话</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import Modal from '../../components/Modal.vue'
import AiProducts from '../../components/AiProducts.vue'
import http from '../../api/http'
import { streamSse } from '../../api/sse'
import { fmtDate, fmtLatency, uuid } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const router = useRouter()
const sessions = ref([])
const sessionsLoading = ref(false)
const currentSessionId = ref(null)
const currentTitleFallback = ref('新对话')
const messages = ref([])
const msgLoading = ref(false)
const hasMore = ref(false)
const nextBeforeId = ref(null)
const input = ref('')
const inputRef = ref(null)
const messagesRef = ref(null)
const streaming = ref(false)
const sending = ref(false)
const pendingBubbleText = ref('')
const abortController = ref(null)
const aiUnavailable = ref(false)
const citationModal = ref(null)
const renameOpen = ref(false)
const renameTitle = ref('')
const renameSaving = ref(false)
const feedbackModal = reactive({ open: false, message: null, reason: '' })
const feedbackSaving = ref(false)
const deleteTarget = ref(null)
const deleting = ref(false)
const suggestions = ['配送需要多久？', '订单取消后怎么模拟退款？', '500 元以内送长辈送什么？', '轻量钛合金保温杯还有现货吗？', '查一下我最近的订单', '我想转人工处理问题']
const quickFollowups = ['那它多少钱？', '我的订单到哪了？', '如何评价商品？', '转人工（留言）']

const activeSession = computed(() => sessions.value.find(s => s.id === currentSessionId.value))
const currentTitle = computed(() => currentSessionId.value ? (activeSession.value?.title || currentTitleFallback.value) : '新对话')
const hasStreamingAssistant = computed(() => messages.value.some(m => m.role === 'ASSISTANT' && m.streaming))
const lastAssistantId = computed(() => {
  for (let i = messages.value.length - 1; i >= 0; i--) {
    const m = messages.value[i]
    if (m.role === 'ASSISTANT' && m.status !== 'SUPERSEDED') return m.id
  }
  return null
})

const modeLabel = m => ({ DIRECT: '直接回答', RAG: '知识库', TOOL: '实时工具', RAG_TOOL: '知识库 + 工具', FALLBACK: '兜底提示' }[m] || m)
const warningLabel = w => ({ NO_REALTIME_TOOL: '回答可能不包含实时信息，建议查看商品页或转人工核实。', TOOL_LIMIT_REACHED: '工具调用已达上限，已为你整理问题，可点击“转人工（留言）”。' }[w] || w)

function scrollBottom() { nextTick(() => { const el = messagesRef.value; if (el) el.scrollTop = el.scrollHeight }) }
function mapMessage(m) {
  return reactive({ ...m, citations: m.citations || [], products: m.products || [], toolSteps: m.toolSteps || [], warnings: m.warnings || [], ticketDraft: null, streaming: false, errorMessage: '' })
}
async function loadSessions(silent = false) {
  if (!silent) sessionsLoading.value = true
  try {
    const data = await http.get('/ai/sessions', { params: { page: 1, size: 50 } })
    sessions.value = data.list || []
  } catch (e) { if (!silent) toastError(e, '会话列表加载失败') } finally { sessionsLoading.value = false }
}
async function selectSession(id) {
  if (streaming.value) { toast('当前回答正在生成，请先等待完成或点击“停止生成”', 'warn'); return }
  currentSessionId.value = id
  currentTitleFallback.value = sessions.value.find(s => s.id === id)?.title || '新对话'
  messages.value = []
  hasMore.value = false
  nextBeforeId.value = null
  await loadMessages(id)
  scrollBottom()
}
async function loadMessages(id) {
  msgLoading.value = true
  try {
    const data = await http.get(`/ai/sessions/${id}/messages`, { params: { size: 50 } })
    messages.value = (data.list || []).map(mapMessage)
    hasMore.value = !!data.hasMore
    nextBeforeId.value = data.nextBeforeId
  } catch (e) { toastError(e, '历史消息加载失败') } finally { msgLoading.value = false }
}
async function loadEarlier() {
  if (msgLoading.value || !hasMore.value || !nextBeforeId.value || streaming.value) return
  msgLoading.value = true
  try {
    const data = await http.get(`/ai/sessions/${currentSessionId.value}/messages`, { params: { beforeId: nextBeforeId.value, size: 30 } })
    messages.value = [...(data.list || []).map(mapMessage), ...messages.value]
    hasMore.value = !!data.hasMore
    nextBeforeId.value = data.nextBeforeId
  } catch (e) { toastError(e) } finally { msgLoading.value = false }
}
function newChat() {
  if (streaming.value) { toast('当前回答正在生成，请先等待完成或点击“停止生成”', 'warn'); return }
  currentSessionId.value = null
  currentTitleFallback.value = '新对话'
  messages.value = []
  hasMore.value = false
  nextBeforeId.value = null
  input.value = ''
  nextTick(() => inputRef.value?.focus())
}
async function ensureSession() {
  if (currentSessionId.value) return currentSessionId.value
  const s = await http.post('/ai/sessions', {})
  sessions.value.unshift(s)
  currentSessionId.value = s.id
  currentTitleFallback.value = s.title
  return s.id
}
function sendSuggestion(q) {
  if (streaming.value) { toast('请等待当前回答完成', 'warn'); return }
  input.value = q
  send()
}
async function send(textOverride) {
  const content = (typeof textOverride === 'string' ? textOverride : input.value).trim()
  if (!content || streaming.value || sending.value) return
  if (content.length > 2000) { toast('单条消息不能超过 2000 字', 'warn'); return }
  if (!aiUnavailable.value) { /* 仍尝试，若 503 会展示提示 */ }
  sending.value = true
  let sid
  try {
    sid = await ensureSession()
  } catch (e) { sending.value = false; toastError(e, '创建会话失败'); return }
  if (typeof textOverride !== 'string') input.value = ''
  pendingBubbleText.value = content
  await runStream({ url: `/ai/sessions/${sid}/messages/stream`, body: { content, clientMessageId: uuid() }, mode: 'send', sentContent: content })
}
async function regenerate(msg) {
  if (streaming.value) return
  if (msg.id !== lastAssistantId.value) { toast('仅最后一条可见助手回答可以重新生成', 'warn'); return }
  if (!['COMPLETED', 'STOPPED', 'FAILED'].includes(msg.status)) { toast('当前状态不可重新生成', 'warn'); return }
  pendingBubbleText.value = ''
  await runStream({ url: `/ai/messages/${msg.id}/regenerate`, body: null, mode: 'regenerate', regenerateOldId: msg.id })
}
async function runStream(opts) {
  streaming.value = true
  abortController.value = new AbortController()
  let assistant = null
  let metaReceived = false
  let finished = false
  try {
    await streamSse(opts.url, {
      method: 'POST', body: opts.body, signal: abortController.value.signal,
      onEvent: (event, data) => {
        if (event === 'meta') {
          metaReceived = true
          if (opts.regenerateOldId) {
            const idx = messages.value.findIndex(m => m.id === opts.regenerateOldId)
            if (idx > -1) messages.value.splice(idx, 1)
          } else {
            messages.value.push(mapMessage({ id: data.userMessageId, role: 'USER', content: opts.sentContent, status: 'COMPLETED', answerMode: null, citations: [], products: [], feedback: null, feedbackReason: null, errorCode: null, model: null, createdAt: new Date().toISOString().slice(0, 19).replace('T', ' ') }))
          }
          assistant = reactive({ id: data.assistantMessageId, role: 'ASSISTANT', content: '', status: 'STREAMING', answerMode: null, citations: [], products: [], feedback: null, feedbackReason: null, errorCode: null, model: null, createdAt: new Date().toISOString().slice(0, 19).replace('T', ' '), streaming: true, toolSteps: [], warnings: [], ticketDraft: null, errorMessage: '', latencyMs: null })
          messages.value.push(assistant)
          pendingBubbleText.value = ''
          scrollBottom()
        } else if (event === 'tool_status') {
          if (!assistant) return
          if (data.status === 'RUNNING') {
            assistant.toolSteps.push({ name: data.name, label: data.label, status: 'RUNNING', round: data.round })
          } else {
            const step = [...assistant.toolSteps].reverse().find(s => s.name === data.name && s.round === data.round && s.status === 'RUNNING')
            if (step) { step.status = data.status; step.label = data.label } else assistant.toolSteps.push({ name: data.name, label: data.label, status: data.status, round: data.round })
          }
          scrollBottom()
        } else if (event === 'delta') {
          if (assistant) { assistant.content += data.text || ''; scrollBottom() }
        } else if (event === 'products') {
          if (assistant) { assistant.products = data.items || []; scrollBottom() }
        } else if (event === 'citations') {
          if (assistant) assistant.citations = data.items || []
        } else if (event === 'ticket_draft') {
          if (assistant) {
            assistant.ticketDraft = { category: data.category, subject: data.subject, description: data.description, sessionId: data.sessionId || currentSessionId.value, submitted: false, ticketNo: '', ticketId: null, submitting: false, dismissed: false }
            scrollBottom()
          }
        } else if (event === 'done') {
          finished = true
          if (assistant) {
            assistant.status = 'COMPLETED'
            assistant.answerMode = data.answerMode
            assistant.finishReason = data.finishReason
            assistant.promptTokens = data.promptTokens
            assistant.completionTokens = data.completionTokens
            assistant.firstTokenMs = data.firstTokenMs
            assistant.latencyMs = data.latencyMs
            assistant.warnings = data.warnings || []
            assistant.streaming = false
          }
          streaming.value = false
          scrollBottom()
        } else if (event === 'error') {
          finished = true
          if (assistant) {
            assistant.status = 'FAILED'
            assistant.errorCode = data.code
            assistant.errorMessage = data.message
            assistant.retryable = data.retryable
            assistant.streaming = false
          }
          streaming.value = false
        }
      }
    })
  } catch (e) {
    if (e.name === 'AbortError') {
      if (assistant && assistant.status === 'STREAMING') { assistant.status = 'STOPPED'; assistant.streaming = false }
    } else if (!metaReceived) {
      if (e.code === 'AI_NOT_CONFIGURED') aiUnavailable.value = true
      if (opts.mode === 'send') input.value = opts.sentContent
      toast(e.message || '发送失败，请稍后重试', 'danger', 3600)
    } else if (assistant) {
      assistant.status = 'FAILED'
      assistant.errorCode = e.code || 'NETWORK_ERROR'
      assistant.errorMessage = '连接中断，请检查网络后重试，或点击“重新生成”'
      assistant.streaming = false
    }
  } finally {
    if (assistant && assistant.streaming) { assistant.streaming = false; if (assistant.status === 'STREAMING') assistant.status = 'FAILED' }
    streaming.value = false
    sending.value = false
    abortController.value = null
    pendingBubbleText.value = ''
    if (metaReceived) {
      await loadSessions(true)
      if (currentSessionId.value) {
        const s = sessions.value.find(x => x.id === currentSessionId.value)
        if (s) currentTitleFallback.value = s.title
      }
      scrollBottom()
    }
  }
}
function stopStream() {
  if (abortController.value) {
    abortController.value.abort()
    toast('已停止生成，已生成的内容会保留', 'info')
  }
}

function escapeHtml(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])) }
function inlineMd(raw, citeMap) {
  const parts = String(raw).split(/(`[^`]+`)/g)
  return parts.map(part => {
    if (part.length >= 2 && part.startsWith('`') && part.endsWith('`')) return '<code>' + escapeHtml(part.slice(1, -1)) + '</code>'
    let t = escapeHtml(part)
    t = t.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>')
    t = t.replace(/\[(\d+)\]/g, (m, n) => citeMap[n] ? `<span class="cite-badge" data-cite="${n}" title="点击查看来源">${n}</span>` : m)
    return t
  }).join('')
}
function renderMarkdown(text, msg) {
  if (!text) return ''
  const citeMap = {}
  ;(msg.citations || []).forEach(c => { citeMap[c.index] = c })
  const lines = String(text).replace(/\r\n/g, '\n').split('\n')
  let html = ''
  let listType = null
  const closeList = () => { if (listType) { html += listType === 'ul' ? '</ul>' : '</ol>'; listType = null } }
  for (const raw of lines) {
    const line = raw.replace(/\s+$/, '')
    if (!line.trim()) { closeList(); continue }
    const h = line.match(/^#{1,3}\s+(.+)$/)
    if (h) { closeList(); html += '<p><strong>' + inlineMd(h[1], citeMap) + '</strong></p>'; continue }
    const ul = line.match(/^\s*[-*]\s+(.+)$/)
    if (ul) { if (listType !== 'ul') { closeList(); html += '<ul>'; listType = 'ul' } html += '<li>' + inlineMd(ul[1], citeMap) + '</li>'; continue }
    const ol = line.match(/^\s*\d+[.、]\s+(.+)$/)
    if (ol) { if (listType !== 'ol') { closeList(); html += '<ol>'; listType = 'ol' } html += '<li>' + inlineMd(ol[1], citeMap) + '</li>'; continue }
    closeList()
    html += '<p>' + inlineMd(line, citeMap) + '</p>'
  }
  closeList()
  return html
}
function onAnswerClick(e, msg) {
  const el = e.target.closest('[data-cite]')
  if (!el) return
  const idx = Number(el.getAttribute('data-cite'))
  const c = (msg.citations || []).find(x => x.index === idx)
  if (c) citationModal.value = c
}

function onKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) { e.preventDefault(); if (!streaming.value) send() }
}
function autoGrow() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(140, el.scrollHeight) + 'px'
}
async function copyAnswer(msg) {
  const text = msg.content || ''
  try {
    if (navigator.clipboard && window.isSecureContext) await navigator.clipboard.writeText(text)
    else {
      const ta = document.createElement('textarea'); ta.value = text; ta.style.position = 'fixed'; ta.style.opacity = '0'; document.body.appendChild(ta); ta.select(); document.execCommand('copy'); ta.remove()
    }
    toast('回答已复制', 'success')
  } catch (e) { toast('复制失败，请手动选择文本复制', 'warn') }
}
async function quickFeedback(msg, type) {
  if (msg.status === 'FAILED' || !['COMPLETED', 'STOPPED'].includes(msg.status)) { toast('仅已完成或已停止的回答可以反馈', 'warn'); return }
  if (type === 'DOWN') {
    feedbackModal.message = msg
    feedbackModal.reason = msg.feedbackReason || ''
    feedbackModal.open = true
    return
  }
  const next = msg.feedback === 'UP' ? 'NONE' : 'UP'
  try {
    const res = await http.post(`/ai/messages/${msg.id}/feedback`, { type: next, reason: null })
    msg.feedback = res.feedback
    msg.feedbackReason = res.feedbackReason
    toast(next === 'UP' ? '感谢你的认可' : '已撤销反馈', 'success')
  } catch (e) { toastError(e) }
}
async function submitFeedbackModal(type) {
  const msg = feedbackModal.message
  if (!msg) return
  feedbackSaving.value = true
  try {
    const res = await http.post(`/ai/messages/${msg.id}/feedback`, { type, reason: type === 'DOWN' ? (feedbackModal.reason.trim() || null) : null })
    msg.feedback = res.feedback
    msg.feedbackReason = res.feedbackReason
    feedbackModal.open = false
    toast(type === 'NONE' ? '已撤销反馈' : '反馈已提交，感谢你的帮助', 'success')
  } catch (e) { toastError(e) } finally { feedbackSaving.value = false }
}
function openRename() {
  if (!currentSessionId.value) return
  renameTitle.value = currentTitle.value
  renameOpen.value = true
}
async function saveRename() {
  if (!renameTitle.value || renameTitle.value.length > 60) { toast('会话标题长度需为 1-60 字', 'warn'); return }
  if (!currentSessionId.value) return
  renameSaving.value = true
  try {
    const updated = await http.patch(`/ai/sessions/${currentSessionId.value}`, { title: renameTitle.value })
    const s = sessions.value.find(x => x.id === currentSessionId.value)
    if (s) s.title = updated.title
    currentTitleFallback.value = updated.title
    renameOpen.value = false
    toast('会话已重命名', 'success')
  } catch (e) { toastError(e) } finally { renameSaving.value = false }
}
function askDelete(s) { deleteTarget.value = s }
async function confirmDelete() {
  if (!deleteTarget.value) return
  deleting.value = true
  const target = deleteTarget.value
  try {
    await http.delete('/ai/sessions/' + target.id)
    sessions.value = sessions.value.filter(s => s.id !== target.id)
    if (currentSessionId.value === target.id) newChat()
    deleteTarget.value = null
    toast('会话已删除', 'success')
  } catch (e) { toastError(e) } finally { deleting.value = false }
}
async function confirmTicketDraft(msg) {
  const d = msg.ticketDraft
  const subject = (d.subject || '').trim()
  const description = (d.description || '').trim()
  if (subject.length < 2 || subject.length > 100) { toast('工单主题长度需为 2-100 字', 'warn'); return }
  if (description.length < 5 || description.length > 2000) { toast('问题描述长度需为 5-2000 字', 'warn'); return }
  d.submitting = true
  try {
    const body = { category: d.category, subject, description }
    const sid = d.sessionId || currentSessionId.value
    if (sid) body.sessionId = sid
    const res = await http.post('/tickets', body)
    d.submitted = true
    d.ticketNo = res.ticketNo
    d.ticketId = res.id
    toast('工单已提交，人工将在工作时间内回复', 'success')
  } catch (e) { toastError(e) } finally { d.submitting = false }
}
function transferManual() {
  const lastUser = [...messages.value].reverse().find(m => m.role === 'USER')
  let description = lastUser?.content || ''
  if (description.length > 2000) description = description.slice(0, 2000)
  if (description.trim().length < 5) description = '希望人工协助处理问题，请补充说明你的具体情况。'
  const baseTitle = (currentTitle.value || '人工协助').replace(/\s+/g, ' ').trim()
  const prefill = { sessionId: currentSessionId.value || undefined, category: 'OTHER', subject: baseTitle === '新对话' ? '人工协助' : baseTitle.slice(0, 60), description }
  sessionStorage.setItem('sg_ticket_prefill', JSON.stringify(prefill))
  router.push('/account/tickets')
}
onMounted(async () => {
  await loadSessions()
  if (sessions.value.length) await selectSession(sessions.value[0].id)
})
onBeforeUnmount(() => { if (abortController.value) abortController.value.abort() })
</script>
