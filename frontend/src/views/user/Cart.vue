<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">购物车</span></nav>
    <div class="page-title-row">
      <div><h1>购物车</h1><div class="sub">失效商品不参与结算，可随时移入收藏或删除</div></div>
      <RouterLink class="link-btn" to="/products"><Icon name="arrow-left" :size="15" />继续逛逛</RouterLink>
    </div>
    <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:70%"></div><div class="skeleton skeleton--text" style="width:50%"></div></div>
    <div v-else-if="error" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <template v-else>
      <div class="cart-layout" style="display:grid;grid-template-columns:minmax(0,1fr) 320px;gap:20px;align-items:start">
        <div class="card">
          <div class="panel__head" style="padding:14px 18px">
            <label class="check"><input type="checkbox" :checked="allChecked" :disabled="!availableItems.length" @change="toggleAll($event.target.checked)" /><span class="check__box"><Icon name="check" :size="12" /></span>全选（{{ availableItems.length }} 件可选）</label>
            <span class="text-xs text-muted">已选 {{ selectedItems.length }} 件 · 共 {{ selectedQty }} 件商品</span>
          </div>
          <div v-if="!items.length" class="empty" style="padding:40px 20px">
            <div class="empty__art"><Icon name="shopping-bag" :size="40" /></div>
            <h4>购物车还是空的</h4><p>去挑选几件喜欢的商品吧，首页的个性化推荐也许能给你灵感。</p>
            <RouterLink class="btn btn-primary btn-sm mt-8" to="/products">去逛逛</RouterLink>
          </div>
          <div v-else>
            <div v-for="it in items" :key="it.id" class="cart-item" style="display:flex;gap:14px;align-items:center;padding:16px 18px;border-top:1px solid var(--line-soft)" :class="{ 'is-invalid': !it.available }">
              <label class="check"><input type="checkbox" :checked="selectedIds.includes(it.id)" :disabled="!it.available" @change="toggleOne(it.id, $event.target.checked)" /><span class="check__box"><Icon name="check" :size="12" /></span></label>
              <RouterLink :to="'/products/' + it.productId" style="width:76px;height:76px;border-radius:14px;overflow:hidden;background:var(--surface-tint);flex:none;border:1px solid var(--line-soft)">
                <img :src="it.mainImage" :alt="it.name" style="width:100%;height:100%;object-fit:cover" />
              </RouterLink>
              <div class="flex-1" style="min-width:0">
                <RouterLink :to="'/products/' + it.productId" class="fw-600 text-sm" style="color:var(--ink-900);display:block;line-height:1.5">{{ it.name }}</RouterLink>
                <div class="text-xs text-muted mt-8">{{ it.subtitle }}</div>
                <div class="flex gap-8 items-center mt-8 flex-wrap">
                  <span class="price"><span class="sym">¥</span>{{ fmtMoney(it.price) }}</span>
                  <span class="text-xs text-muted">库存 {{ it.stock }}</span>
                  <span v-if="!it.available" class="badge badge--gray badge--sm">{{ reasonLabel(it.reason) }}</span>
                  <span v-else-if="it.stock <= 10" class="badge badge--yellow badge--sm">库存紧张</span>
                </div>
              </div>
              <div class="text-right" style="flex:none">
                <div class="qty">
                  <button type="button" :disabled="it.quantity <= 1 || !it.available || busyId === it.id" @click="changeQty(it, it.quantity - 1)"><Icon name="minus" :size="14" /></button>
                  <span>{{ it.quantity }}</span>
                  <button type="button" :disabled="it.quantity >= 99 || !it.available || busyId === it.id" @click="changeQty(it, it.quantity + 1)"><Icon name="plus" :size="14" /></button>
                </div>
                <div class="flex gap-8 justify-between mt-8" style="justify-content:flex-end">
                  <button class="link-btn muted-link" type="button" :disabled="busyId === it.id" @click="moveToFav(it)">移入收藏</button>
                  <button class="link-btn danger" type="button" :disabled="busyId === it.id" @click="removeItem(it)">删除</button>
                </div>
              </div>
            </div>
          </div>
        </div>
        <aside class="card card-pad" style="position:sticky;top:86px">
          <h3 style="font-size:17px">结算摘要</h3>
          <div class="kv mt-16" style="grid-template-columns:1fr auto">
            <span class="text-muted">已选商品</span><b>{{ selectedQty }} 件</b>
            <span class="text-muted">商品金额</span><b class="price"><span class="sym">¥</span>{{ fmtMoney(selectedAmount) }}</b>
            <span class="text-muted">运费 / 优惠</span><span class="text-sm">无（按标价结算）</span>
          </div>
          <div class="alert alert--brand mt-16" style="padding:10px 12px;font-size:12.5px"><Icon name="info" :size="16" /><div>提交订单时由服务端重新计算金额并校验实时库存，失效商品不会进入结算。</div></div>
          <button class="btn btn-primary btn-lg btn-block mt-16" type="button" :disabled="!selectedItems.length" @click="checkout">
            <Icon name="credit-card" :size="18" />去结算（{{ selectedItems.length }} 项）
          </button>
          <div class="hint mt-8">下单后请在 30 分钟内完成模拟支付，超时订单会自动取消并回补库存。</div>
        </aside>
      </div>

      <section class="section-gap">
        <div class="section-head">
          <div><h2><Icon name="sparkles" :size="21" />关联推荐</h2><div class="sub">{{ relatedSub }}</div></div>
          <button class="btn btn-outline btn-sm" type="button" :disabled="recLoading" @click="loadRelated"><Icon name="refresh" :size="15" :cls="recLoading ? 'spin' : ''" />换一批</button>
        </div>
        <div v-if="recLoading && !related.length" class="product-grid-4"><div v-for="i in 4" :key="i" class="card" style="padding:12px"><div class="skeleton" style="height:140px"></div></div></div>
        <EmptyState v-else-if="!related.length" icon="compass" title="暂时没有关联推荐" desc="先去添加一些心仪商品，或到首页看看个性化推荐。" />
        <div v-else class="product-grid-4">
          <ProductCard v-for="(it, idx) in related" :key="it.productId" :product="cardOf(it)" :reason-code="it.reasonCode" :reason-text="it.reasonText"
            :request-id="recRequestId" scene="CART_RELATED" :position="idx + 1" show-dismiss @dismiss="dismiss(it)" />
        </div>
      </section>
    </template>
  </div>
