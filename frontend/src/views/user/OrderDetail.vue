<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/orders">我的订单</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">订单详情</span></nav>
    <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:60%"></div></div>
    <div v-else-if="error || !order" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error || '订单不存在或无权访问' }}</div><RouterLink class="link-btn" to="/orders">返回订单列表</RouterLink></div>
    <template v-else>
      <div class="card card-pad mb-16">
        <div class="flex items-center justify-between gap-12 flex-wrap">
          <div>
            <div class="flex items-center gap-12 flex-wrap">
              <span class="badge" :class="badgeClass(order.status)" style="height:28px;padding:0 12px"><span class="dot"></span>{{ statusLabel(order.status) }}</span>
              <h1 style="font-size:22px">订单 {{ order.orderNo }}</h1>
            </div>
            <div class="text-sm text-muted mt-8">{{ statusHint }}</div>
            <div v-if="route.query.created === '1' && order.status === 'PENDING_PAYMENT'" class="alert alert--brand mt-12" style="padding:10px 12px"><Icon name="info" :size="16" /><div>订单已创建并占用库存，请在 30 分钟内完成模拟支付（截止 {{ fmtDate(order.expiresAt) }}）。</div></div>
          </div>
          <div class="flex gap-8 flex-wrap">
            <button v-for="a in order.actions" :key="a" class="btn" :class="a === 'PAY' ? 'btn-primary' : (a === 'CANCEL' ? 'btn-danger-soft' : 'btn-soft')" type="button" @click="handleAction(a)">
              <Icon :name="actionIcon(a)" :size="16" />{{ orderActionsLabel(a) }}
            </button>
            <button v-if="order.status === 'PENDING_PAYMENT'" class="btn btn-outline" type="button" @click="openCancel"><Icon name="x-circle" :size="16" />取消订单</button>
          </div>
        </div>
      </div>

      <div class="two-col mb-16">
        <div class="card card-pad">
          <h3 style="font-size:16px" class="mb-12"><Icon name="truck" :size="18" style="vertical-align:-3px" /> 物流与收货信息</h3>
          <div class="kv">
            <span class="text-muted">收货人</span><span>{{ order.receiverName }} · {{ order.receiverPhone }}</span>
            <span class="text-muted">收货地址</span><span>{{ order.receiverAddress }}</span>
            <span class="text-muted">物流公司</span><span>{{ order.shippingCompany || '待发货' }}</span>
            <span class="text-muted">运单号</span><span style="font-family:var(--font-mono)">{{ order.trackingNo || '—' }}</span>
            <span class="text-muted">订单备注</span><span>{{ order.remark || '无' }}</span>
            <template v-if="order.cancelReason"><span class="text-muted">取消原因</span><span>{{ order.cancelReason === 'TIMEOUT' ? '支付超时自动取消' : order.cancelReason }}</span></template>
          </div>
        </div>
        <div class="card card-pad">
          <h3 style="font-size:16px" class="mb-12"><Icon name="clock" :size="18" style="vertical-align:-3px" /> 订单时间线</h3>
          <div class="timeline">
            <div v-for="(l, idx) in order.statusLogs" :key="idx" class="timeline__item" :class="idx === order.statusLogs.length - 1 ? 'is-active' : 'is-done'">
              <span class="timeline__dot"></span>
              <div class="timeline__title">{{ statusLabel(l.toStatus) }} <span class="text-xs text-muted" style="font-weight:400">· {{ operatorLabel(l.operatorType) }}</span></div>
              <div class="timeline__desc">{{ l.remark || '订单状态更新' }}</div>
              <div class="timeline__time">{{ fmtDate(l.createdAt) }}</div>
            </div>
          </div>
        </div>
      </div>

      <div class="card mb-16">
        <div class="panel__head"><h3>商品清单（{{ order.items.length }} 项）</h3><span class="text-xs text-muted">金额为下单时快照，不随商品调价变化</span></div>
        <div style="padding:4px 20px 12px">
          <div v-for="it in order.items" :key="it.id" class="flex items-center gap-12 flex-wrap" style="padding:14px 0;border-bottom:1px solid var(--line-soft)">
            <RouterLink :to="'/products/' + it.productId" style="width:64px;height:64px;border-radius:12px;overflow:hidden;border:1px solid var(--line-soft);flex:none"><img :src="it.productImage" :alt="it.productName" style="width:100%;height:100%;object-fit:cover" /></RouterLink>
            <div class="flex-1"><RouterLink :to="'/products/' + it.productId" class="fw-600 text-sm" style="color:var(--ink-900)">{{ it.productName }}</RouterLink><div class="text-xs text-muted mt-8">单价 ¥{{ fmtMoney(it.price) }} × {{ it.quantity }}</div></div>
            <span class="price"><span class="sym">¥</span>{{ fmtMoney(it.subtotal) }}</span>
            <span v-if="it.reviewed" class="badge badge--green"><Icon name="check" :size="12" />已评价</span>
            <button v-else-if="order.status === 'COMPLETED'" class="btn btn-primary btn-sm" type="button" @click="openReview(it)"><Icon name="star" :size="15" />写评价</button>
          </div>
          <div class="flex justify-between items-center mt-16" style="justify-content:flex-end;gap:24px">
            <span class="text-sm text-muted">共 {{ order.items.reduce((s, i) => s + i.quantity, 0) }} 件商品</span>
            <span class="text-sm">订单总额 <b class="price" style="font-size:20px;margin-left:6px"><span class="sym">¥</span>{{ fmtMoney(order.totalAmount) }}</b></span>
          </div>
        </div>
      </div>

      <Modal :open="!!confirmState" :title="confirmState?.title || ''" @close="confirmState = null">
        <p class="text-sm" style="line-height:1.8;color:var(--ink-600)">{{ confirmState?.text }}</p>
        <div v-if="confirmState?.withReason" class="field mt-12"><label class="label">取消原因（选填，最多 200 字）</label><textarea v-model="confirmState.reason" class="textarea" maxlength="200" placeholder="例如：拍错了 / 想换其他商品"></textarea></div>
        <template #foot><button class="btn btn-ghost" type="button" @click="confirmState = null">再想想</button><button class="btn" :class="confirmState?.danger ? 'btn-danger' : 'btn-primary'" type="button" :disabled="acting" @click="runConfirm"><Icon v-if="acting" name="loader" :size="16" cls="spin" />{{ confirmState?.okText || '确认' }}</button></template>
      </Modal>

      <Modal :open="reviewOpen" title="评价商品" :sub="reviewTarget?.productName" @close="reviewOpen = false">
        <div class="field">
          <label class="label">评分</label>
          <div class="flex items-center gap-8">
            <button v-for="i in 5" :key="i" type="button" class="icon-btn" style="width:34px;height:34px" :aria-label="i + ' 星'" @click="reviewForm.rating = i">
              <Icon name="star" :size="26" :cls="i <= reviewForm.rating ? 'icon--star-on' : 'icon--star-off'" />
            </button>
            <span class="text-sm text-muted">{{ reviewForm.rating }} 星</span>
          </div>
        </div>
        <div class="field mt-12">
          <label class="label">评价内容（5-500 字）</label>
          <textarea v-model="reviewForm.content" class="textarea" maxlength="500" placeholder="分享这件商品的使用体验，帮助其他用户做出选择"></textarea>
          <div class="hint">{{ reviewForm.content.length }}/500</div>
        </div>
        <div class="field mt-12">
          <label class="label">晒图（选填，最多 3 张 JPG/PNG，单张不超过 5MB）</label>
          <div class="upload-thumbs">
            <div v-for="(img, i) in reviewForm.images" :key="img" class="upload-thumb"><img :src="img" alt="评价图片" /><button class="upload-thumb__x" type="button" aria-label="移除图片" @click="reviewForm.images.splice(i, 1)"><Icon name="close" :size="12" /></button></div>
            <label v-if="reviewForm.images.length < 3" class="dropzone upload-btn" style="width:84px;height:84px;padding:6px">
              <Icon v-if="!uploading" name="plus" :size="20" /><Icon v-else name="loader" :size="20" cls="spin" /><span class="text-xs">{{ uploading ? '上传中' : '上传图片' }}</span>
              <input class="file-hidden" type="file" accept="image/jpeg,image/png" @change="uploadReviewImage" />
            </label>
          </div>
        </div>
        <label class="check mt-12"><input v-model="reviewForm.anonymous" type="checkbox" /><span class="check__box"><Icon name="check" :size="12" /></span>匿名展示（商品页将显示为“匿名用户”）</label>
        <template #foot><button class="btn btn-ghost" type="button" @click="reviewOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="reviewSubmitting || uploading" @click="submitReview"><Icon v-if="reviewSubmitting" name="loader" :size="16" cls="spin" />提交评价</button></template>
      </Modal>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { statusLabel, fmtDate, fmtMoney, orderActionsLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const route = useRoute()
const router = useRouter()
const order = ref(null)
const loading = ref(true)
const error = ref('')
const confirmState = ref(null)
const acting = ref(false)
const reviewOpen = ref(false)
const reviewTarget = ref(null)
const reviewSubmitting = ref(false)
const uploading = ref(false)
const reviewForm = reactive({ rating: 5, content: '', images: [], anonymous: false })

const badgeClass = s => ({ PENDING_PAYMENT: 'badge--yellow', PAID: 'badge--sky', SHIPPED: 'badge--brand', COMPLETED: 'badge--green', CANCELLED: 'badge--gray' }[s] || '')
const statusHint = computed(() => {
  if (!order.value) return ''
  return { PENDING_PAYMENT: '订单已创建并占用库存，请在 30 分钟内完成模拟支付，超时将自动取消并回补库存。', PAID: '已模拟支付成功，等待管理员发货；发货前仍可取消订单（模拟退款）。', SHIPPED: '商品已发出，请留意物流信息，收到后点击确认收货。', COMPLETED: '订单已完成，可对未评价的订单项提交评价。', CANCELLED: '订单已取消，库存已回补；如为已支付取消，状态日志中会记录模拟退款。' }[order.value.status] || ''
})
const operatorLabel = t => ({ USER: '用户操作', ADMIN: '管理员操作', SYSTEM: '系统自动' }[t] || t)
const actionIcon = a => ({ PAY: 'credit-card', CANCEL: 'x-circle', CONFIRM: 'check-circle', REVIEW: 'star' }[a] || 'arrow-right')

async function load() {
  loading.value = true
  error.value = ''
  try {
    order.value = await http.get('/orders/' + route.params.id)
    if (route.query.review === '1') {
      const target = order.value.items.find(i => !i.reviewed)
      if (target && order.value.status === 'COMPLETED') openReview(target)
    }
  } catch (e) { error.value = e.message || '订单加载失败'; order.value = null } finally { loading.value = false }
}
function openCancel() {
  confirmState.value = { title: '取消订单', text: order.value.status === 'PAID' ? '该订单已支付但尚未发货，取消后将回补库存并回退销量，状态日志会记录“模拟退款”。' : '确定取消该待支付订单吗？取消后占用的库存会立即回补。', okText: '确认取消订单', danger: true, withReason: true, reason: '', run: async () => { await http.post(`/orders/${order.value.id}/cancel`, { reason: confirmState.value.reason || null }); toast('订单已取消', 'success'); confirmState.value = null; await load() } }
}
async function handleAction(a) {
  if (a === 'PAY') {
    confirmState.value = { title: '确认模拟支付', text: `即将为订单 ${order.value.orderNo} 完成模拟支付，应付金额 ¥${fmtMoney(order.value.totalAmount)}。本系统不接入真实支付渠道，不会产生真实扣款。`, okText: '确认模拟支付', run: async () => { await http.post(`/orders/${order.value.id}/pay`); toast('模拟支付成功', 'success'); confirmState.value = null; await load() } }
  } else if (a === 'CANCEL') openCancel()
  else if (a === 'CONFIRM') {
    confirmState.value = { title: '确认收货', text: '请确认已收到商品且外观、数量无误。确认收货后订单将变为已完成，不可再取消，并可对订单项进行评价。', okText: '确认收货', run: async () => { await http.post(`/orders/${order.value.id}/confirm`); toast('已确认收货', 'success'); confirmState.value = null; await load() } }
  } else if (a === 'REVIEW') {
    const target = order.value.items.find(i => !i.reviewed)
    if (target) openReview(target)
  }
}
async function runConfirm() {
  if (!confirmState.value?.run) return
  acting.value = true
  try { await confirmState.value.run() } catch (e) { toastError(e); if (e.code === 'ORDER_STATUS_INVALID') { confirmState.value = null; await load() } } finally { acting.value = false }
}
function openReview(it) {
  reviewTarget.value = it
  Object.assign(reviewForm, { rating: 5, content: '', images: [], anonymous: false })
  reviewOpen.value = true
}
async function uploadReviewImage(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 5 * 1024 * 1024) { toast('图片大小不能超过 5MB', 'danger'); return }
  uploading.value = true
  try {
    const fd = new FormData(); fd.append('file', file); fd.append('scene', 'review')
    const res = await http.post('/files/images', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    reviewForm.images.push(res.url)
  } catch (err) { toastError(err) } finally { uploading.value = false }
}
async function submitReview() {
  if (reviewForm.content.trim().length < 5) { toast('评价内容需为 5-500 字', 'warn'); return }
  reviewSubmitting.value = true
  try {
    await http.post('/reviews', { orderItemId: reviewTarget.value.id, rating: reviewForm.rating, content: reviewForm.content.trim(), images: reviewForm.images, anonymous: reviewForm.anonymous })
    toast('评价提交成功，感谢你的分享', 'success')
    reviewOpen.value = false
    if (route.query.review === '1') router.replace({ path: route.path })
    await load()
  } catch (e) { toastError(e) } finally { reviewSubmitting.value = false }
}
onMounted(load)
</script>
