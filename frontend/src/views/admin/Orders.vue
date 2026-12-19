<template>
  <div>
    <div class="admin-page-head">
      <div><h2>订单管理</h2><div class="sub">支持按订单号、用户名、状态与创建日期筛选；仅待发货订单可发货，待支付/已支付未发货订单可取消</div></div>
    </div>
    <div class="panel mb-16"><div class="panel__body" style="padding:14px 18px">
      <div class="toolbar-row">
        <div class="flex gap-8 items-center flex-wrap">
          <input v-model.trim="filters.orderNo" class="input input--sm" style="width:190px" placeholder="订单号" @keyup.enter="search" />
          <input v-model.trim="filters.username" class="input input--sm" style="width:140px" placeholder="用户名" @keyup.enter="search" />
          <select v-model="filters.status" class="select select--sm" style="width:120px" @change="search"><option value="">全部状态</option><option v-for="s in statuses" :key="s" :value="s">{{ statusLabel(s) }}</option></select>
          <input v-model="filters.createdFrom" class="input input--sm" type="date" style="width:142px" />
          <span class="text-muted">至</span>
          <input v-model="filters.createdTo" class="input input--sm" type="date" style="width:142px" />
          <button class="btn btn-primary btn-sm" type="button" @click="search"><Icon name="search" :size="15" />查询</button>
          <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        </div>
        <span class="text-xs text-muted">共 {{ total }} 笔订单</span>
      </div>
    </div></div>
    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <div class="table-wrap">
      <div class="table-scroll"><table class="table">
        <thead><tr><th>订单号</th><th>用户</th><th>状态</th><th class="col-num">金额</th><th class="col-num">件数</th><th>收货人</th><th>下单 / 支付时间</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="8" class="text-center text-muted" style="padding:28px">加载中…</td></tr>
          <tr v-else-if="!list.length"><td colspan="8"><div class="empty" style="padding:30px"><p>没有符合条件的订单</p></div></td></tr>
          <template v-else>
            <tr v-for="o in list" :key="o.id">
              <td><span class="fw-600" style="font-family:var(--font-mono);font-size:12.5px">{{ o.orderNo }}</span><div class="cell-sub">ID {{ o.id }}</div></td>
              <td><div class="fw-600 text-sm">{{ o.username }}</div><div class="cell-sub">UID {{ o.userId }}</div></td>
              <td><span class="badge" :class="statusClass(o.status)"><span class="dot"></span>{{ statusLabel(o.status) }}</span></td>
              <td class="col-num fw-600">¥{{ fmtMoney(o.totalAmount) }}</td>
              <td class="col-num">{{ o.itemCount }}</td>
              <td>{{ o.receiverName }}</td>
              <td><div class="text-xs">{{ fmtDate(o.createdAt) }}</div><div class="cell-sub">支付：{{ fmtDate(o.paidAt) }}</div></td>
              <td><div class="table-actions">
                <button class="link-btn" type="button" @click="openDetail(o.id)"><Icon name="eye" :size="14" />详情</button>
                <button v-if="o.status === 'PAID'" class="link-btn" type="button" @click="openShip(o)">发货</button>
                <button v-if="['PENDING_PAYMENT', 'PAID'].includes(o.status)" class="link-btn danger" type="button" @click="openCancel(o)">取消</button>
              </div></td>
            </tr>
          </template>
        </tbody>
      </table></div>
    </div>
    <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />

    <Modal :open="detailOpen" :title="detail ? '订单详情 ' + detail.orderNo : '订单详情'" size="xl" @close="detailOpen = false">
      <div v-if="detailLoading" class="text-sm text-muted">加载中…</div>
      <template v-else-if="detail">
        <div class="flex items-center justify-between gap-12 flex-wrap mb-16">
          <div class="flex items-center gap-8 flex-wrap"><span class="badge" :class="statusClass(detail.status)"><span class="dot"></span>{{ statusLabel(detail.status) }}</span><span class="text-sm text-muted">用户：{{ detail.user?.nickname }}（@{{ detail.user?.username }}，UID {{ detail.user?.id }}）</span></div>
          <div class="flex gap-8">
            <button v-if="detail.status === 'PAID'" class="btn btn-primary btn-sm" type="button" @click="openShip(detail)"><Icon name="truck" :size="15" />发货</button>
            <button v-if="['PENDING_PAYMENT', 'PAID'].includes(detail.status)" class="btn btn-danger-soft btn-sm" type="button" @click="openCancel(detail)"><Icon name="x-circle" :size="15" />取消订单</button>
          </div>
        </div>
        <div class="two-col mb-16">
          <div class="card card-pad-sm"><h4 class="fw-600 mb-8">收货与物流</h4><div class="kv" style="grid-template-columns:82px minmax(0,1fr);font-size:12.5px">
            <span class="text-muted">收货人</span><span>{{ detail.receiverName }} · {{ detail.receiverPhone }}</span>
            <span class="text-muted">收货地址</span><span>{{ detail.receiverAddress }}</span>
            <span class="text-muted">物流公司</span><span>{{ detail.shippingCompany || '—' }}</span>
            <span class="text-muted">运单号</span><span style="font-family:var(--font-mono)">{{ detail.trackingNo || '—' }}</span>
            <span class="text-muted">买家备注</span><span>{{ detail.remark || '无' }}</span>
            <span v-if="detail.cancelReason" class="text-muted">取消原因</span><span v-if="detail.cancelReason">{{ detail.cancelReason }}</span>
          </div></div>
          <div class="card card-pad-sm"><h4 class="fw-600 mb-8">关键时间</h4><div class="kv" style="grid-template-columns:82px minmax(0,1fr);font-size:12.5px">
            <span class="text-muted">创建时间</span><span>{{ fmtDate(detail.createdAt) }}</span>
            <span class="text-muted">支付截止</span><span>{{ fmtDate(detail.expiresAt) }}</span>
            <span class="text-muted">支付时间</span><span>{{ fmtDate(detail.paidAt) }}</span>
            <span class="text-muted">发货时间</span><span>{{ fmtDate(detail.shippedAt) }}</span>
            <span class="text-muted">完成时间</span><span>{{ fmtDate(detail.completedAt) }}</span>
            <span class="text-muted">取消时间</span><span>{{ fmtDate(detail.cancelledAt) }}</span>
          </div></div>
        </div>
        <h4 class="fw-600 mb-8">商品清单</h4>
        <div class="table-wrap mb-16"><table class="table"><thead><tr><th>商品</th><th class="col-num">单价</th><th class="col-num">数量</th><th class="col-num">小计</th><th>评价</th></tr></thead><tbody>
          <tr v-for="it in detail.items" :key="it.id"><td><div class="table-product"><span class="table-product__img"><img :src="it.productImage" :alt="it.productName" /></span><div><div class="cell-main">{{ it.productName }}</div><div class="cell-sub">商品 ID {{ it.productId }} · 分类 {{ it.categoryId }}</div></div></div></td><td class="col-num">¥{{ fmtMoney(it.price) }}</td><td class="col-num">{{ it.quantity }}</td><td class="col-num">¥{{ fmtMoney(it.subtotal) }}</td><td><span class="badge" :class="it.reviewed ? 'badge--green' : 'badge--gray'" style="height:22px;font-size:11px">{{ it.reviewed ? '已评价 #' + it.reviewId : '未评价' }}</span></td></tr>
          <tr><td colspan="3" class="text-right fw-600">订单总额</td><td class="col-num"><b class="price">¥{{ fmtMoney(detail.totalAmount) }}</b></td><td></td></tr>
        </tbody></table></div>
        <h4 class="fw-600 mb-8">状态时间线</h4>
        <div class="timeline">
          <div v-for="(l, i) in detail.statusLogs" :key="i" class="timeline__item" :class="i === detail.statusLogs.length - 1 ? 'is-active' : 'is-done'"><span class="timeline__dot"></span><div class="timeline__title">{{ statusLabel(l.toStatus) }} <span class="text-xs text-muted" style="font-weight:400">· {{ l.operatorType }}</span></div><div class="timeline__desc">{{ l.remark || '状态更新' }}</div><div class="timeline__time">{{ fmtDate(l.createdAt) }}</div></div>
        </div>
      </template>
    </Modal>

    <Modal :open="shipState.open" title="订单发货" :sub="shipState.order ? shipState.order.orderNo : ''" @close="shipState.open = false">
      <div class="form-grid">
        <div class="field"><label class="label">物流公司（1-50 字）</label><input v-model.trim="shipState.shippingCompany" class="input" maxlength="50" placeholder="如 顺丰速运" /></div>
        <div class="field"><label class="label">运单号（1-64 字）</label><input v-model.trim="shipState.trackingNo" class="input" maxlength="64" placeholder="如 SF1234567890" /></div>
      </div>
      <div class="hint mt-8">系统不校验物流真实性，也不提供真实承运商轨迹；发货后用户可在订单详情看到物流公司与运单号。</div>
      <div v-if="shipState.error" class="alert alert--danger mt-12" style="padding:9px 11px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>{{ shipState.error }}</div></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="shipState.open = false">取消</button><button class="btn btn-primary" type="button" :disabled="shipState.saving" @click="submitShip"><Icon v-if="shipState.saving" name="loader" :size="16" cls="spin" />确认发货</button></template>
    </Modal>

    <Modal :open="cancelState.open" title="取消订单" :sub="cancelState.order ? cancelState.order.orderNo : ''" @close="cancelState.open = false">
      <p class="text-sm" style="line-height:1.8">{{ cancelState.order?.status === 'PAID' ? '该订单已支付但尚未发货，取消后将回补库存并回退销量，状态日志会记录“模拟退款”。' : '该订单为待支付状态，取消后将回补占用的库存。' }} 管理员必须填写取消原因。</p>
      <div class="field mt-12"><label class="label">取消原因（1-200 字，必填）</label><textarea v-model="cancelState.reason" class="textarea" maxlength="200" placeholder="例如：库存盘点异常 / 用户协商取消"></textarea></div>
      <div v-if="cancelState.error" class="alert alert--danger mt-12" style="padding:9px 11px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>{{ cancelState.error }}</div></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="cancelState.open = false">再想想</button><button class="btn btn-danger" type="button" :disabled="cancelState.saving" @click="submitCancel"><Icon v-if="cancelState.saving" name="loader" :size="16" cls="spin" />确认取消订单</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, fmtMoney, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const statuses = ['PENDING_PAYMENT', 'PAID', 'SHIPPED', 'COMPLETED', 'CANCELLED']
