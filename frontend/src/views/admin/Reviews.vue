<template>
  <div>
    <div class="admin-page-head">
      <div><h2>评价管理</h2><div class="sub">隐藏或恢复评价会同步重算商品的评分均值与可见评价数；被隐藏评价不在商品页展示</div></div>
    </div>
    <div class="panel mb-16"><div class="panel__body" style="padding:14px 18px">
      <div class="toolbar-row">
        <div class="flex gap-8 items-center flex-wrap">
          <input v-model.trim="filters.productKeyword" class="input input--sm" style="width:200px" placeholder="商品名称关键词" @keyup.enter="search" />
          <select v-model="filters.rating" class="select select--sm" style="width:120px" @change="search"><option value="">全部评分</option><option v-for="i in 5" :key="i" :value="i">{{ i }} 星</option></select>
          <select v-model="filters.status" class="select select--sm" style="width:120px" @change="search"><option value="">全部状态</option><option value="VISIBLE">显示中</option><option value="HIDDEN">已隐藏</option></select>
          <button class="btn btn-primary btn-sm" type="button" @click="search"><Icon name="search" :size="15" />查询</button>
          <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        </div>
        <span class="text-xs text-muted">共 {{ total }} 条评价</span>
      </div>
    </div></div>
    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <div class="table-wrap">
      <div class="table-scroll"><table class="table">
        <thead><tr><th>ID</th><th>商品 / 订单</th><th>用户</th><th>评分</th><th>评价内容</th><th>状态</th><th>评价时间</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="8" class="text-center text-muted" style="padding:28px">加载中…</td></tr>
          <tr v-else-if="!list.length"><td colspan="8"><div class="empty" style="padding:30px"><p>没有符合条件的评价</p></div></td></tr>
          <template v-else>
            <tr v-for="r in list" :key="r.id">
              <td style="font-family:var(--font-num)">{{ r.id }}</td>
              <td><div class="cell-main" style="max-width:190px">{{ r.productName }}</div><div class="cell-sub">订单 {{ r.orderNo }}</div></td>
              <td><div class="text-sm">{{ r.username }}</div><div class="cell-sub">{{ r.anonymous ? '匿名展示' : '实名展示' }}</div></td>
              <td><Stars :rating="r.rating" /><div class="cell-sub">{{ r.rating }} 星</div></td>
              <td><div class="text-sm" style="max-width:280px;line-height:1.6">{{ r.content }}</div><div v-if="r.images && r.images.length" class="flex gap-8 mt-8"><img v-for="(img, i) in r.images" :key="i" :src="img" alt="评价图" style="width:38px;height:38px;border-radius:8px;object-fit:cover;border:1px solid var(--line-soft);cursor:zoom-in" @click="preview = img" /></div></td>
              <td><span class="badge" :class="r.status === 'VISIBLE' ? 'badge--green' : 'badge--gray'"><span class="dot"></span>{{ statusLabel(r.status) }}</span></td>
              <td class="text-xs">{{ fmtDate(r.createdAt) }}</td>
              <td><button class="link-btn" :class="{ danger: r.status === 'VISIBLE' }" type="button" @click="askToggle(r)"><Icon :name="r.status === 'VISIBLE' ? 'eye-off' : 'eye'" :size="14" />{{ r.status === 'VISIBLE' ? '隐藏' : '恢复展示' }}</button></td>
            </tr>
          </template>
        </tbody>
      </table></div>
    </div>
    <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />
    <Modal :open="!!confirmReview" :title="confirmReview?.status === 'VISIBLE' ? '隐藏评价' : '恢复展示评价'" @close="confirmReview = null">
      <p class="text-sm" style="line-height:1.8">{{ confirmReview?.status === 'VISIBLE' ? '隐藏后该评价不再展示在商品详情页，并会从商品的评分均值与评价数中剔除；历史订单中的评价记录仍保留。' : '恢复后该评价会重新展示在商品详情页，并重新计入商品评分均值与评价数。' }}</p>
      <template #foot><button class="btn btn-ghost" type="button" @click="confirmReview = null">取消</button><button class="btn" :class="confirmReview?.status === 'VISIBLE' ? 'btn-danger' : 'btn-primary'" type="button" :disabled="acting" @click="toggleStatus"><Icon v-if="acting" name="loader" :size="16" cls="spin" />{{ confirmReview?.status === 'VISIBLE' ? '确认隐藏' : '确认恢复' }}</button></template>
    </Modal>
    <Modal :open="!!preview" title="评价图片" size="lg" @close="preview = ''"><img v-if="preview" :src="preview" alt="评价图片" style="width:100%;border-radius:14px" /></Modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Stars from '../../components/Stars.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { fmtDate, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const filters = reactive({ productKeyword: '', rating: '', status: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const loading = ref(false)
const error = ref('')
const confirmReview = ref(null)
const acting = ref(false)
const preview = ref('')

async function load() {
  loading.value = true; error.value = ''
  try {
    const params = { page: page.value, size }
    if (filters.productKeyword) params.productKeyword = filters.productKeyword
    if (filters.rating) params.rating = filters.rating
    if (filters.status) params.status = filters.status
    const data = await http.get('/admin/reviews', { params })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '评价列表加载失败' } finally { loading.value = false }
}
function search() { page.value = 1; load() }
function reset() { Object.assign(filters, { productKeyword: '', rating: '', status: '' }); search() }
function askToggle(r) { confirmReview.value = r }
async function toggleStatus() {
  const r = confirmReview.value
  const next = r.status === 'VISIBLE' ? 'HIDDEN' : 'VISIBLE'
  acting.value = true
  try {
    const res = await http.put(`/admin/reviews/${r.id}/status`, { status: next })
    toast(`${next === 'HIDDEN' ? '评价已隐藏' : '评价已恢复'}，商品评分已重算：${Number(res.product.ratingAvg).toFixed(2)} 分 / ${res.product.reviewCount} 条`, 'success', 3600)
    confirmReview.value = null
    await load()
  } catch (e) { toastError(e) } finally { acting.value = false }
}
onMounted(load)
</script>
