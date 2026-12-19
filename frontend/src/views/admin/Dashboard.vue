<template>
  <div>
    <div class="admin-page-head">
      <div><h2>经营概览</h2><div class="sub">查看商城交易、推荐与 AI 客服的整体运营情况；默认统计含今天在内的最近 7 天，区间最长 90 天</div></div>
      <div class="filter-bar">
        <div class="field"><span class="label">日期</span><input v-model="range.from" class="input input--sm" type="date" style="width:148px" /><span class="text-muted">至</span><input v-model="range.to" class="input input--sm" type="date" style="width:148px" /></div>
        <button class="btn btn-primary btn-sm" type="button" :disabled="loading" @click="load"><Icon name="refresh" :size="15" :cls="loading ? 'spin' : ''" />查询</button>
      </div>
    </div>
    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <template v-if="data">
      <div class="grid-4 mb-16">
        <div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">销售额（元）</span><span class="stat-card__icon stat-card__icon--brand"><Icon name="wallet" :size="19" /></span></div><div class="stat-card__value">{{ fmtMoney(data.cards.salesAmount) }}</div><div class="stat-card__foot">区间内已支付且未取消订单（PAID / SHIPPED / COMPLETED）</div></div>
        <div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">支付订单数</span><span class="stat-card__icon stat-card__icon--sky"><Icon name="receipt" :size="19" /></span></div><div class="stat-card__value">{{ data.cards.paidOrderCount }}</div><div class="stat-card__foot">客单价 ¥{{ fmtMoney(data.cards.avgOrderAmount) }}</div></div>
        <div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">用户总数</span><span class="stat-card__icon stat-card__icon--green"><Icon name="users" :size="19" /></span></div><div class="stat-card__value">{{ fmtNumber(data.cards.userTotal) }}</div><div class="stat-card__foot">区间新增用户 {{ data.cards.newUsers }} 人</div></div>
        <div class="stat-card"><div class="stat-card__top"><span class="stat-card__label">推荐 CTR</span><span class="stat-card__icon stat-card__icon--yellow"><Icon name="target" :size="19" /></span></div><div class="stat-card__value">{{ fmtPercent(data.cards.recCtr) }}</div><div class="stat-card__foot">期间归因订单 {{ data.cards.attributedOrders }} 单 · AI 回答 {{ data.cards.aiAnswers }} 条 / 点踩 {{ data.cards.aiDownCount }} / AI 工单 {{ data.cards.aiTickets }}</div></div>
      </div>

      <div class="two-col mb-16">
        <section class="panel">
          <div class="panel__head"><h3><Icon name="bar-chart" :size="17" /> 成交趋势（按支付日）</h3><span class="text-xs text-muted">柱高表示支付订单数，悬停查看销售额</span></div>
          <div class="panel__body">
            <div v-if="!hasSales" class="empty" style="padding:30px 10px"><div class="empty__art"><Icon name="bar-chart" :size="36" /></div><h4>区间内暂无支付订单</h4><p>有订单完成模拟支付后，这里会展示每日支付订单数与销售额趋势。</p></div>
            <template v-else>
              <div class="chart-bars">
                <div v-for="d in data.salesTrend" :key="d.date" class="chart-bar-col" :title="`${d.date}：支付 ${d.paidOrderCount} 单，销售额 ¥${fmtMoney(d.salesAmount)}`">
                  <span class="chart-bar__val">{{ Number(d.salesAmount) > 0 ? '¥' + fmtMoney(d.salesAmount) : '' }}</span>
                  <div class="chart-bar" :style="{ height: Math.max(3, Math.round(Number(d.paidOrderCount) / maxPaid * 120)) + 'px' }"></div>
                  <span class="chart-bar__label">{{ d.date.slice(5) }}</span>
                </div>
              </div>
              <div class="chart-legend-row mt-12"><span><i style="background:var(--brand-500)"></i>柱高 = 支付订单数</span><span>区间销售额合计 ¥{{ fmtMoney(data.cards.salesAmount) }}</span></div>
            </template>
          </div>
        </section>
        <section class="panel">
          <div class="panel__head"><h3><Icon name="pie-chart" :size="17" /> 订单状态分布</h3><span class="text-xs text-muted">按区间内创建订单统计</span></div>
          <div class="panel__body">
            <div v-if="!orderTotal" class="empty" style="padding:30px 10px"><div class="empty__art"><Icon name="pie-chart" :size="36" /></div><h4>区间内暂无订单</h4><p>用户提交订单后，这里会展示各状态订单数量占比。</p></div>
            <template v-else>
              <div v-for="s in data.orderStatusDistribution" :key="s.status" class="mb-12">
                <div class="flex items-center justify-between text-sm mb-8"><span class="flex items-center gap-8"><span class="badge" :class="statusBadge(s.status)"><span class="dot"></span>{{ statusLabel(s.status) }}</span></span><b style="font-family:var(--font-num)">{{ s.count }} 单 · {{ ((s.count / orderTotal) * 100).toFixed(1) }}%</b></div>
                <div class="progress progress--sm"><div class="progress__bar" :style="{ width: (s.count / orderTotal * 100) + '%' }"></div></div>
              </div>
              <div class="text-xs text-muted mt-12">共 {{ orderTotal }} 笔订单；已支付取消（模拟退款）的订单计入“已取消”。</div>
            </template>
          </div>
        </section>
      </div>

      <div class="two-col mb-16">
        <section class="panel">
          <div class="panel__head"><h3><Icon name="tag" :size="17" /> 销售额 Top 5 分类</h3><span class="text-xs text-muted">按订单项分类快照聚合</span></div>
          <div class="table-scroll"><table class="table"><thead><tr><th>排名</th><th>分类</th><th class="col-num">销量</th><th class="col-num">销售额</th></tr></thead>
            <tbody>
              <tr v-for="(c, i) in data.topCategories" :key="c.categoryId"><td><span class="badge" :class="i === 0 ? 'badge--brand' : 'badge--outline'">{{ i + 1 }}</span></td><td class="cell-main">{{ c.categoryName }}</td><td class="col-num">{{ c.quantity }}</td><td class="col-num">¥{{ fmtMoney(c.salesAmount) }}</td></tr>
              <tr v-if="!data.topCategories.length"><td colspan="4"><div class="empty" style="padding:26px"><p>区间内暂无已支付商品数据</p></div></td></tr>
            </tbody></table></div>
        </section>
        <section class="panel">
          <div class="panel__head"><h3><Icon name="flame" :size="17" /> 销量 Top 5 商品</h3><span class="text-xs text-muted">按下单数量排序</span></div>
          <div class="table-scroll"><table class="table"><thead><tr><th>排名</th><th>商品</th><th class="col-num">销量</th><th class="col-num">销售额</th></tr></thead>
            <tbody>
              <tr v-for="(p, i) in data.topProducts" :key="p.productId"><td><span class="badge" :class="i === 0 ? 'badge--brand' : 'badge--outline'">{{ i + 1 }}</span></td><td class="cell-main">{{ p.productName }}</td><td class="col-num">{{ p.quantity }}</td><td class="col-num">¥{{ fmtMoney(p.salesAmount) }}</td></tr>
              <tr v-if="!data.topProducts.length"><td colspan="4"><div class="empty" style="padding:26px"><p>区间内暂无已支付商品数据</p></div></td></tr>
            </tbody></table></div>
        </section>
      </div>

      <div class="two-col">
        <section class="panel">
          <div class="panel__head"><h3><Icon name="target" :size="17" /> 推荐运营摘要</h3><RouterLink class="link-btn" to="/admin/recommend">前往推荐运营<Icon name="arrow-right" :size="14" /></RouterLink></div>
          <div class="panel__body">
            <div class="grid-3" style="gap:12px">
              <div class="card card-pad-sm"><div class="text-xs text-muted">已曝光数（可见）</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ data.recSummary.exposureCount ?? 0 }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">点击率 CTR</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.recSummary.ctr) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">推荐覆盖率</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.recSummary.coverage) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">曝光下单转化率</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.recSummary.exposureOrderCvr) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">点击下单转化率</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.recSummary.clickOrderCvr) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">类目多样性</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtRate(data.recSummary.diversity) }}</div></div>
            </div>
          </div>
        </section>
        <section class="panel">
          <div class="panel__head"><h3><Icon name="bot" :size="17" /> AI 客服摘要</h3><RouterLink class="link-btn" to="/admin/ai/quality">查看质量评测<Icon name="arrow-right" :size="14" /></RouterLink></div>
          <div class="panel__body">
            <div class="grid-3" style="gap:12px">
              <div class="card card-pad-sm"><div class="text-xs text-muted">AI 回答数</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ data.aiSummary.answerCount ?? 0 }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">点踩率</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.aiSummary.downRate) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">兜底率</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.aiSummary.fallbackRate) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">AI 转工单数</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ data.aiSummary.ticketCount ?? 0 }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">工单转化率</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtPercent(data.aiSummary.ticketConversionRate) }}</div></div>
              <div class="card card-pad-sm"><div class="text-xs text-muted">首字耗时 P95</div><div class="fw-600" style="font-size:20px;margin-top:4px">{{ fmtLatency(data.aiSummary.firstTokenMsP95) }}</div></div>
            </div>
            <div class="hint mt-12">AI 指标按消息创建时间与 Asia/Shanghai 自然日统计；模型未配置时回答数为 0 属正常现象。</div>
          </div>
        </section>
      </div>
    </template>
    <div v-else-if="loading" class="grid-4"><div v-for="i in 4" :key="i" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:55%"></div></div></div>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import http from '../../api/http'
