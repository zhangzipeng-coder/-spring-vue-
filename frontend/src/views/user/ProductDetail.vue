<template>
  <div>
    <div v-if="loading" class="card card-pad">
      <div class="skeleton" style="height:320px"></div>
    </div>
    <EmptyState v-else-if="!product" icon="package" title="商品不存在或已下架" desc="该商品可能已下架、删除或暂不可购买。">
      <RouterLink class="btn btn-primary btn-sm mt-8" to="/products">返回商品列表</RouterLink>
    </EmptyState>
    <template v-else>
      <nav class="breadcrumb" aria-label="面包屑">
        <RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" />
        <RouterLink to="/products">全部商品</RouterLink><Icon name="chevron-right" :size="13" />
        <RouterLink :to="{ path: '/products', query: { categoryId: product.categoryId } }">{{ product.categoryName }}</RouterLink><Icon name="chevron-right" :size="13" />
        <span class="current">{{ product.name }}</span>
      </nav>
      <div class="pd-layout" style="display:grid;grid-template-columns:minmax(0,1.02fr) minmax(0,0.98fr);gap:32px;align-items:start">
        <div class="card card-pad-sm">
          <div class="pd-main-img" style="position:relative;border-radius:18px;overflow:hidden;background:var(--surface-tint);aspect-ratio:4/3">
            <div class="p-card__badges" style="position:absolute;top:12px;left:12px;z-index:2;display:flex;gap:6px">
              <span v-if="!product.available" class="badge badge--gray">已售罄</span>
              <span v-else class="badge badge--green">现货在售</span>
              <span v-if="product.originalPrice && Number(product.originalPrice) > Number(product.price)" class="badge badge--rose">限时好价</span>
            </div>
            <img :src="activeImage" :alt="product.name" style="width:100%;height:100%;object-fit:cover" />
          </div>
          <div class="pd-thumbs" style="display:flex;gap:10px;margin-top:12px;flex-wrap:wrap">
            <button v-for="(img, i) in gallery" :key="img + i" type="button" class="pd-thumb" :class="{ 'is-active': activeImage === img }" :style="thumbStyle(activeImage === img)" @click="activeImage = img">
              <img :src="img" :alt="product.name + ' 图 ' + (i + 1)" style="width:100%;height:100%;object-fit:cover;border-radius:12px" />
            </button>
          </div>
          <div class="pd-service" style="display:grid;grid-template-columns:repeat(3,1fr);gap:10px;margin-top:16px">
            <div class="trust-item" style="padding:10px 12px"><span class="trust-item__icon" style="width:32px;height:32px"><Icon name="shield" :size="16" /></span><div><b style="font-size:12.5px">正品保障</b><span style="font-size:11.5px">自营品质</span></div></div>
            <div class="trust-item" style="padding:10px 12px"><span class="trust-item__icon" style="width:32px;height:32px"><Icon name="truck" :size="16" /></span><div><b style="font-size:12.5px">极速发货</b><span style="font-size:11.5px">模拟物流</span></div></div>
            <div class="trust-item" style="padding:10px 12px"><span class="trust-item__icon" style="width:32px;height:32px"><Icon name="rotate-ccw" :size="16" /></span><div><b style="font-size:12.5px">售后无忧</b><span style="font-size:11.5px">工单支持</span></div></div>
          </div>
        </div>

        <div class="card card-pad">
          <div class="pd-brand text-sm text-muted">{{ product.brand || '拾光优选自营' }} · {{ product.parentCategoryName }} / {{ product.categoryName }}</div>
          <h1 class="pd-title" style="font-size:24px;line-height:1.4;margin-top:6px">{{ product.name }}</h1>
          <p class="pd-subtitle text-muted mt-8">{{ product.subtitle }}</p>
          <div class="pd-tags tag-group mt-12">
            <span v-for="t in product.tags" :key="t" class="tag tag--brand">{{ t }}</span>
          </div>
          <div class="pd-price-box" style="display:flex;align-items:flex-end;justify-content:space-between;gap:12px;background:var(--grad-brand-soft);border:1px solid rgba(20,168,158,.12);border-radius:18px;padding:16px 18px;margin-top:18px">
            <div>
              <div class="flex items-center gap-8 flex-wrap">
                <span class="price price--xl"><span class="sym">¥</span>{{ fmtMoney(product.price) }}</span>
                <span v-if="product.originalPrice && Number(product.originalPrice) > Number(product.price)" class="price-origin">¥{{ fmtMoney(product.originalPrice) }}</span>
              </div>
              <div class="text-xs text-muted mt-8">单件售价 · 无运费与额外优惠 · 结算金额以服务端计算为准</div>
            </div>
            <div class="text-right">
              <div class="text-xs text-muted">库存</div>
              <div :style="{ color: product.available ? 'var(--green-600)' : 'var(--rose-600)', fontWeight: 700, fontSize: '18px' }">{{ product.available ? product.stock + ' ' + product.unit : '已售罄' }}</div>
            </div>
          </div>
          <div class="pd-rating-row flex items-center gap-8 flex-wrap mt-16 text-sm">
            <Stars :rating="product.ratingAvg" lg />
            <b>{{ Number(product.ratingAvg || 0).toFixed(2) }}</b>
            <span class="text-muted">{{ product.reviewCount }} 条评价</span>
            <span class="text-muted">· 累计销量 {{ product.salesCount }}</span>
            <span v-if="product.available" class="badge badge--green badge--sm"><span class="dot"></span>现在下单可立即购买</span>
          </div>
          <div class="pd-buy-row flex items-center gap-12 flex-wrap mt-20">
            <div class="qty qty--lg">
              <button type="button" :disabled="qty <= 1 || !product.available" aria-label="减少数量" @click="qty = Math.max(1, qty - 1)"><Icon name="minus" :size="14" /></button>
              <input v-model.number="qty" type="number" min="1" :max="maxQty" aria-label="购买数量" @change="normalizeQty" />
              <button type="button" :disabled="qty >= maxQty || !product.available" aria-label="增加数量" @click="qty = Math.min(maxQty, qty + 1)"><Icon name="plus" :size="14" /></button>
            </div>
            <button class="btn btn-primary btn-lg flex-1" type="button" :disabled="!product.available || adding" @click="addCart">
              <Icon v-if="adding" name="loader" :size="18" cls="spin" /><Icon v-else name="shopping-bag" :size="18" />{{ product.available ? '加入购物车' : '暂时缺货' }}
            </button>
            <button class="btn btn-outline btn-lg" type="button" :disabled="!product.available" @click="buyNow"><Icon name="zap" :size="18" />立即购买</button>
            <button class="btn btn-outline btn-lg" :class="{ 'btn-danger-soft': isFav }" type="button" :aria-label="isFav ? '取消收藏' : '收藏商品'" @click="toggleFav">
              <Icon name="heart" :size="18" :cls="isFav ? 'icon--fill' : ''" />{{ isFav ? '已收藏' : '收藏' }}
            </button>
          </div>
          <div class="alert alert--info mt-16"><Icon name="sparkles" :size="18" /><div>收藏、加购与浏览行为会写入推荐信号；下一次刷新首页推荐即可看到变化。登录状态还会记录“停留 3 秒以上”的浏览行为。</div></div>
        </div>
      </div>

      <div class="two-col section-gap">
        <div class="card card-pad">
          <h3 style="font-size:17px;margin-bottom:12px">商品详情</h3>
          <div class="markdown-body" style="white-space:pre-line">{{ product.description || '暂无详细描述。' }}</div>
        </div>
        <div class="card card-pad">
          <h3 style="font-size:17px;margin-bottom:12px">规格参数</h3>
          <table class="attr-table">
            <tbody>
              <tr><td>所属分类</td><td>{{ product.parentCategoryName }} / {{ product.categoryName }}</td></tr>
              <tr><td>品牌</td><td>{{ product.brand || '未提供' }}</td></tr>
              <tr v-for="a in product.attributes" :key="a.name"><td>{{ a.name }}</td><td>{{ a.value }}</td></tr>
              <tr><td>计价单位</td><td>{{ product.unit }}</td></tr>
            </tbody>
          </table>
        </div>
      </div>

      <section class="section-gap">
        <div class="section-head">
          <div><h2><Icon name="heart" :size="21" />{{ auth.isUser ? '相似推荐' : '同类热销' }}</h2><div class="sub">{{ auth.isUser ? '基于当前商品为你计算的相似好物，结果不含当前商品' : '登录后可获得带推荐理由的个性化相似推荐' }}</div></div>
          <button v-if="auth.isUser" class="btn btn-outline btn-sm" type="button" :disabled="recLoading" @click="loadSimilar"><Icon name="refresh" :size="15" :cls="recLoading ? 'spin' : ''" />换一批</button>
        </div>
        <div v-if="similarLoading" class="product-grid-4"><div v-for="i in 4" :key="i" class="card" style="padding:12px"><div class="skeleton" style="height:140px"></div></div></div>
        <EmptyState v-else-if="!similar.length" icon="compass" title="暂时没有更多相似商品" desc="可以先看看其他分类的好物。" />
        <div v-else class="product-grid-4">
          <ProductCard v-for="(it, idx) in similar" :key="it.productId" :product="cardOf(it)" :reason-code="it.reasonCode" :reason-text="it.reasonText"
            :request-id="simRequestId" scene="PRODUCT_SIMILAR" :position="idx + 1" :show-dismiss="auth.isUser" @dismiss="dismissSimilar(it)" />
        </div>
      </section>

      <section class="section-gap">
        <div class="section-head">
          <div><h2><Icon name="star" :size="21" />商品评价 <span class="text-sm text-muted" style="font-weight:400">（{{ reviewTotal }}）</span></h2></div>
        </div>
        <div class="card card-pad">
          <EmptyState v-if="!reviews.length" icon="message-square" title="暂时还没有评价" desc="完成订单后即可对商品进行评价，成为第一个分享体验的人。" />
          <div v-else>
            <div v-for="r in reviews" :key="r.id" style="padding:14px 0;border-bottom:1px solid var(--line-soft)">
              <div class="flex items-center gap-8 flex-wrap">
                <span class="avatar avatar--brand avatar--sm">{{ (r.nickname || '匿').slice(0, 1) }}</span>
                <b class="text-sm">{{ r.nickname }}</b>
                <Stars :rating="r.rating" />
                <span class="text-xs text-muted">{{ fmtDate(r.createdAt) }}</span>
                <span v-if="r.anonymous" class="tag" style="height:20px;font-size:11px">匿名评价</span>
              </div>
              <p style="margin:8px 0 0 36px;font-size:13.5px;line-height:1.75;color:var(--ink-700)">{{ r.content }}</p>
              <div v-if="r.images && r.images.length" class="flex gap-8 mt-8" style="margin-left:36px">
                <img v-for="(img, ii) in r.images" :key="ii" :src="img" alt="评价图片" style="width:68px;height:68px;border-radius:10px;object-fit:cover;border:1px solid var(--line-soft);cursor:zoom-in" @click="previewImage = img" />
              </div>
            </div>
            <div v-if="reviews.length < reviewTotal" class="text-center mt-16">
              <button class="btn btn-outline btn-sm" type="button" :disabled="reviewLoading" @click="loadMoreReviews">{{ reviewLoading ? '加载中…' : '加载更多评价' }}</button>
            </div>
          </div>
        </div>
      </section>
      <Modal :open="!!previewImage" title="评价图片" size="lg" @close="previewImage = ''"><img v-if="previewImage" :src="previewImage" alt="评价大图" style="width:100%;border-radius:14px" /></Modal>
    </template>
  </div>
