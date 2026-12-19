<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">我的订单</span></nav>
    <div class="page-title-row">
      <div><h1>我的订单</h1><div class="sub">查看订单状态、物流与时间线，支持模拟支付、取消、确认收货与评价</div></div>
      <RouterLink class="link-btn" to="/products"><Icon name="shopping-bag" :size="15" />继续购物</RouterLink>
    </div>
    <div class="card mb-16">
      <div class="panel__body" style="padding:0 18px">
        <div class="tabs" style="border-bottom:0">
          <button v-for="t in tabs" :key="t.value" class="tab" :class="{ 'is-active': tab === t.value }" type="button" @click="switchTab(t.value)">{{ t.label }}</button>
        </div>
      </div>
    </div>
    <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:65%"></div></div>
    <div v-else-if="error" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <EmptyState v-else-if="!orders.length" icon="receipt" :title="tab === 'ALL' ? '还没有订单' : '该状态下暂无订单'" desc="完成一次下单后，可以在这里查看完整的订单状态与时间线。">
      <RouterLink class="btn btn-primary btn-sm mt-8" to="/products">去挑选商品</RouterLink>
    </EmptyState>
    <template v-else>
      <div v-for="o in orders" :key="o.id" class="card" style="margin-bottom:16px;overflow:hidden">
        <div class="flex items-center justify-between gap-12 flex-wrap" style="padding:14px 18px;background:var(--surface-soft);border-bottom:1px solid var(--line-soft)">
          <div class="flex items-center gap-12 flex-wrap">
            <span class="badge" :class="badgeClass(o.status)"><span class="dot"></span>{{ statusLabel(o.status) }}</span>
            <span class="text-sm fw-600" style="font-family:var(--font-mono)">{{ o.orderNo }}</span>
            <span class="text-xs text-muted">下单时间 {{ fmtDate(o.createdAt) }}</span>
          </div>
          <span class="text-xs text-muted">共 {{ o.itemCount }} 件商品</span>
        </div>
        <div style="padding:14px 18px;display:flex;gap:16px;align-items:center;cursor:pointer" @click="router.push('/orders/' + o.id)">
          <div class="flex-1" style="display:flex;flex-direction:column;gap:10px;min-width:0">
            <div v-for="it in o.itemsPreview" :key="it.productId" class="flex items-center gap-12">
              <img :src="it.productImage" :alt="it.productName" style="width:54px;height:54px;border-radius:11px;object-fit:cover;border:1px solid var(--line-soft);flex:none" />
              <div class="flex-1"><div class="text-sm fw-600">{{ it.productName }}</div><div class="text-xs text-muted mt-8">¥{{ fmtMoney(it.price) }} × {{ it.quantity }}</div></div>
            </div>
          </div>
          <div class="text-right" style="flex:none">
            <div class="text-xs text-muted">订单金额</div>
            <div class="price" style="font-size:19px"><span class="sym">¥</span>{{ fmtMoney(o.totalAmount) }}</div>
          </div>
        </div>
        <div class="flex items-center justify-between gap-12 flex-wrap" style="padding:12px 18px;border-top:1px solid var(--line-soft)">
          <span class="text-xs text-muted">{{ statusHint(o.status) }}</span>
          <div class="flex gap-8 flex-wrap">
            <button class="btn btn-outline btn-sm" type="button" @click="router.push('/orders/' + o.id)">查看详情</button>
            <button v-for="a in o.actions" :key="a" class="btn btn-sm" :class="a === 'PAY' ? 'btn-primary' : (a === 'CANCEL' ? 'btn-danger-soft' : 'btn-soft')" type="button" @click="handleAction(o, a)">
              <Icon :name="actionIcon(a)" :size="15" />{{ orderActionsLabel(a) }}
            </button>
          </div>
        </div>
      </div>
      <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />
    </template>

    <Modal :open="!!confirmState" :title="confirmState?.title || ''" @close="confirmState = null">
      <p class="text-sm" style="line-height:1.8;color:var(--ink-600)">{{ confirmState?.text }}</p>
      <div v-if="confirmState?.withReason" class="field mt-12"><label class="label">取消原因（选填，最多 200 字）</label><textarea v-model="confirmState.reason" class="textarea" maxlength="200" placeholder="告诉客服取消原因，便于改进服务"></textarea></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="confirmState = null">再想想</button><button class="btn" :class="confirmState?.danger ? 'btn-danger' : 'btn-primary'" type="button" :disabled="acting" @click="runConfirm"><Icon v-if="acting" name="loader" :size="16" cls="spin" />{{ confirmState?.okText || '确认' }}</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import EmptyState from '../../components/EmptyState.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { statusLabel, fmtDate, fmtMoney, orderActionsLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const router = useRouter()
