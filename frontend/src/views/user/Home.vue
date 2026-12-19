<template>
  <div>
    <section class="hero">
      <div class="hero__inner">
        <div>
          <span class="hero__eyebrow"><Icon name="sparkles" :size="16" />可解释的个性化推荐 · AI 导购客服</span>
          <h1 class="hero__title">懂你的<em>商品推荐</em>，<br />也懂你的生活节奏。</h1>
          <p class="hero__desc">四路召回融合重排，每一条推荐都告诉你「为什么推荐」。浏览、收藏、加购都会即时影响结果，还能随时向 AI 客服咨询规则与实时库存。</p>
          <div class="hero__tags">
            <span class="hero-pref"><Icon name="target" :size="14" />相似行为推荐</span>
            <span class="hero-pref"><Icon name="heart" :size="14" />偏好分类匹配</span>
            <span class="hero-pref"><Icon name="flame" :size="14" />时效热度</span>
            <span class="hero-pref"><Icon name="compass" :size="14" />新品探索</span>
          </div>
          <div class="hero__actions">
            <RouterLink class="btn btn-primary btn-lg" to="/products"><Icon name="grid" :size="18" />逛逛全部商品</RouterLink>
            <RouterLink v-if="auth.isUser" class="btn btn-white btn-lg" to="/assistant"><Icon name="bot" :size="18" />问问 AI 客服</RouterLink>
            <RouterLink v-else-if="!auth.isAdmin" class="btn btn-white btn-lg" to="/register"><Icon name="user" :size="18" />注册开启专属推荐</RouterLink>
            <RouterLink v-else class="btn btn-white btn-lg" to="/admin"><Icon name="layout" :size="18" />进入管理后台</RouterLink>
          </div>
          <div class="hero-metrics">
            <div class="hero-metric"><b>{{ productTotal }}+</b><span>在售好物</span></div>
            <div class="hero-metric"><b>{{ categories.length || 8 }}</b><span>一级品类</span></div>
            <div class="hero-metric"><b>4 路</b><span>召回融合</span></div>
            <div class="hero-metric"><b>9 类</b><span>推荐理由</span></div>
          </div>
        </div>
        <div class="hero__visual">
          <div class="hv-deco" style="width:86px;height:86px;left:12px;top:104px;transform:rotate(12deg)"></div>
          <div class="hv-deco" style="width:120px;height:120px;right:8px;bottom:-26px;transform:rotate(-8deg)"></div>
          <div class="hv-card hv-main">
            <div class="hv-img"><img :src="featureProduct?.mainImage || '/uploads/products/cup.svg'" alt="精选好物" /></div>
            <h4>{{ featureProduct?.name || '轻量钛合金保温杯 450ml' }}</h4>
            <div class="row-between" style="display:flex;align-items:center;justify-content:space-between;margin-top:8px">
              <span class="price"><span class="sym">¥</span>{{ fmtMoney(featureProduct?.price || 129) }}</span>
              <span class="reason-chip"><Icon name="target" :size="12" />{{ featureProduct?.reasonText || '基于相似商品为你推荐' }}</span>
            </div>
          </div>
          <div class="hv-float hv-a hv-card"><span class="icon-wrap"><Icon name="flame" :size="17" /></span><div><b>时效热度</b><span>近 7 天行为衰减</span></div></div>
          <div class="hv-float hv-b hv-card"><span class="icon-wrap"><Icon name="heart" :size="17" /></span><div><b>偏好匹配</b><span>分类 · 标签 · 预算</span></div></div>
          <div class="hv-float hv-c hv-card"><span class="icon-wrap"><Icon name="bot" :size="17" /></span><div><b>AI 客服</b><span>查库存 · 查订单</span></div></div>
          <div class="hv-float hv-d hv-card"><span class="icon-wrap"><Icon name="compass" :size="17" /></span><div><b>新品探索</b><span>发现潜力好物</span></div></div>
        </div>
      </div>
    </section>

    <section class="trust-row">
      <div class="trust-item"><span class="trust-item__icon"><Icon name="shield" :size="19" /></span><div><b>模拟支付 · 安全演示</b><span>不接入真实支付，不产生真实扣款</span></div></div>
      <div class="trust-item"><span class="trust-item__icon"><Icon name="truck" :size="19" /></span><div><b>库存实时校验</b><span>下单扣减、取消回补，避免超卖</span></div></div>
      <div class="trust-item"><span class="trust-item__icon"><Icon name="star" :size="19" /></span><div><b>真实评价闭环</b><span>完成订单后可评价，评分即时更新</span></div></div>
      <div class="trust-item"><span class="trust-item__icon"><Icon name="headset" :size="19" /></span><div><b>AI + 人工工单</b><span>AI 无法解决时可留言人工，工作时间处理</span></div></div>
    </section>

    <section class="mb-20">
      <div class="section-head">
        <div><h2><Icon name="grid" :size="21" />精选分类</h2><div class="sub">从数码到母婴，覆盖日常生活的 8 大品类</div></div>
        <RouterLink class="link-btn" to="/products">查看全部商品<Icon name="arrow-right" :size="15" /></RouterLink>
      </div>
      <div class="cat-grid">
        <RouterLink v-for="c in categories.slice(0, 8)" :key="c.id" class="cat-card" :to="{ path: '/products', query: { categoryId: c.id } }">
          <span class="cat-card__icon"><Icon :name="categoryIcon(c.name)" :size="22" /></span>
          <b>{{ c.name }}</b>
          <span>{{ (c.children || []).slice(0, 2).map(x => x.name).join(' · ') || '精选好物' }}</span>
        </RouterLink>
      </div>
    </section>

    <RouterLink v-if="auth.isUser" class="home-ai-card mb-20" to="/assistant">
      <span class="home-ai-card__icon"><Icon name="sparkles" :size="24" /></span>
      <div class="flex-1"><h3>不知道选什么？问问 AI 智能客服</h3><p>「500 元以内送长辈送什么？」「这款保温杯还有货吗？」AI 会查知识库与实时库存，只推荐真实在售商品。</p></div>
      <span class="btn btn-primary btn-sm">去问问<Icon name="arrow-right" :size="15" /></span>
    </RouterLink>

    <section class="mb-20">
      <div class="section-head">
        <div>
          <h2><Icon :name="auth.isUser ? 'sparkles' : 'flame'" :size="21" />{{ auth.isUser ? '为你推荐' : '热销推荐' }}</h2>
          <div class="sub">{{ auth.isUser ? '基于你的行为、偏好与全站热度实时计算，每次换一批都会生成新的推荐请求' : '按累计销量排序的热门好物，登录后可获得带理由的个性化推荐' }}</div>
        </div>
        <div v-if="auth.isUser" class="rec-toolbar">
          <span class="rec-note"><Icon name="refresh" :size="14" />{{ recItems.length ? '已返回 ' + recItems.length + ' 件' : '' }}</span>
          <button class="btn btn-outline btn-sm" type="button" :disabled="recLoading" @click="loadRecommend"><Icon name="shuffle" :size="15" :cls="recLoading ? 'spin' : ''" />换一批</button>
        </div>
      </div>
      <div v-if="recLoading && !recItems.length" class="product-grid-4">
        <div v-for="i in 8" :key="i" class="card" style="padding:12px"><div class="skeleton" style="height:150px"></div><div class="skeleton skeleton--text mt-12"></div><div class="skeleton skeleton--text" style="width:60%"></div></div>
      </div>
      <div v-else-if="recError" class="alert alert--warn"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ recError }}</div><button class="link-btn" @click="loadRecommend">重新加载</button></div>
      <EmptyState v-else-if="!recItems.length" icon="package" title="暂时没有可推荐的商品" desc="可能是筛选条件较严格，稍后再试试或调整你的购物偏好。" />
      <div v-else class="product-grid-4">
        <ProductCard v-for="(it, idx) in recItems" :key="it.productId" :product="cardOf(it)" :reason-code="it.reasonCode" :reason-text="it.reasonText"
          :request-id="recRequestId" scene="HOME_FEED" :position="idx + 1" :show-dismiss="auth.isUser" @dismiss="dismiss(it)" />
      </div>
    </section>

    <div class="two-col section-gap">
      <section>
        <div class="section-head"><div><h2 style="font-size:18px"><Icon name="flame" :size="19" />热销榜单</h2></div><RouterLink class="link-btn" :to="{ path: '/products', query: { sort: 'sales' } }">更多<Icon name="chevron-right" :size="14" /></RouterLink></div>
        <div v-if="hotProducts.length" class="product-grid-4" style="grid-template-columns:repeat(2,minmax(0,1fr))">
          <ProductCard v-for="p in hotProducts.slice(0, 4)" :key="p.id" :product="p" scene="HOME_FEED" />
        </div>
        <div v-else class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:70%"></div></div>
      </section>
      <section>
        <div class="section-head"><div><h2 style="font-size:18px"><Icon name="sparkles" :size="19" />新品上架</h2></div><RouterLink class="link-btn" :to="{ path: '/products', query: { sort: 'newest' } }">更多<Icon name="chevron-right" :size="14" /></RouterLink></div>
        <div v-if="newProducts.length" class="product-grid-4" style="grid-template-columns:repeat(2,minmax(0,1fr))">
          <ProductCard v-for="p in newProducts.slice(0, 4)" :key="p.id" :product="p" scene="HOME_FEED" />
        </div>
        <div v-else class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:70%"></div></div>
      </section>
    </div>

    <Modal :open="prefGuideOpen" title="告诉我们你的偏好" sub="可跳过，稍后也能在「个人中心」修改" @close="skipGuide">
      <div class="field">
        <label class="label">喜欢的分类（最多 5 个）</label>
        <div class="choice-grid">
          <button v-for="c in secondCategories" :key="c.id" type="button" class="choice-chip" :class="{ 'is-on': guide.catIds.includes(c.id) }" @click="toggleGuideCat(c.id)">{{ c.name }}<Icon v-if="guide.catIds.includes(c.id)" name="check" :size="14" /></button>
        </div>
      </div>
      <div class="form-grid mt-12">
        <div class="field"><label class="label">预算下限（元）</label><input v-model="guide.minPrice" class="input" type="number" min="0" placeholder="可不填" /></div>
        <div class="field"><label class="label">预算上限（元）</label><input v-model="guide.maxPrice" class="input" type="number" min="0" placeholder="可不填" /></div>
      </div>
      <div class="field mt-12"><label class="label">偏好标签（用逗号分隔，最多 10 个）</label><input v-model="guide.tagsText" class="input" placeholder="例如：降噪, 蓝牙, 长续航" /></div>
      <template #foot>
        <button class="btn btn-ghost" type="button" @click="skipGuide">先逛逛，稍后再说</button>
        <button class="btn btn-primary" type="button" :disabled="guideSaving" @click="saveGuide"><Icon v-if="guideSaving" name="loader" :size="16" cls="spin" />保存并看看推荐</button>
      </template>
    </Modal>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import ProductCard from '../../components/ProductCard.vue'