</template>
<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import Stars from '../../components/Stars.vue'
import ProductCard from '../../components/ProductCard.vue'
import EmptyState from '../../components/EmptyState.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { useShopStore } from '../../stores/shop'
import { fmtMoney, fmtDate, uuid } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const shop = useShopStore()
const loading = ref(true)
const product = ref(null)
const activeImage = ref('')
const qty = ref(1)
const adding = ref(false)
const similar = ref([])
const simRequestId = ref('')
const similarLoading = ref(false)
const recLoading = ref(false)
const reviews = ref([])
const reviewTotal = ref(0)
const reviewLoading = ref(false)
const previewImage = ref('')
let viewTimer = null
let viewSent = false

const gallery = computed(() => {
  if (!product.value) return []
  const imgs = product.value.images || []
  const list = imgs.length ? [...imgs] : [product.value.mainImage]
  if (product.value.mainImage && !list.includes(product.value.mainImage)) list.unshift(product.value.mainImage)
  return list
})
const maxQty = computed(() => Math.max(1, Math.min(99, Number(product.value?.stock || 1))))
const isFav = computed(() => product.value && shop.favoriteIds.includes(product.value.id))
const cardOf = it => ({ id: it.productId, name: it.name, subtitle: it.subtitle, mainImage: it.mainImage, price: it.price, originalPrice: it.originalPrice, stock: it.stock, available: it.stock > 0, categoryName: it.categoryName, salesCount: it.salesCount, ratingAvg: it.ratingAvg, reviewCount: it.reviewCount })
const thumbStyle = on => ({ width: '72px', height: '72px', padding: '3px', borderRadius: '14px', border: on ? '2px solid var(--brand-500)' : '1px solid var(--line)', background: '#fff', cursor: 'pointer', overflow: 'hidden' })

