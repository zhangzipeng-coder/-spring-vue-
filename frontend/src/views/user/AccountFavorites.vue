<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">我的收藏</span></nav>
    <div class="page-title-row"><div><h1>我的收藏</h1><div class="sub">下架或售罄的商品仍会保留在收藏中，但不可加入购物车</div></div></div>
    <div style="display:grid;grid-template-columns:220px minmax(0,1fr);gap:20px;align-items:start">
      <AccountNav />
      <div>
        <div class="card mb-16"><div class="panel__body" style="padding:12px 16px"><div class="toolbar-row">
          <div class="pill-tabs">
            <button v-for="t in tabs" :key="t.value" class="pill-tab" :class="{ 'is-active': tab === t.value }" type="button" @click="tab = t.value">{{ t.label }}<span class="text-xs">({{ countOf(t.value) }})</span></button>
          </div>
          <button class="btn btn-outline btn-sm" type="button" :disabled="loading" @click="load"><Icon name="refresh" :size="15" :cls="loading ? 'spin' : ''" />刷新</button>
        </div></div></div>
        <div v-if="loading" class="product-grid-3"><div v-for="i in 3" :key="i" class="card" style="padding:12px"><div class="skeleton" style="height:140px"></div><div class="skeleton skeleton--text mt-12"></div></div></div>
        <EmptyState v-else-if="!filtered.length" icon="heart" :title="tab === 'all' ? '还没有收藏商品' : '该分类下暂无收藏'" desc="浏览商品时点击心形按钮即可收藏，收藏行为也会影响首页推荐。">
          <RouterLink class="btn btn-primary btn-sm mt-8" to="/products">去逛逛</RouterLink>
        </EmptyState>
        <template v-else>
          <div class="product-grid-3">
            <article v-for="f in paged" :key="f.productId" class="card card-hover" style="overflow:hidden;display:flex;flex-direction:column">
              <div style="position:relative;aspect-ratio:16/10;background:var(--surface-tint);cursor:pointer" @click="router.push('/products/' + f.productId)">
                <img :src="f.mainImage" :alt="f.name" style="width:100%;height:100%;object-fit:cover" />
                <span v-if="!f.available" class="badge badge--gray" style="position:absolute;top:10px;left:10px">{{ reasonLabel(f.invalidReason) }}</span>
              </div>
              <div style="padding:13px 14px;display:flex;flex-direction:column;gap:8px;flex:1">
                <RouterLink :to="'/products/' + f.productId" class="fw-600 text-sm" style="color:var(--ink-900);line-height:1.45">{{ f.name }}</RouterLink>
                <div class="text-xs text-muted">{{ f.subtitle }}</div>
                <div class="flex items-center justify-between gap-8">
                  <span class="price"><span class="sym">¥</span>{{ fmtMoney(f.price) }}</span>
                  <span class="text-xs text-muted">库存 {{ f.stock }}</span>
                </div>
                <div class="text-xs text-muted">收藏于 {{ fmtDate(f.favoritedAt) }}</div>
                <div class="flex gap-8 mt-8" style="margin-top:auto">
                  <button class="btn btn-primary btn-sm flex-1" type="button" :disabled="!f.available || busyId === f.productId" @click="addCart(f)"><Icon name="shopping-bag" :size="15" />{{ f.available ? '加入购物车' : '暂不可购买' }}</button>
                  <button class="btn btn-outline btn-sm" type="button" :disabled="busyId === f.productId" @click="removeFav(f)"><Icon name="trash" :size="15" />取消收藏</button>
                </div>
              </div>
            </article>
          </div>
          <Pagination :page="page" :size="pageSize" :total="filtered.length" @change="p => page = p" />
        </template>
      </div>
    </div>
  </div>
</template>
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import AccountNav from '../../components/AccountNav.vue'
import EmptyState from '../../components/EmptyState.vue'
import Pagination from '../../components/Pagination.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { useShopStore } from '../../stores/shop'
import { fmtDate, fmtMoney } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const router = useRouter()
const auth = useAuthStore()
const shop = useShopStore()
const all = ref([])
const loading = ref(true)
const tab = ref('all')
const page = ref(1)
const pageSize = 6
const busyId = ref(null)
const tabs = [{ value: 'all', label: '全部' }, { value: 'valid', label: '可购买' }, { value: 'invalid', label: '已失效' }]
const reasonLabel = r => ({ OFF_SHELF: '已下架', SOLD_OUT: '已售罄', STOCK_NOT_ENOUGH: '库存不足' }[r] || '不可购买')
const countOf = v => v === 'all' ? all.value.length : all.value.filter(f => v === 'valid' ? f.available : !f.available).length
const filtered = computed(() => all.value.filter(f => tab.value === 'all' ? true : (tab.value === 'valid' ? f.available : !f.available)))
const paged = computed(() => filtered.value.slice((page.value - 1) * pageSize, page.value * pageSize))
watch(tab, () => { page.value = 1 })
watch(filtered, () => { if (page.value > 1 && !paged.value.length) page.value = 1 })

async function load() {
  loading.value = true
  try {
    const data = await http.get('/favorites', { params: { page: 1, size: 50 } })
    all.value = data.list || []
    shop.favoriteIds = all.value.map(f => f.productId)
  } catch (e) { toastError(e) } finally { loading.value = false }
}
async function addCart(f) {
  if (!f.available) return
  busyId.value = f.productId
  try { await http.post('/cart/items', { productId: f.productId, quantity: 1 }); await auth.refreshCartCount(); toast('已加入购物车', 'success') }
  catch (e) { toastError(e) } finally { busyId.value = null }
}
async function removeFav(f) {
  busyId.value = f.productId
  try {
    await http.delete('/favorites/' + f.productId)
    all.value = all.value.filter(x => x.productId !== f.productId)
    shop.favoriteIds = shop.favoriteIds.filter(id => id !== f.productId)
    toast('已取消收藏', 'success')
  } catch (e) { toastError(e) } finally { busyId.value = null }
}
onMounted(load)
</script>