</template>
<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import ProductCard from '../../components/ProductCard.vue'
import EmptyState from '../../components/EmptyState.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { useShopStore } from '../../stores/shop'
import { fmtMoney } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const router = useRouter()
const auth = useAuthStore()
const shop = useShopStore()
const items = ref([])
const selectedIds = ref([])
const loading = ref(true)
const error = ref('')
const busyId = ref(null)
const related = ref([])
const recRequestId = ref('')
const recLoading = ref(false)

const availableItems = computed(() => items.value.filter(i => i.available))
const selectedItems = computed(() => availableItems.value.filter(i => selectedIds.value.includes(i.id)))
const selectedQty = computed(() => selectedItems.value.reduce((s, i) => s + i.quantity, 0))
const selectedAmount = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.price) * i.quantity, 0))
const allChecked = computed(() => availableItems.value.length > 0 && selectedItems.value.length === availableItems.value.length)
const relatedSub = computed(() => availableItems.value.length ? '以购物车中的有效商品为上下文，排除购物车已有商品；空购物车时自动降级为个人推荐' : '购物车为空时按你的偏好、历史行为与全站热度推荐')
const reasonLabel = r => ({ OFF_SHELF: '已下架', SOLD_OUT: '已售罄', STOCK_NOT_ENOUGH: '库存不足' }[r] || '不可购买')
const cardOf = it => ({ id: it.productId, name: it.name, subtitle: it.subtitle, mainImage: it.mainImage, price: it.price, originalPrice: it.originalPrice, stock: it.stock, available: it.stock > 0, categoryName: it.categoryName, salesCount: it.salesCount, ratingAvg: it.ratingAvg, reviewCount: it.reviewCount })

function toggleAll(checked) { selectedIds.value = checked ? availableItems.value.map(i => i.id) : [] }
function toggleOne(id, checked) {
  if (checked) selectedIds.value = [...new Set([...selectedIds.value, id])]
  else selectedIds.value = selectedIds.value.filter(x => x !== id)
}
async function load(silent = false) {
  if (!silent) loading.value = true
  error.value = ''
  try {
    const data = await http.get('/cart')
    items.value = data.items || []
    const validIds = items.value.filter(i => i.available).map(i => i.id)
    selectedIds.value = selectedIds.value.filter(id => validIds.includes(id))
    if (!silent && selectedIds.value.length === 0 && validIds.length) selectedIds.value = validIds
    auth.cartCount = data.totalQuantity || 0
  } catch (e) { error.value = e.message || '购物车加载失败' } finally { loading.value = false }
}
async function loadRelated() {
  recLoading.value = true
  try {
    const data = await http.get('/recommendations', { params: { scene: 'CART_RELATED', size: 8 } })
    recRequestId.value = data.requestId
    related.value = data.items || []
  } catch (e) { related.value = [] } finally { recLoading.value = false }
}
async function refreshAfterChange() {
  await load(true)
  await loadRelated()
}
async function changeQty(it, quantity) {
  if (quantity < 1 || quantity > 99) return
  busyId.value = it.id
  try {
    await http.put(`/cart/items/${it.id}`, { quantity })
    await refreshAfterChange()
  } catch (e) { toastError(e) } finally { busyId.value = null }
}
async function removeItem(it) {
  busyId.value = it.id
  try {
    await http.delete(`/cart/items/${it.id}`)
    selectedIds.value = selectedIds.value.filter(id => id !== it.id)
    toast('已从购物车删除', 'success')
    await refreshAfterChange()
  } catch (e) { toastError(e) } finally { busyId.value = null }
}
async function moveToFav(it) {
  busyId.value = it.id
  try {
    await http.post(`/favorites/${it.productId}`)
    await http.delete(`/cart/items/${it.id}`)
    await shop.loadFavorites(true)
    selectedIds.value = selectedIds.value.filter(id => id !== it.id)
    toast('已移入收藏', 'success')
    await refreshAfterChange()
  } catch (e) { toastError(e) } finally { busyId.value = null }
}
async function dismiss(it) {
  try {
    await http.post('/recommendations/feedback', { productId: it.productId, scene: 'CART_RELATED', requestId: recRequestId.value, type: 'DISLIKE' })
    related.value = related.value.filter(x => x.productId !== it.productId)
    toast('已减少此类推荐', 'info')
  } catch (e) { toastError(e) }
}
function checkout() {
  if (!selectedItems.value.length) return
  sessionStorage.setItem('sg_checkout_cart', JSON.stringify(selectedItems.value.map(i => i.id)))
  router.push({ path: '/checkout', query: { mode: 'cart' } })
}
onMounted(async () => { await load(); await loadRelated() })
</script>