import EmptyState from '../../components/EmptyState.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { useShopStore } from '../../stores/shop'
import { categoryIcon, fmtMoney } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const auth = useAuthStore()
const shop = useShopStore()
const router = useRouter()
const categories = ref([])
const productTotal = ref(0)
const recItems = ref([])
const recRequestId = ref('')
const recLoading = ref(false)
const recError = ref('')
const hotProducts = ref([])
const newProducts = ref([])
const featureProduct = ref(null)
const prefGuideOpen = ref(false)
const guideSaving = ref(false)
const guide = reactive({ catIds: [], minPrice: '', maxPrice: '', tagsText: '' })

const secondCategories = computed(() => categories.value.flatMap(c => (c.children || []).map(ch => ({ ...ch, parentName: c.name }))))
const cardOf = it => ({ id: it.productId, name: it.name, subtitle: it.subtitle, mainImage: it.mainImage, price: it.price, originalPrice: it.originalPrice, stock: it.stock, available: it.stock > 0, categoryId: it.categoryId, categoryName: it.categoryName, salesCount: it.salesCount, ratingAvg: it.ratingAvg, reviewCount: it.reviewCount })

async function loadBase() {
  try {
    const [cats, page] = await Promise.all([shop.loadCategories(true), http.get('/products', { params: { page: 1, size: 4, sort: 'sales' } })])
    categories.value = cats || []
    productTotal.value = page.total || 0
    hotProducts.value = page.list || []
    const newest = await http.get('/products', { params: { page: 1, size: 4, sort: 'newest' } })
    newProducts.value = newest.list || []
    if (featureProduct.value == null && hotProducts.value.length) featureProduct.value = hotProducts.value[0]
  } catch (e) { /* 首页基础数据失败不阻塞推荐区 */ }
}
async function loadRecommend() {
  recLoading.value = true
  recError.value = ''
  try {
    if (auth.isUser) {
      const data = await http.get('/recommendations', { params: { scene: 'HOME_FEED', size: 12 } })
      recRequestId.value = data.requestId
      recItems.value = data.items || []
    } else {
      const data = await http.get('/products', { params: { page: 1, size: 8, sort: 'sales' } })
      recRequestId.value = ''
      recItems.value = (data.list || []).map(p => ({ ...p, productId: p.id, reasonCode: '', reasonText: '' }))
    }
  } catch (e) {
    recError.value = e.message || '推荐加载失败，请稍后重试'
  } finally { recLoading.value = false }
}
async function dismiss(it) {
  try {
    await http.post('/recommendations/feedback', { productId: it.productId, scene: 'HOME_FEED', requestId: recRequestId.value, type: 'DISLIKE' })
    recItems.value = recItems.value.filter(x => x.productId !== it.productId)
    toast('已减少此类推荐，30 天内不再推荐该商品', 'info')
  } catch (e) { toastError(e) }
}
function toggleGuideCat(id) {
  const i = guide.catIds.indexOf(id)
  if (i > -1) guide.catIds.splice(i, 1)
  else if (guide.catIds.length < 5) guide.catIds.push(id)
  else toast('最多选择 5 个偏好分类', 'warn')
}
function skipGuide() {
  localStorage.setItem('sg_pref_guide_' + auth.user?.id, '1')
  prefGuideOpen.value = false
}
async function saveGuide() {
  guideSaving.value = true
  try {
    const tags = guide.tagsText.split(/[,，\s]+/).map(s => s.trim()).filter(Boolean).slice(0, 10)
    await http.put('/users/me/preferences', { categoryIds: guide.catIds, minPrice: guide.minPrice === '' ? null : Number(guide.minPrice), maxPrice: guide.maxPrice === '' ? null : Number(guide.maxPrice), tags })
    localStorage.setItem('sg_pref_guide_' + auth.user.id, '1')
    prefGuideOpen.value = false
    toast('偏好已保存，正在为你重新推荐', 'success')
    await loadRecommend()
  } catch (e) { toastError(e) } finally { guideSaving.value = false }
}
async function maybeShowGuide() {
  if (!auth.isUser || !auth.user) return
  if (localStorage.getItem('sg_pref_guide_' + auth.user.id)) return
  try {
    const pref = await http.get('/users/me/preferences')
    const empty = !(pref.categoryIds || []).length && !(pref.tags || []).length && pref.minPrice == null && pref.maxPrice == null
    if (empty && auth.user.id > 33) prefGuideOpen.value = true
    else if (!empty) localStorage.setItem('sg_pref_guide_' + auth.user.id, '1')
  } catch (e) { /* ignore */ }
}
onMounted(async () => {
  await Promise.all([loadBase(), loadRecommend()])
  maybeShowGuide()
})
</script>
