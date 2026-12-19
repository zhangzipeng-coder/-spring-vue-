<template>
  <div>
    <div class="admin-page-head">
      <div>
        <h2>AI 质量评测</h2>
        <div class="sub">监控 AI 客服回答质量、兜底与失败情况，查看脱敏后的点踩案例，并可将典型问题整理为知识库草稿</div>
      </div>
      <div class="filter-bar">
        <div class="field">
          <span class="label">统计区间</span>
          <input v-model="range.from" class="input input--sm" type="date" style="width:148px" />
          <span class="text-muted">至</span>
          <input v-model="range.to" class="input input--sm" type="date" style="width:148px" />
        </div>
        <button class="btn btn-primary btn-sm" type="button" :disabled="loadingDash || loadingCases" @click="search">
          <Icon name="refresh" :size="15" :cls="(loadingDash || loadingCases) ? 'spin' : ''" />查询
        </button>
      </div>
    </div>

    <div v-if="dashError" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ dashError }}</div><button class="link-btn" type="button" @click="loadDash">重试</button></div>

    <template v-if="dash">
      <div class="quality-top">
        <div class="kpi-mini"><span><Icon name="message-square" :size="13" />用户会话数</span><b>{{ fmtNumber(dash.overview.sessionCount) }}<small>用户提问 {{ fmtNumber(dash.overview.userMessageCount) }} 条</small></b></div>
        <div class="kpi-mini"><span><Icon name="bot" :size="13" />有效回答数</span><b>{{ fmtNumber(dash.overview.answerCount) }}<small>失败 {{ fmtNumber(dash.overview.failedCount) }} 条</small></b></div>
        <div class="kpi-mini"><span><Icon name="alert-triangle" :size="13" />兜底率</span><b>{{ fmtPercent(dash.overview.fallbackRate) }}<small>兜底回答 / 有效回答</small></b></div>
        <div class="kpi-mini"><span><Icon name="thumbs-down" :size="13" />点踩率</span><b>{{ fmtPercent(dash.overview.downRate) }}<small>好评 {{ fmtNumber(dash.overview.upCount) }} · 点踩 {{ fmtNumber(dash.overview.downCount) }}</small></b></div>
        <div class="kpi-mini"><span><Icon name="clock" :size="13" />首字延迟 P95</span><b>{{ fmtLatency(dash.overview.firstTokenMsP95) }}<small>P50 {{ fmtLatency(dash.overview.firstTokenMsP50) }}</small></b></div>
      </div>
    </template>
    <div v-else-if="loadingDash" class="quality-top">
      <div v-for="i in 5" :key="i" class="kpi-mini"><div class="skeleton skeleton--text" style="width:55%"></div><div class="skeleton skeleton--text" style="width:70%;margin-top:6px"></div></div>
    </div>

    <div v-if="dash" class="quality-charts">
      <section class="panel">
        <div class="panel__head">
          <h3><Icon name="trend-up" :size="17" /> 每日有效回答与点踩 / 兜底</h3>
          <div class="chart-legend">
            <span><i style="background:#14A89E"></i>有效回答数（柱高）</span>
            <span class="text-xs text-muted">悬停查看点踩与兜底数</span>
          </div>
        </div>
        <div class="panel__body">
          <div v-if="dash.trend.some(d => Number(d.answerCount) > 0 || Number(d.downCount) > 0 || Number(d.fallbackCount) > 0)">
            <div class="chart-bars" :style="dash.trend.length > 12 ? { overflowX: 'auto', justifyContent: 'flex-start', height: '178px' } : { height: '178px' }">
              <div v-for="d in dash.trend" :key="d.date" class="chart-bar-col" :style="dash.trend.length > 12 ? { flex: '0 0 30px' } : {}" :title="`${d.date}：有效回答 ${d.answerCount} · 点踩 ${d.downCount} · 兜底 ${d.fallbackCount}`">
                <span class="chart-bar__val">{{ d.answerCount }}</span>
                <div class="chart-bar" :style="{ height: Math.max(3, Math.round(Number(d.answerCount) / maxTrendAnswer * 100)) + 'px' }"></div>
                <span class="chart-bar__label">{{ d.date.slice(5) }}</span>
              </div>
            </div>
            <div class="chart-legend-row mt-12">
              <span>区间有效回答 {{ fmtNumber(dash.overview.answerCount) }} 条</span>
              <span>兜底 {{ fmtNumber(trendFallback) }} 条 · 点踩 {{ fmtNumber(trendDown) }} 条</span>
              <span>仅统计 COMPLETED / STOPPED 的助手回答</span>
            </div>
          </div>
          <div v-else class="empty" style="padding:32px 12px">
            <div class="empty__art"><Icon name="activity" :size="34" /></div>
            <h4>区间内暂无 AI 回答数据</h4>
            <p>服务端未配置 AI 密钥或尚无用户使用 AI 客服时，回答数为 0 属正常现象；点踩 / 兜底 / 失败案例列表仍可查看。</p>
          </div>
        </div>
      </section>

      <section class="panel">
        <div class="panel__head">
          <h3><Icon name="pie-chart" :size="17" /> 回答方式分布</h3>
          <span class="badge badge--sky badge--sm">{{ dash.range.from }} ~ {{ dash.range.to }}</span>
        </div>
        <div class="panel__body">
          <div v-for="m in answerModeRows" :key="m.mode" class="mb-12">
            <div class="flex items-center justify-between text-sm mb-8">
              <span class="flex items-center gap-8"><span class="badge badge--sm" :class="modeBadge(m.mode)">{{ modeLabel(m.mode) }}</span><span class="text-xs text-muted">{{ m.count }} 条</span></span>
              <b style="font-family:var(--font-num)">{{ fmtPercent(m.ratio, 1) }}</b>
            </div>
            <div class="progress progress--sm"><div class="progress__bar" :style="{ width: m.width + '%' }"></div></div>
          </div>
          <div class="grid-2 mt-16" style="gap:10px">
            <div class="card card-pad-sm"><div class="text-xs text-muted">AI 转工单数</div><div class="fw-600" style="font-size:18px;margin-top:3px">{{ fmtNumber(dash.overview.ticketCount) }}</div></div>
            <div class="card card-pad-sm"><div class="text-xs text-muted">会话转工单率</div><div class="fw-600" style="font-size:18px;margin-top:3px">{{ fmtPercent(dash.overview.ticketConversionRate) }}</div></div>
            <div class="card card-pad-sm"><div class="text-xs text-muted">平均回答耗时</div><div class="fw-600" style="font-size:18px;margin-top:3px">{{ fmtLatency(dash.overview.avgLatencyMs) }}</div></div>
            <div class="card card-pad-sm"><div class="text-xs text-muted">Token 消耗（提示 + 生成）</div><div class="fw-600" style="font-size:18px;margin-top:3px">{{ fmtNumber(totalTokens) }}</div></div>
          </div>
          <div class="hint mt-12">点踩率 = 点踩数 / 有效回答数；兜底率 = FALLBACK 回答数 / 有效回答数；分母为 0 的比率显示 —。</div>
        </div>
      </section>
    </div>

    <div class="toolbar-row mb-12">
      <div class="filter-pills">
        <button v-for="t in TYPE_FILTERS" :key="t.key" class="pill" :class="{ 'is-active': filters.type === t.key }" type="button" style="height:30px;font-size:12.5px" @click="setType(t.key)">
          {{ t.label }}
        </button>
      </div>
      <span class="text-xs text-muted">共 {{ total }} 条案例 · 用户问题与回答均已脱敏展示</span>
    </div>

    <div class="quality-layout">
      <div>
        <div v-if="casesError" class="alert alert--danger mb-12"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ casesError }}</div><button class="link-btn" type="button" @click="loadCases">重试</button></div>
        <div v-if="loadingCases && !cases.length" class="panel"><div class="text-center text-muted" style="padding:36px 0">加载中…</div></div>
        <div v-else-if="!cases.length" class="panel">
          <div class="empty" style="padding:34px 16px">
            <div class="empty__art"><Icon name="shield" :size="34" /></div>
            <h4>没有符合条件的案例</h4>
            <p>{{ filters.type ? '当前类型下暂无案例，切换筛选条件或调整日期区间试试。' : '当前区间内没有点踩、兜底或失败的 AI 回答，可在上方切换案例类型。' }}</p>
          </div>
        </div>
        <div v-else class="quality-cases">
          <button v-for="c in cases" :key="c.messageId" class="quality-case" :class="{ 'is-active': c.messageId === selectedId }" type="button" style="text-align:left;width:100%" @click="selectCase(c)">
            <div class="quality-case__top">
              <span v-if="c.feedback === 'DOWN'" class="badge badge--rose badge--sm"><Icon name="thumbs-down" :size="11" />点踩</span>
              <span v-if="c.answerMode === 'FALLBACK'" class="badge badge--yellow badge--sm">兜底</span>
              <span v-if="c.status === 'FAILED'" class="badge badge--rose badge--sm">失败</span>
              <span class="badge badge--sm" :class="modeBadge(c.answerMode)">{{ modeLabel(c.answerMode) }}</span>
              <span class="tag">用户 #{{ c.userId }}</span>
              <span class="quality-case__meta">{{ fmtDate(c.createdAt) }}</span>
            </div>
            <div class="quality-case__q">{{ c.maskedQuestion || '（无问题文本）' }}</div>
            <div class="quality-case__a">{{ c.answer || '（无回答内容）' }}</div>
            <div class="quality-case__foot">
              <span class="mono">#{{ c.messageId }}</span><span>·</span><span>会话 {{ c.sessionId }}</span><span>·</span>
              <span>首字 {{ fmtLatency(c.firstTokenMs) }}</span><span>·</span><span>总耗时 {{ fmtLatency(c.latencyMs) }}</span>
              <template v-if="(c.toolTracesSummary || []).length"><span>·</span><span>{{ c.toolTracesSummary.length }} 次工具调用</span></template>
            </div>
          </button>
        </div>
        <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; loadCases() }" />
      </div>

      <div>
        <div v-if="loadingCases && !cases.length" class="quality-detail"><div class="text-center text-muted" style="padding:44px 0">加载中…</div></div>
        <div v-else-if="!selectedCase" class="quality-detail">
          <div class="empty" style="padding:54px 20px">
            <div class="empty__art"><Icon name="shield" :size="38" /></div>
            <h4>请选择案例</h4>
            <p>点击左侧任意案例，查看脱敏后的问题、回答、工具调用轨迹、引用来源与用户反馈，并可转为知识库草稿。</p>
          </div>
        </div>
        <div v-else class="quality-detail">
          <div class="quality-detail__head">
            <div class="row-between gap-8 wrap">
              <div class="row gap-8 wrap items-center">
                <span class="badge" :class="modeBadge(selectedCase.answerMode)">{{ modeLabel(selectedCase.answerMode) }}</span>
                <span class="badge" :class="selectedCase.status === 'FAILED' ? 'badge--rose' : 'badge--green'">{{ caseStatusLabel(selectedCase.status) }}</span>
                <span v-if="selectedCase.feedback === 'DOWN'" class="badge badge--rose"><Icon name="thumbs-down" :size="12" /> 点踩</span>
                <span v-else-if="selectedCase.feedback === 'UP'" class="badge badge--green"><Icon name="thumbs-up" :size="12" /> 好评</span>
                <span v-else class="badge badge--gray">未反馈</span>
                <span v-if="selectedCase.errorCode" class="tag">{{ selectedCase.errorCode }}</span>
              </div>
              <span class="quality-case__meta">消息 #{{ selectedCase.messageId }}</span>
            </div>
            <div class="caption mt-8">创建于 {{ fmtDate(selectedCase.createdAt) }} · 用户 #{{ selectedCase.userId }} · 会话 #{{ selectedCase.sessionId }} · 首字 {{ fmtLatency(selectedCase.firstTokenMs) }} · 总耗时 {{ fmtLatency(selectedCase.latencyMs) }}</div>
          </div>
          <div class="quality-detail__body">
            <div v-if="lastDraft" class="alert alert--success mb-12" style="padding:10px 12px;font-size:12.5px">
              <Icon name="check-circle" :size="16" />
              <div class="flex-1">已保存为知识库草稿：《{{ lastDraft.title }}》（文档 #{{ lastDraft.documentId }}，DRAFT 未发布）<RouterLink class="link-btn" to="/admin/ai/knowledge" style="margin-left:6px">前往知识库管理<Icon name="arrow-right" :size="13" /></RouterLink></div>
            </div>
            <div class="qd-block">
              <div class="qd-label"><Icon name="chat" :size="14" />用户问题（已脱敏）</div>
              <div class="qd-text">{{ selectedCase.maskedQuestion || '（空）' }}</div>
            </div>
            <div class="qd-block">
              <div class="qd-label"><Icon name="bot" :size="14" />AI 回答</div>
              <div class="qd-text" style="white-space:pre-wrap">{{ selectedCase.answer || '（空）' }}</div>
            </div>
            <div class="qd-block">
              <div class="qd-label"><Icon name="zap" :size="14" />工具调用轨迹</div>
              <template v-if="(selectedCase.toolTracesSummary || []).length">
                <div v-for="(tr, i) in selectedCase.toolTracesSummary" :key="i" class="qd-trace">
                  <Icon :name="parseTrace(tr).ok ? 'check' : 'alert-circle'" :size="14" />
                  <b>{{ parseTrace(tr).name }}</b>
                  <span>{{ parseTrace(tr).ok ? '完成' : '失败' }}</span>
                  <span class="tool-step__ms">{{ parseTrace(tr).ms }}</span>
                </div>
              </template>
              <div v-else class="note">本次回答未调用工具（纯知识库检索或直接回答）。</div>
            </div>
            <div class="qd-block">
              <div class="qd-label"><Icon name="quote" :size="14" />引用来源（{{ (selectedCase.citations || []).length }} 条）</div>
              <template v-if="(selectedCase.citations || []).length">
                <div v-for="ct in selectedCase.citations" :key="ct.index + '-' + ct.chunkId" class="qd-trace" style="align-items:flex-start;flex-wrap:wrap">
                  <Icon name="quote" :size="14" /><b>[{{ ct.index }}] {{ ct.title }}</b>
                  <span class="badge badge--green badge--sm" style="margin-left:auto">引用已核验</span>
                  <div class="text-xs text-muted" style="width:100%;line-height:1.6;margin-top:2px">{{ ct.snippet }}</div>
                </div>
              </template>
              <div v-else class="note">本次回答未引用知识库文档。</div>
            </div>
            <div class="qd-block">
              <div class="qd-label"><Icon name="thumbs-up" :size="14" />用户反馈</div>
              <div class="row gap-8 wrap items-center">
                <span v-if="selectedCase.feedback === 'DOWN'" class="badge badge--rose"><Icon name="thumbs-down" :size="13" /> 需要改进</span>
                <span v-else-if="selectedCase.feedback === 'UP'" class="badge badge--green"><Icon name="thumbs-up" :size="13" /> 有帮助</span>
                <span v-else class="badge badge--gray">未反馈</span>
                <span v-if="selectedCase.feedbackReason" class="text-sm" style="color:var(--ink-700)">「{{ selectedCase.feedbackReason }}」</span>
              </div>
              <div v-if="selectedCase.status === 'FAILED' && selectedCase.errorCode" class="hint mt-8">错误码：{{ selectedCase.errorCode }}</div>
            </div>
            <div class="qd-block">
              <div class="qd-label"><Icon name="edit" :size="14" />复核说明 / 转草稿补充（选填，仅保存在当前页面）</div>
              <textarea v-model="reviewNote" class="textarea textarea--sm" maxlength="500" placeholder="例如：补充大促期间退款时效说明，统一标准口径后再发布为知识库 FAQ" aria-label="复核说明"></textarea>
              <div class="row gap-8 wrap mt-12">
                <button class="btn btn-primary btn-sm" type="button" @click="openDraftModal"><Icon name="book" :size="15" />转为知识库草稿</button>
                <RouterLink class="btn btn-outline btn-sm" to="/admin/ai/knowledge"><Icon name="arrow-right" :size="15" />前往知识库管理</RouterLink>
              </div>
              <div class="hint mt-8">转为草稿会预填标题与结构化内容并保存为 DRAFT 文档，不会自动发布；需管理员到知识库管理校对、编辑并点击发布。</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <Modal :open="draftModal.open" title="转为知识库草稿" sub="预填标题与内容后保存为 DRAFT 手工文档，不会自动发布" size="lg" @close="closeDraftModal">
      <div v-if="draftModal.error" class="alert alert--danger mb-12"><Icon name="alert-circle" :size="17" /><div class="flex-1">{{ draftModal.error }}</div></div>
      <div class="form-grid">
        <div class="field span-2">
          <label class="label">文档标题 <span class="req">*</span></label>
          <input v-model="draftModal.title" class="input" maxlength="150" placeholder="请输入文档标题" />
        </div>
        <div class="field">
          <label class="label">文档类型</label>
          <select v-model="draftModal.docType" class="select" style="max-width:260px">
            <option value="FAQ">常见问题（FAQ）</option>
            <option value="POLICY">政策规则（POLICY）</option>
            <option value="GUIDE">使用指南（GUIDE）</option>
          </select>
        </div>
        <div class="field span-2">
          <label class="label">文档正文 <span class="req">*</span><span class="text-xs text-muted" style="margin-left:auto">{{ draftModal.content.length }} / 50000 字</span></label>
          <textarea v-model="draftModal.content" class="textarea" style="min-height:240px" maxlength="50000"></textarea>
        </div>
      </div>
      <div class="alert alert--info mt-12" style="padding:10px 12px;font-size:12.5px">
        <Icon name="info" :size="16" /><div>保存后生成 v1 草稿（状态 DRAFT），AI 客服不会检索草稿内容。请前往「知识库管理」校对正文，再点击发布并完成索引；用户问题与回答已按脱敏规则处理，请勿补写手机号、地址等敏感信息。</div>
      </div>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="closeDraftModal">取消</button>
        <button class="btn btn-primary" type="button" :disabled="draftModal.saving" @click="saveDraft">
          <Icon :name="draftModal.saving ? 'loader' : 'check'" :size="16" :cls="draftModal.saving ? 'spin' : ''" />保存为知识库草稿
        </button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, fmtLatency, fmtNumber, fmtPercent } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const MODE_LABELS = { DIRECT: '直接回答', RAG: '知识库检索', TOOL: '工具调用', RAG_TOOL: '检索+工具', FALLBACK: '兜底回答' }
