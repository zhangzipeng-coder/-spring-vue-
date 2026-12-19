<template>
  <div>
    <div class="admin-page-head">
      <div>
        <h2>任务中心</h2>
        <div class="sub">查看推荐计算、离线评测与知识库索引构建等后台任务的执行状态、参数、结果与错误信息；支持手动触发推荐任务</div>
      </div>
      <span class="pill-soft"><Icon name="server" :size="12" /> 任务日志持久化于 job_execution</span>
    </div>

    <div class="job-summary">
      <div class="kpi-mini"><span><Icon name="loader" :size="13" />运行中</span><b>{{ counts.RUNNING === null ? '—' : counts.RUNNING }}<small>同类型任务互斥</small></b></div>
      <div class="kpi-mini"><span><Icon name="check-circle" :size="13" />已成功</span><b>{{ counts.SUCCESS === null ? '—' : counts.SUCCESS }}<small>含定时与手动触发</small></b></div>
      <div class="kpi-mini"><span><Icon name="alert-circle" :size="13" />已失败</span><b>{{ counts.FAILED === null ? '—' : counts.FAILED }}<small>可查看错误后重试</small></b></div>
      <div class="kpi-mini"><span><Icon name="database" :size="13" />任务总数</span><b>{{ counts.ALL === null ? '—' : counts.ALL }}<small>全部历史记录</small></b></div>
    </div>

    <section class="panel mb-16">
      <div class="panel__head">
        <div>
          <h3><Icon name="zap" :size="17" /> 手动触发任务</h3>
          <div class="caption" style="margin-top:2px">触发后任务异步执行并立即出现在列表中；同一任务类型同一时刻仅允许一个 RUNNING，重复触发返回冲突提示</div>
        </div>
        <span class="badge badge--brand badge--sm"><Icon name="info" :size="12" /> 推荐任务</span>
      </div>
      <div class="panel__body">
        <div class="job-trigger-grid">
          <button v-for="j in TRIGGER_JOBS" :key="j.type" class="job-trigger" type="button" :disabled="!!triggering" @click="triggerJob(j.type)">
            <span class="job-trigger__ic"><Icon :name="triggering === j.type ? 'loader' : j.icon" :size="17" :cls="triggering === j.type ? 'spin' : ''" /></span>
            <div class="grow"><b>{{ j.label }}</b><span>{{ j.type }}</span></div>
            <Icon name="play" :size="15" cls="go" />
          </button>
        </div>
        <div class="hint mt-12">知识库版本构建（KB_BUILD）由知识库管理页「发布」触发；商品资料同步（KB_PRODUCT_SYNC）在知识库管理页手动触发或每日 04:00 定时执行。列表在存在运行中任务时每 4 秒自动刷新。</div>
        <div v-if="lastJob" class="alert alert--success mt-12" style="padding:10px 12px">
          <Icon name="check-circle" :size="16" />
          <div class="flex-1 text-sm">已提交 {{ lastJob.jobType }} 任务（任务 ID {{ lastJob.jobId }}），正在异步执行，列表将自动刷新。</div>
        </div>
      </div>
    </section>

    <div class="admin-toolbar">
      <div class="admin-toolbar__left filter-pills">
        <button v-for="f in STATUS_FILTERS" :key="f.key" class="pill" :class="{ 'is-active': filters.status === f.key }" type="button" style="height:32px;font-size:12.5px" @click="setStatus(f.key)">
          {{ f.label }}<span class="count">{{ counts[f.countKey] === null ? '—' : counts[f.countKey] }}</span>
        </button>
      </div>
      <div class="row gap-8 items-center flex-wrap">
        <select v-model="filters.jobType" class="select select--sm" style="width:190px" aria-label="按任务类型筛选" @change="search">
          <option value="">全部任务类型</option>
          <option v-for="(m, k) in JOB_TYPES" :key="k" :value="k">{{ k }} · {{ m.label }}</option>
        </select>
        <button class="btn btn-outline btn-sm" type="button" :disabled="loading" @click="load"><Icon name="refresh" :size="15" :cls="loading ? 'spin' : ''" />刷新列表</button>
      </div>
    </div>

    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" type="button" @click="load">重试</button></div>

    <div class="admin-table-card">
      <div class="table-scroll">
        <table class="table">
          <thead>
            <tr><th>任务 ID</th><th>任务类型</th><th>状态</th><th>触发人</th><th>开始时间</th><th>结束时间 / 耗时</th><th>结果 / 错误摘要</th><th>操作</th></tr>
          </thead>
          <tbody>
            <tr v-if="loading && !list.length"><td colspan="8" class="text-center text-muted" style="padding:30px">加载中…</td></tr>
            <tr v-else-if="!list.length"><td colspan="8"><div class="empty" style="padding:36px 20px"><div class="empty__art"><Icon name="server" :size="34" /></div><h4>没有符合条件的任务</h4><p>切换状态或任务类型筛选试试，或在上方手动触发一个推荐任务。</p></div></td></tr>
            <template v-else>
              <tr v-for="j in list" :key="j.id">
                <td><span class="mono" style="font-size:12px">#{{ j.id }}</span></td>
                <td>
                  <span class="job-type"><Icon :name="jobMeta(j.jobType).icon" :size="13" />{{ j.jobType }}</span>
                  <div class="cell-sub" style="margin-top:3px">{{ jobMeta(j.jobType).label }}</div>
                </td>
                <td>
                  <span class="badge badge--sm" :class="statusBadge(j.status)"><span class="dot"></span>{{ statusLabel(j.status) }}</span>
                </td>
                <td>
                  <span v-if="j.triggeredBy" class="badge badge--brand badge--sm">手动触发</span>
                  <span v-else class="badge badge--gray badge--sm"><Icon name="clock" :size="11" /> 系统定时</span>
                  <div class="cell-sub" style="margin-top:3px">{{ j.triggeredBy ? '管理员 #' + j.triggeredBy : '调度器' }}</div>
                </td>
                <td class="num text-xs">{{ fmtDate(j.startedAt) }}</td>
                <td>
                  <div class="num text-xs">{{ j.finishedAt ? fmtDate(j.finishedAt) : '—' }}</div>
                  <div class="cell-sub">耗时 {{ fmtDuration(j.durationMs) }}</div>
                </td>
                <td>
                  <span v-if="j.errorMessage" class="text-xs" style="color:var(--rose-600);line-height:1.5">{{ truncate(j.errorMessage, 52) }}</span>
                  <span v-else-if="j.status === 'RUNNING'" class="text-xs text-muted">执行中，稍后自动刷新…</span>
                  <span v-else class="mono text-xs text-muted">{{ summarizeResult(j.result) }}</span>
                </td>
                <td>
                  <div class="table-actions">
                    <button class="link-btn" type="button" @click="openDetail(j.id)">查看详情</button>
                    <button v-if="j.status === 'FAILED' && jobMeta(j.jobType).triggerable" class="link-btn" type="button" :disabled="!!triggering" @click="triggerJob(j.jobType)"><Icon name="refresh" :size="14" />重试</button>
                  </div>
                </td>
              </tr>
            </template>
          </tbody>
        </table>
      </div>
      <div class="admin-table-foot">
        <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />
        <span class="pill-soft"><Icon name="info" :size="12" /> 应用重启时遗留的 RUNNING 任务会自动标记为失败</span>
      </div>
    </div>

    <Modal :open="detailModal.open" :title="detailModal.data ? '任务详情 · #' + detailModal.data.id + ' · ' + detailModal.data.jobType : '任务详情'" :sub="detailModal.data ? jobMeta(detailModal.data.jobType).label + ' — ' + jobMeta(detailModal.data.jobType).desc : ''" size="lg" @close="closeDetail">
      <div v-if="detailModal.loading && !detailModal.data" class="text-sm text-muted" style="padding:20px 0">正在加载任务详情…</div>
      <div v-else-if="detailModal.error" class="alert alert--danger"><Icon name="alert-triangle" :size="17" /><div class="flex-1">{{ detailModal.error }}</div><button class="link-btn" type="button" @click="reloadDetail">重试</button></div>
      <template v-else-if="detailModal.data">
        <div class="row gap-8 wrap items-center mb-12">
          <span class="badge" :class="statusBadge(detailModal.data.status)"><span class="dot"></span>{{ statusLabel(detailModal.data.status) }}</span>
          <span class="job-type"><Icon :name="jobMeta(detailModal.data.jobType).icon" :size="13" />{{ detailModal.data.jobType }}</span>
          <span class="badge badge--outline">{{ detailModal.data.triggeredBy ? '手动触发' : '系统定时' }}</span>
        </div>
        <dl class="kv mb-16">
          <dt>任务 ID</dt><dd class="mono">#{{ detailModal.data.id }}</dd>
          <dt>触发人</dt><dd>{{ detailModal.data.triggeredBy ? '管理员 #' + detailModal.data.triggeredBy : '系统定时调度' }}</dd>
          <dt>开始时间</dt><dd class="num">{{ fmtDate(detailModal.data.startedAt) }}</dd>
          <dt>结束时间</dt><dd class="num">{{ detailModal.data.finishedAt ? fmtDate(detailModal.data.finishedAt) : '尚未结束' }}</dd>
          <dt>耗时</dt><dd class="num">{{ fmtDuration(detailModal.data.durationMs) }}</dd>
        </dl>
        <div v-if="detailModal.data.errorMessage" class="alert alert--danger mb-16">
          <Icon name="alert-triangle" :size="17" />
          <div class="flex-1"><b>错误信息：</b>{{ detailModal.data.errorMessage }}</div>
        </div>
        <div class="qd-block">
          <div class="qd-label"><Icon name="sliders" :size="14" />执行参数（JSON）</div>
          <div class="job-result-pre">{{ pretty(detailModal.data.params) }}</div>
        </div>
        <div class="qd-block">
          <div class="qd-label"><Icon name="file-text" :size="14" />执行结果（JSON）</div>
          <div v-if="detailModal.data.result" class="job-result-pre">{{ pretty(detailModal.data.result) }}</div>
          <div v-else class="note">{{ detailModal.data.status === 'RUNNING' ? '任务仍在执行，完成后此处会展示结果摘要。' : '该任务没有返回结果数据。' }}</div>
        </div>
        <div v-if="detailModal.data.status === 'FAILED' && !jobMeta(detailModal.data.jobType).triggerable" class="hint mt-12">该任务类型由知识库管理页触发，如需重试请前往「知识库管理」重新发布或触发商品资料同步。</div>
      </template>
      <template #foot>
        <button class="btn btn-outline" type="button" @click="closeDetail">关闭</button>
        <button v-if="detailModal.data && detailModal.data.status === 'FAILED' && jobMeta(detailModal.data.jobType).triggerable" class="btn btn-primary" type="button" :disabled="!!triggering" @click="retryFromDetail">
          <Icon :name="triggering ? 'loader' : 'refresh'" :size="16" :cls="triggering ? 'spin' : ''" />重新执行
        </button>
      </template>
    </Modal>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const JOB_TYPES = {
  REC_STAT: { label: '时效热度统计', desc: '重算商品时效热度分，每 5 分钟定时执行', icon: 'flame', triggerable: true },
  REC_SIMILARITY: { label: '物品相似度计算', desc: '重算 ItemCF 与内容相似度，每日 02:30 定时执行', icon: 'share', triggerable: true },
  REC_PROFILE_FULL: { label: '全量用户画像', desc: '重建全部用户画像与阶段，每日 03:00 定时执行', icon: 'users', triggerable: true },
  REC_EVAL: { label: '离线评测', desc: '按时间切分运行 5 种算法对比评测，每周日 03:30 定时执行', icon: 'bar-chart', triggerable: true },
  KB_BUILD: { label: '知识库版本构建', desc: '由知识库管理页发布版本触发，完成分块与向量化', icon: 'book', triggerable: false },
  KB_PRODUCT_SYNC: { label: '商品资料同步', desc: '同步商品静态资料到知识库，知识库管理页手动触发或每日 04:00 定时执行', icon: 'package', triggerable: false }
}
const TRIGGER_JOBS = ['REC_STAT', 'REC_SIMILARITY', 'REC_PROFILE_FULL', 'REC_EVAL'].map(type => ({ type, ...JOB_TYPES[type] }))
const STATUS_FILTERS = [
  { key: '', label: '全部', countKey: 'ALL' },
  { key: 'RUNNING', label: '运行中', countKey: 'RUNNING' },
  { key: 'SUCCESS', label: '成功', countKey: 'SUCCESS' },
  { key: 'FAILED', label: '失败', countKey: 'FAILED' }
]
const jobMeta = t => JOB_TYPES[t] || { label: '后台任务', desc: '系统任务', icon: 'zap', triggerable: false }
const statusBadge = s => ({ RUNNING: 'badge--sky', SUCCESS: 'badge--green', FAILED: 'badge--rose' }[s] || 'badge--gray')

