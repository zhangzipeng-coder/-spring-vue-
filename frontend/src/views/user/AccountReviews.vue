<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">我的评价</span></nav>
    <div class="page-title-row"><div><h1>我的评价</h1><div class="sub">每个已完成订单的订单项仅可评价一次，提交后不支持修改或删除</div></div></div>
    <div style="display:grid;grid-template-columns:220px minmax(0,1fr);gap:20px;align-items:start">
      <AccountNav />
      <div>
        <div class="card mb-16"><div class="panel__body" style="padding:0 18px"><div class="tabs" style="border-bottom:0">
          <button class="tab" :class="{ 'is-active': tab === 'pending' }" type="button" @click="tab = 'pending'">待评价<span class="count">{{ pending.length }}</span></button>
          <button class="tab" :class="{ 'is-active': tab === 'done' }" type="button" @click="tab = 'done'">已评价<span class="count">{{ total }}</span></button>
        </div></div></div>

        <template v-if="tab === 'pending'">
          <div v-if="loadingPending" class="card card-pad"><div class="skeleton skeleton--text"></div></div>
          <EmptyState v-else-if="!pending.length" icon="star" title="没有待评价的商品" desc="订单确认收货完成后，未评价的订单项会出现在这里。">
            <RouterLink class="btn btn-primary btn-sm mt-8" to="/orders">查看我的订单</RouterLink>
          </EmptyState>
          <div v-else class="card">
            <div v-for="it in pending" :key="it.orderItemId" class="flex items-center gap-12 flex-wrap" style="padding:15px 18px;border-bottom:1px solid var(--line-soft)">
              <img :src="it.productImage" :alt="it.productName" style="width:60px;height:60px;border-radius:12px;object-fit:cover;border:1px solid var(--line-soft);flex:none" />
              <div class="flex-1"><div class="fw-600 text-sm">{{ it.productName }}</div><div class="text-xs text-muted mt-8">订单 {{ it.orderNo }} · {{ fmtDate(it.completedAt) }} 完成</div></div>
              <button class="btn btn-primary btn-sm" type="button" @click="openReview(it)"><Icon name="edit" :size="15" />写评价</button>
            </div>
          </div>
        </template>

        <template v-else>
          <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div></div>
          <EmptyState v-else-if="!list.length" icon="message-square" title="还没有提交过评价" desc="去待评价列表看看，分享你的真实使用体验。">
            <button class="btn btn-primary btn-sm mt-8" type="button" @click="tab = 'pending'">去评价</button>
          </EmptyState>
          <template v-else>
            <div v-for="r in list" :key="r.id" class="card card-pad mb-16">
              <div class="flex gap-12 flex-wrap">
                <RouterLink :to="'/products/' + r.productId" style="width:64px;height:64px;border-radius:12px;overflow:hidden;border:1px solid var(--line-soft);flex:none"><img :src="r.productImage" :alt="r.productName" style="width:100%;height:100%;object-fit:cover" /></RouterLink>
                <div class="flex-1">
                  <div class="flex items-center gap-8 flex-wrap justify-between">
                    <RouterLink :to="'/products/' + r.productId" class="fw-600 text-sm" style="color:var(--ink-900)">{{ r.productName }}</RouterLink>
                    <div class="flex items-center gap-8"><span class="badge badge--green badge--sm" v-if="r.status === 'VISIBLE'">展示中</span><span class="badge badge--gray badge--sm" v-else>已被隐藏</span><span v-if="r.anonymous" class="tag" style="height:20px;font-size:11px">匿名</span></div>
                  </div>
                  <div class="flex items-center gap-8 mt-8"><Stars :rating="r.rating" /><span class="text-xs text-muted">{{ fmtDate(r.createdAt) }} · 订单 {{ r.orderNo }}</span></div>
                  <p class="text-sm mt-8" style="line-height:1.75;color:var(--ink-700)">{{ r.content }}</p>
                  <div v-if="r.images && r.images.length" class="flex gap-8 mt-8"><img v-for="(img, i) in r.images" :key="i" :src="img" alt="评价图片" style="width:62px;height:62px;border-radius:10px;object-fit:cover;border:1px solid var(--line-soft)" /></div>
                  <div v-if="r.status === 'HIDDEN'" class="alert alert--warn mt-8" style="padding:8px 10px;font-size:12px"><Icon name="alert-triangle" :size="15" /><div>该评价已被管理员隐藏，不再展示在商品页，也不计入商品评分。</div></div>
                </div>
              </div>
            </div>
            <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; loadReviews() }" />
          </template>
        </template>
      </div>
    </div>

    <Modal :open="reviewOpen" title="评价商品" :sub="reviewTarget?.productName" @close="reviewOpen = false">
      <div class="field">
        <label class="label">评分</label>
        <div class="flex items-center gap-8">
          <button v-for="i in 5" :key="i" type="button" class="icon-btn" style="width:34px;height:34px" :aria-label="i + ' 星'" @click="reviewForm.rating = i"><Icon name="star" :size="26" :cls="i <= reviewForm.rating ? 'icon--star-on' : 'icon--star-off'" /></button>
          <span class="text-sm text-muted">{{ reviewForm.rating }} 星</span>
        </div>
      </div>
      <div class="field mt-12"><label class="label">评价内容（5-500 字）</label><textarea v-model="reviewForm.content" class="textarea" maxlength="500" placeholder="分享这件商品的使用体验"></textarea><div class="hint">{{ reviewForm.content.length }}/500</div></div>
      <div class="field mt-12">
        <label class="label">晒图（选填，最多 3 张）</label>
        <div class="upload-thumbs">
          <div v-for="(img, i) in reviewForm.images" :key="img" class="upload-thumb"><img :src="img" alt="评价图片" /><button class="upload-thumb__x" type="button" @click="reviewForm.images.splice(i, 1)"><Icon name="close" :size="12" /></button></div>
          <label v-if="reviewForm.images.length < 3" class="dropzone upload-btn" style="width:84px;height:84px;padding:6px">
            <Icon v-if="!uploading" name="plus" :size="20" /><Icon v-else name="loader" :size="20" cls="spin" /><span class="text-xs">{{ uploading ? '上传中' : '上传图片' }}</span>
            <input class="file-hidden" type="file" accept="image/jpeg,image/png" @change="uploadImage" />
          </label>
        </div>
      </div>
      <label class="check mt-12"><input v-model="reviewForm.anonymous" type="checkbox" /><span class="check__box"><Icon name="check" :size="12" /></span>匿名展示</label>
      <template #foot><button class="btn btn-ghost" type="button" @click="reviewOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="submitting || uploading" @click="submitReview"><Icon v-if="submitting" name="loader" :size="16" cls="spin" />提交评价</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import AccountNav from '../../components/AccountNav.vue'