const MODE_BADGES = { DIRECT: 'badge--gray', RAG: 'badge--brand', TOOL: 'badge--sky', RAG_TOOL: 'badge--yellow', FALLBACK: 'badge--rose' }
const modeLabel = m => MODE_LABELS[m] || m || '—'
const modeBadge = m => MODE_BADGES[m] || 'badge--gray'
const caseStatusLabel = s => ({ COMPLETED: '已完成', STOPPED: '已停止', FAILED: '失败' }[s] || s || '—')
const TYPE_FILTERS = [
  { key: '', label: '全部案例' },
  { key: 'DOWN', label: '点踩 DOWN' },
  { key: 'FALLBACK', label: '兜底 FALLBACK' },
  { key: 'FAILED', label: '失败 FAILED' }
]
function parseTrace(s) {
  const m = /^([^:]+):([A-Z_]+)\((\d+)ms\)$/.exec(String(s || ''))
  if (!m) return { name: String(s || ''), ok: true, ms: '' }
  return { name: m[1], ok: m[2] === 'SUCCESS', ms: m[3] + ' ms' }
}

const fmtD = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const today = new Date()
const range = reactive({ from: fmtD(new Date(today.getTime() - 6 * 86400000)), to: fmtD(today) })

const dash = ref(null)
const loadingDash = ref(false)
const dashError = ref('')
const filters = reactive({ type: '' })
const cases = ref([])
const total = ref(0)
const page = ref(1)
const size = 6
const loadingCases = ref(false)
const casesError = ref('')
const selectedId = ref(null)
const reviewNote = ref('')
const lastDraft = ref(null)