const filters = reactive({ orderNo: '', username: '', status: '', createdFrom: '', createdTo: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const loading = ref(false)
const error = ref('')
const detailOpen = ref(false)
const detailLoading = ref(false)
const detail = ref(null)
const shipState = reactive({ open: false, order: null, shippingCompany: '', trackingNo: '', saving: false, error: '' })
const cancelState = reactive({ open: false, order: null, reason: '', saving: false, error: '' })
const statusClass = s => ({ PENDING_PAYMENT: 'badge--yellow', PAID: 'badge--sky', SHIPPED: 'badge--brand', COMPLETED: 'badge--green', CANCELLED: 'badge--gray' }[s] || '')

async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = { page: page.value, size }
    for (const k of ['orderNo', 'username', 'status', 'createdFrom', 'createdTo']) if (filters[k]) params[k] = filters[k]
    const data = await http.get('/admin/orders', { params })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '订单列表加载失败' } finally { loading.value = false }
}
function search() { page.value = 1; load() }
function reset() { Object.assign(filters, { orderNo: '', username: '', status: '', createdFrom: '', createdTo: '' }); search() }
async function openDetail(id) {
  detailOpen.value = true
  detailLoading.value = true
  detail.value = null
  try { detail.value = await http.get('/admin/orders/' + id) } catch (e) { toastError(e); detailOpen.value = false } finally { detailLoading.value = false }
}
function openShip(o) {
  Object.assign(shipState, { open: true, order: o, shippingCompany: '', trackingNo: '', saving: false, error: '' })
}
async function submitShip() {
  if (!shipState.shippingCompany || shipState.shippingCompany.length > 50) { shipState.error = '物流公司长度需为 1-50 字'; return }
  if (!shipState.trackingNo || shipState.trackingNo.length > 64) { shipState.error = '运单号长度需为 1-64 字'; return }
  shipState.saving = true; shipState.error = ''
  try {
    await http.put(`/admin/orders/${shipState.order.id}/ship`, { shippingCompany: shipState.shippingCompany, trackingNo: shipState.trackingNo })
    toast('发货成功，已写入状态日志', 'success')
    shipState.open = false
    await load()
    if (detail.value && detail.value.id === shipState.order.id) await openDetail(shipState.order.id)
  } catch (e) { shipState.error = e.message || '发货失败' } finally { shipState.saving = false }
}
function openCancel(o) { Object.assign(cancelState, { open: true, order: o, reason: '', saving: false, error: '' }) }
async function submitCancel() {
  if (!cancelState.reason.trim() || cancelState.reason.trim().length > 200) { cancelState.error = '取消原因长度需为 1-200 字'; return }
  cancelState.saving = true; cancelState.error = ''
  try {
    await http.put(`/admin/orders/${cancelState.order.id}/cancel`, { reason: cancelState.reason.trim() })
    toast('订单已取消，库存与销量已按规则处理', 'success')
    cancelState.open = false
    await load()
    if (detail.value && detail.value.id === cancelState.order.id) await openDetail(cancelState.order.id)
  } catch (e) { cancelState.error = e.message || '取消订单失败' } finally { cancelState.saving = false }
}
onMounted(load)
</script>