import EmptyState from '../../components/EmptyState.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import Stars from '../../components/Stars.vue'
import http from '../../api/http'
import { fmtDate } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const tab = ref('pending')
const pending = ref([])
const loadingPending = ref(true)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 5
const loading = ref(false)
const reviewOpen = ref(false)
const reviewTarget = ref(null)
const submitting = ref(false)
const uploading = ref(false)
const reviewForm = reactive({ rating: 5, content: '', images: [], anonymous: false })

async function loadPending() {
  loadingPending.value = true
  try {
    const data = await http.get('/orders', { params: { status: 'COMPLETED', page: 1, size: 50 } })
    const rows = []
    for (const o of data.list || []) {
      const detail = await http.get('/orders/' + o.id)
      for (const it of detail.items || []) {
        if (!it.reviewed) rows.push({ orderItemId: it.id, productId: it.productId, productName: it.productName, productImage: it.productImage, orderNo: detail.orderNo, completedAt: detail.completedAt })
      }
    }
    pending.value = rows
  } catch (e) { pending.value = [] } finally { loadingPending.value = false }
}
async function loadReviews() {
  loading.value = true
  try {
    const data = await http.get('/reviews/me', { params: { page: page.value, size } })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) { toastError(e) } finally { loading.value = false }
}
function openReview(it) {
  reviewTarget.value = it
  Object.assign(reviewForm, { rating: 5, content: '', images: [], anonymous: false })
  reviewOpen.value = true
}
async function uploadImage(e) {
  const file = e.target.files?.[0]; e.target.value = ''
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
  submitting.value = true
  try {
    await http.post('/reviews', { orderItemId: reviewTarget.value.orderItemId, rating: reviewForm.rating, content: reviewForm.content.trim(), images: reviewForm.images, anonymous: reviewForm.anonymous })
    toast('评价提交成功，商品评分已更新', 'success')
    reviewOpen.value = false
    page.value = 1
    await Promise.all([loadPending(), loadReviews()])
    if (tab.value === 'pending' && !pending.value.length) tab.value = 'done'
  } catch (e) { toastError(e) } finally { submitting.value = false }
}
onMounted(async () => { await Promise.all([loadPending(), loadReviews()]) })
</script>