const selectedCase = computed(() => cases.value.find(c => c.messageId === selectedId.value) || null)
const maxTrendAnswer = computed(() => dash.value ? Math.max(1, ...dash.value.trend.map(d => Number(d.answerCount) || 0)) : 1)
const trendFallback = computed(() => dash.value ? dash.value.trend.reduce((s, d) => s + Number(d.fallbackCount || 0), 0) : 0)
const trendDown = computed(() => dash.value ? dash.value.trend.reduce((s, d) => s + Number(d.downCount || 0), 0) : 0)
const answerModeRows = computed(() => {
  const dist = dash.value?.answerModeDistribution || []
  const sum = dist.reduce((s, m) => s + Number(m.count || 0), 0)
  return dist.map(m => ({
    mode: m.mode,
    count: Number(m.count || 0),
    ratio: sum > 0 ? Number(m.count || 0) / sum : null,
    width: sum > 0 ? Math.round(Number(m.count || 0) / sum * 1000) / 10 : 0
  }))
})
const totalTokens = computed(() => {
  const o = dash.value?.overview
  return o ? Number(o.promptTokens || 0) + Number(o.completionTokens || 0) : 0
})

async function loadDash() {
  dashError.value = ''
  if (!range.from || !range.to) { dashError.value = '请选择完整的起止日期'; return }
  loadingDash.value = true
  try {
    dash.value = await http.get('/admin/ai/dashboard', { params: { from: range.from, to: range.to } })
  } catch (e) { dashError.value = e.message || 'AI 指标加载失败' } finally { loadingDash.value = false }
}