const tabs = [{ value: 'ALL', label: '全部' }, { value: 'PENDING_PAYMENT', label: '待支付' }, { value: 'PAID', label: '待发货' }, { value: 'SHIPPED', label: '待收货' }, { value: 'COMPLETED', label: '已完成' }, { value: 'CANCELLED', label: '已取消' }]
const tab = ref('ALL')
const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = 5
const loading = ref(true)
const error = ref('')
const confirmState = ref(null)
const acting = ref(false)

const badgeClass = s => ({ PENDING_PAYMENT: 'badge--yellow', PAID: 'badge--sky', SHIPPED: 'badge--brand', COMPLETED: 'badge--green', CANCELLED: 'badge--gray' }[s] || '')
const statusHint = s => ({ PENDING_PAYMENT: '请在 30 分钟内完成模拟支付，超时订单将自动取消并回补库存', PAID: '已模拟支付成功，等待管理员发货；发货前可取消订单（模拟退款）', SHIPPED: '商品已发出，收到后请确认收货', COMPLETED: '交易已完成，可为未评价的订单项提交评价', CANCELLED: '订单已取消，占用的库存已回补' }[s] || '')
const actionIcon = a => ({ PAY: 'credit-card', CANCEL: 'x-circle', CONFIRM: 'check-circle', REVIEW: 'star' }[a] || 'arrow-right')

function switchTab(v) { tab.value = v; page.value = 1; load() }
async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = { page: page.value, size }
    if (tab.value !== 'ALL') params.status = tab.value
    const data = await http.get('/orders', { params })
    orders.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '订单加载失败' } finally { loading.value = false }
}
async function handleAction(o, action) {
  if (action === 'PAY') {
    confirmState.value = { title: '确认模拟支付', text: `即将为订单 ${o.orderNo} 完成模拟支付，应付金额 ¥${fmtMoney(o.totalAmount)}。本系统不接入真实支付渠道，不会产生真实扣款。`, okText: '确认模拟支付', run: async () => { await http.post(`/orders/${o.id}/pay`); toast('模拟支付成功', 'success'); router.push('/orders/' + o.id) } }
  } else if (action === 'CANCEL') {
    confirmState.value = { title: '取消订单', text: o.status === 'PAID' ? '该订单已支付但尚未发货，取消后将回补库存并回退销量，状态日志会记录“模拟退款”。' : '确定取消该待支付订单吗？取消后占用的库存会立即回补。', okText: '确认取消订单', danger: true, withReason: true, reason: '', run: async () => { await http.post(`/orders/${o.id}/cancel`, { reason: confirmState.value.reason || null }); toast('订单已取消', 'success'); await load() } }
  } else if (action === 'CONFIRM') {
    confirmState.value = { title: '确认收货', text: '请确认已收到商品且外观、数量无误。确认收货后订单将变为已完成，不可再取消，并可对订单项进行评价。', okText: '确认收货', run: async () => { await http.post(`/orders/${o.id}/confirm`); toast('已确认收货', 'success'); await load() } }
  } else if (action === 'REVIEW') {
    router.push({ path: '/orders/' + o.id, query: { review: '1' } })
  }
}
async function runConfirm() {
  if (!confirmState.value?.run) return
  acting.value = true
  try {
    await confirmState.value.run()
    confirmState.value = null
  } catch (e) { toastError(e); if (e.code === 'ORDER_STATUS_INVALID') await load() } finally { acting.value = false }
}
onMounted(load)
</script>