function fmtDuration(ms) {
  if (ms === null || ms === undefined) return '—'
  const n = Number(ms)
  if (n < 1000) return `${n} ms`
  if (n < 60000) return `${(n / 1000).toFixed(1)} s`
  return `${Math.floor(n / 60000)} 分 ${Math.round((n % 60000) / 1000)} 秒`
}
function truncate(s, n) {
  const str = String(s || '')
  return str.length > n ? str.slice(0, n) + '…' : str
}
function summarizeResult(r) {
  if (!r) return '—'
  let s
  try { s = JSON.stringify(r) } catch (e) { s = String(r) }
  return s.length > 56 ? s.slice(0, 56) + '…' : s
}
function pretty(v) {
  if (v === null || v === undefined) return '—'
  try { return JSON.stringify(v, null, 2) } catch (e) { return String(v) }
}

const filters = reactive({ jobType: '', status: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const loading = ref(false)
const error = ref('')
const counts = reactive({ ALL: null, RUNNING: null, SUCCESS: null, FAILED: null })
const triggering = ref('')
const lastJob = ref(null)

const detailModal = reactive({ open: false, loading: false, data: null, error: '' })
const running = computed(() => (counts.RUNNING || 0) > 0 || list.value.some(j => j.status === 'RUNNING'))

async function fetchList() {
  const params = { page: page.value, size }
  if (filters.jobType) params.jobType = filters.jobType
  if (filters.status) params.status = filters.status
  const data = await http.get('/admin/jobs', { params })
  list.value = data.list || []
  total.value = data.total || 0
}
async function loadCounts() {
  try {
    const keys = ['RUNNING', 'SUCCESS', 'FAILED']
    const [all, ...rest] = await Promise.all([
      http.get('/admin/jobs', { params: { page: 1, size: 1 } }),
      ...keys.map(s => http.get('/admin/jobs', { params: { status: s, page: 1, size: 1 } }))
    ])
    counts.ALL = all.total || 0
    keys.forEach((s, i) => { counts[s] = rest[i].total || 0 })
  } catch (e) { /* 统计失败不阻断列表 */ }
}
async function load() {
  error.value = ''
  loading.value = true
  try {
    await Promise.all([fetchList(), loadCounts()])
  } catch (e) { error.value = e.message || '任务列表加载失败' } finally { loading.value = false }
}
function search() { page.value = 1; load() }
function setStatus(key) {
  if (filters.status === key) return
  filters.status = key
  search()
}

async function triggerJob(jobType) {
  if (triggering.value) return
  triggering.value = jobType
  try {
    const res = await http.post('/admin/rec/jobs', { jobType })
    lastJob.value = res
    toast(`任务已提交：${jobType}（任务 ID ${res.jobId}），正在异步执行`, 'success', 3400)
    if (detailModal.open) { detailModal.open = false; detailModal.data = null }
    page.value = 1
    await load()
  } catch (e) { toastError(e, '任务触发失败') } finally { triggering.value = '' }
}

async function openDetail(id) {
  detailModal.open = true
  detailModal.data = null
  detailModal.error = ''
  detailModal.loading = true
  try {
    detailModal.data = await http.get(`/admin/jobs/${id}`)
  } catch (e) { detailModal.error = e.message || '任务详情加载失败' } finally { detailModal.loading = false }
}
async function reloadDetail() {
  const id = detailModal.data?.id
  if (!id) return
  detailModal.loading = true
  detailModal.error = ''
  try { detailModal.data = await http.get(`/admin/jobs/${id}`) } catch (e) { detailModal.error = e.message || '任务详情加载失败' } finally { detailModal.loading = false }
}
function closeDetail() {
  detailModal.open = false
  detailModal.data = null
  detailModal.error = ''
}
function retryFromDetail() {
  const d = detailModal.data
  if (!d) return
  triggerJob(d.jobType)
}

let pollTimer = null
async function silentRefresh() {
  try {
    await Promise.all([fetchList(), loadCounts()])
    if (detailModal.open && detailModal.data && detailModal.data.status === 'RUNNING') {
      detailModal.data = await http.get(`/admin/jobs/${detailModal.data.id}`)
    }
  } catch (e) { /* 静默刷新失败忽略 */ }
}

onMounted(() => {
  load()
  pollTimer = setInterval(() => {
    if (!loading.value && running.value) silentRefresh()
  }, 4000)
})
onBeforeUnmount(() => { if (pollTimer) { clearInterval(pollTimer); pollTimer = null } })
</script>