async function loadCases() {
  casesError.value = ''
  if (!range.from || !range.to) { casesError.value = '请选择完整的起止日期'; return }
  loadingCases.value = true
  try {
    const params = { from: range.from, to: range.to, page: page.value, size }
    if (filters.type) params.type = filters.type
    const data = await http.get('/admin/ai/quality/cases', { params })
    cases.value = data.list || []
    total.value = data.total || 0
    if (!cases.value.some(c => c.messageId === selectedId.value)) {
      selectedId.value = cases.value.length ? cases.value[0].messageId : null
      reviewNote.value = ''
      lastDraft.value = null
    }
  } catch (e) { casesError.value = e.message || '质量案例加载失败' } finally { loadingCases.value = false }
}

function search() {
  page.value = 1
  selectedId.value = null
  reviewNote.value = ''
  lastDraft.value = null
  loadDash()
  loadCases()
}
function setType(key) {
  if (filters.type === key) return
  filters.type = key
  page.value = 1
  selectedId.value = null
  reviewNote.value = ''
  lastDraft.value = null
  loadCases()
}
function selectCase(c) {
  if (c.messageId === selectedId.value) return
  selectedId.value = c.messageId
  reviewNote.value = ''
  lastDraft.value = null
}

const draftModal = reactive({ open: false, title: '', docType: 'FAQ', content: '', saving: false, error: '' })