function normalizeQty() {
  const n = Number(qty.value)
  qty.value = Number.isFinite(n) ? Math.max(1, Math.min(maxQty.value, Math.round(n))) : 1
}
function needLogin() { router.push({ path: '/login', query: { redirect: route.fullPath } }) }
async function addCart() {
  if (!auth.isUser) { needLogin(); return }
  if (!product.value.available) { toast('该商品暂时缺货', 'warn'); return }
  adding.value = true
  try {
    await http.post('/cart/items', { productId: product.value.id, quantity: qty.value })
    await auth.refreshCartCount()
    toast('已加入购物车', 'success')
  } catch (e) { toastError(e) } finally { adding.value = false }
}
function buyNow() {
  if (!auth.isUser) { needLogin(); return }
  if (!product.value.available) { toast('该商品暂时缺货', 'warn'); return }
  sessionStorage.setItem('sg_buy_now', JSON.stringify({ productId: product.value.id, quantity: qty.value }))
  router.push({ path: '/checkout', query: { mode: 'direct' } })
}
async function toggleFav() {
  if (!auth.isUser) { needLogin(); return }
  try {
    const on = await shop.toggleFavorite(product.value.id)
    product.value.isFavorite = on
    toast(on ? '已收藏商品' : '已取消收藏', 'success')
  } catch (e) { toastError(e) }
}
async function loadSimilar() {
  if (!product.value) return
  if (auth.isUser) {
    recLoading.value = true
    try {
      const data = await http.get('/recommendations', { params: { scene: 'PRODUCT_SIMILAR', contextProductId: product.value.id, size: 8 } })
      simRequestId.value = data.requestId
      similar.value = data.items || []
    } catch (e) { toastError(e, '相似推荐加载失败') } finally { recLoading.value = false; similarLoading.value = false }
  } else {
    similarLoading.value = true
    try {
      const data = await http.get('/products', { params: { categoryId: product.value.categoryId, sort: 'sales', page: 1, size: 9 } })
      similar.value = (data.list || []).filter(p => p.id !== product.value.id).slice(0, 8).map(p => ({ ...p, productId: p.id }))
      simRequestId.value = ''
    } catch (e) { similar.value = [] } finally { similarLoading.value = false }
  }
}
async function dismissSimilar(it) {
  try {
    await http.post('/recommendations/feedback', { productId: it.productId, scene: 'PRODUCT_SIMILAR', requestId: simRequestId.value, type: 'DISLIKE' })
    similar.value = similar.value.filter(x => x.productId !== it.productId)
    toast('已减少此类推荐', 'info')
  } catch (e) { toastError(e) }
}
async function loadReviews(reset = false) {
  if (!product.value) return
  reviewLoading.value = true
  try {
    const page = reset ? 1 : Math.floor(reviews.value.length / 5) + 1
    const data = await http.get(`/products/${product.value.id}/reviews`, { params: { page, size: 5 } })
    reviewTotal.value = data.total || 0
    reviews.value = reset ? (data.list || []) : [...reviews.value, ...(data.list || [])]
  } catch (e) { if (reset) { reviews.value = []; reviewTotal.value = 0 } } finally { reviewLoading.value = false }
}
const loadMoreReviews = () => loadReviews(false)