import { fmtMoney, fmtNumber, fmtPercent, fmtRate, fmtLatency, statusLabel } from '../../utils/format'

const fmtD = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const today = new Date()
const fromDate = new Date(today.getTime() - 6 * 86400000)
const range = reactive({ from: fmtD(fromDate), to: fmtD(today) })
const data = ref(null)
const loading = ref(false)
const error = ref('')
const hasSales = computed(() => data.value && data.value.salesTrend.some(d => Number(d.paidOrderCount) > 0))
const maxPaid = computed(() => data.value ? Math.max(1, ...data.value.salesTrend.map(d => Number(d.paidOrderCount))) : 1)
const orderTotal = computed(() => data.value ? data.value.orderStatusDistribution.reduce((s, x) => s + Number(x.count), 0) : 0)
const statusBadge = s => ({ PENDING_PAYMENT: 'badge--yellow', PAID: 'badge--sky', SHIPPED: 'badge--brand', COMPLETED: 'badge--green', CANCELLED: 'badge--gray' }[s] || '')

async function load() {
  error.value = ''
  if (!range.from || !range.to) { error.value = '请选择完整的起止日期'; return }
  loading.value = true
  try {
    data.value = await http.get('/admin/dashboard/overview', { params: { from: range.from, to: range.to } })
  } catch (e) { error.value = e.message || '看板数据加载失败' } finally { loading.value = false }
}
onMounted(load)
</script>