function openDraftModal() {
  const c = selectedCase.value
  if (!c) return
  const q = (c.maskedQuestion || '').replace(/\s+/g, ' ').trim()
  const title = ('AI 客服案例整理：' + (q || `消息 #${c.messageId}`)).slice(0, 60)
  const reasons = []
  if (c.feedback === 'DOWN') reasons.push('用户点踩' + (c.feedbackReason ? `：${c.feedbackReason}` : ''))
  if (c.answerMode === 'FALLBACK') reasons.push('兜底回答（未命中知识库或模型不可用）')
  if (c.status === 'FAILED') reasons.push('回答失败' + (c.errorCode ? `：${c.errorCode}` : ''))
  const cites = (c.citations || []).map(x => `[${x.index}] ${x.title}`).join('；') || '无'
  const traces = (c.toolTracesSummary || []).join('；') || '无'
  const typeLabel = c.feedback === 'DOWN' ? '点踩' : (c.answerMode === 'FALLBACK' ? '兜底' : '失败')
  const lines = [
    `【案例来源】AI 质量案例 #${c.messageId}（${typeLabel}，${fmtDate(c.createdAt)}，脱敏展示）`,
    '',
    '【用户问题】',
    c.maskedQuestion || '（空）',
    '',
    `【AI 回答（${modeLabel(c.answerMode)} · ${caseStatusLabel(c.status)}）】`,
    c.answer || '（空）',
    '',
    '【反馈与诊断】',
    `反馈：${reasons.join('；') || '无'}；错误码：${c.errorCode || '无'}`,
    `引用来源：${cites}`,
    `工具调用：${traces}`,
    '',
    '【整理说明】',
    (reviewNote.value || '').trim() || '（请补充标准答案或统一口径说明，再校对发布）'
  ]
  Object.assign(draftModal, { open: true, title, docType: 'FAQ', content: lines.join('\n'), saving: false, error: '' })
}
function closeDraftModal() {
  if (draftModal.saving) return
  draftModal.open = false
}
async function saveDraft() {
  const title = (draftModal.title || '').trim()
  const content = draftModal.content || ''
  if (title.length < 1 || title.length > 150) { draftModal.error = '文档标题长度需为 1-150 字'; return }
  if (!content.trim()) { draftModal.error = '文档正文不能为空'; return }
  if (content.length > 50000) { draftModal.error = '文档正文长度不能超过 50000 字'; return }
  draftModal.error = ''
  draftModal.saving = true
  try {
    const res = await http.post('/admin/kb/documents', { title, docType: draftModal.docType, content })
    draftModal.open = false
    lastDraft.value = { documentId: res.documentId, title: title, versionNo: res.versionNo }
    toast(`已保存为知识库草稿（文档 #${res.documentId}，DRAFT 未发布），请到知识库管理校对后发布`, 'success', 4200)
  } catch (e) {
    draftModal.error = e.message || '保存为知识库草稿失败'
    toastError(e, '保存为知识库草稿失败')
  } finally { draftModal.saving = false }
}

onMounted(search)
</script>