function scheduleView() {
  if (viewTimer) clearTimeout(viewTimer)
  viewSent = false
  if (!auth.isUser || !product.value) return
  const pid = product.value.id
  viewTimer = setTimeout(() => {
    if (viewSent) return
    viewSent = true
    http.post('/behaviors/batch', { events: [{ eventId: uuid(), type: 'VIEW', productId: pid, dwellMs: 3000, scene: 'PRODUCT_DETAIL' }] }).catch(() => {})
  }, 3000)
}
async function load() {
  loading.value = true
  product.value = null
  similar.value = []
  reviews.value = []
  reviewTotal.value = 0
  previewImage.value = ''
  qty.value = 1
  try {
    const p = await http.get('/products/' + route.params.id)
    product.value = p
    activeImage.value = p.mainImage || (p.images && p.images[0]) || ''
    if (p.isFavorite && !shop.favoriteIds.includes(p.id)) shop.favoriteIds.push(p.id)
    scheduleView()
    await Promise.all([loadSimilar(), loadReviews(true)])
  } catch (e) {
    product.value = null
  } finally { loading.value = false }
}
watch(() => route.params.id, () => { if (route.name === 'product-detail') load() })
onMounted(load)
onBeforeUnmount(() => { if (viewTimer) clearTimeout(viewTimer) })
</script>
