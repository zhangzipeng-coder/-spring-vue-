<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">全部商品</span></nav>
    <div class="page-title-row">
      <div><h1>{{ pageTitle }}</h1><div class="sub">共找到 {{ total }} 件商品，支持关键词、分类与价格区间组合筛选</div></div>
      <div class="filter-bar">
        <div class="input-wrap" style="width:240px"><Icon name="search" :size="16" /><input v-model.trim="filters.q" class="input" placeholder="搜索商品、品牌或标签" @keyup.enter="applyFilters" /></div>
        <button class="btn btn-primary btn-sm" type="button" @click="applyFilters"><Icon name="search" :size="15" />搜索</button>
      </div>
    </div>
    <div style="display:grid;grid-template-columns:232px minmax(0,1fr);gap:22px;align-items:start">
      <aside class="card card-pad-sm" style="position:sticky;top:86px">
        <div class="filter-group">
          <div class="filter-group__title">商品分类</div>
          <button class="filter-link" :class="{ 'is-active': filters.categoryId == null }" type="button" @click="selectCategory(null)">全部分类</button>
          <template v-for="c in categories" :key="c.id">
            <button class="filter-link fw-600" :class="{ 'is-active': filters.categoryId === c.id }" type="button" @click="selectCategory(c.id)">{{ c.name }}</button>
            <button v-for="ch in c.children" :key="ch.id" class="filter-link" style="padding-left:22px" :class="{ 'is-active': filters.categoryId === ch.id }" type="button" @click="selectCategory(ch.id)">{{ ch.name }}</button>
          </template>
        </div>
        <div class="filter-group">
          <div class="filter-group__title">价格区间（元）</div>
          <div class="flex gap-8 items-center">
            <input v-model="filters.minPrice" class="input input--sm" type="number" min="0" placeholder="最低" style="width:100%" />
            <span class="text-muted">-</span>
            <input v-model="filters.maxPrice" class="input input--sm" type="number" min="0" placeholder="最高" style="width:100%" />
          </div>
          <div class="flex gap-8 mt-8">
            <button class="btn btn-soft btn-sm flex-1" type="button" @click="applyFilters">应用</button>
            <button class="btn btn-ghost btn-sm" type="button" @click="resetFilters">重置</button>
          </div>
        </div>
        <div class="filter-group">
          <div class="filter-group__title">快捷价格</div>
          <div class="filter-pills">
            <button v-for="r in quickPrices" :key="r.label" class="pill" type="button" @click="quickPrice(r)">{{ r.label }}</button>
          </div>
        </div>
      </aside>
      <section>
        <div class="panel mb-16">
          <div class="panel__body" style="padding:14px 18px">
            <div class="toolbar-row">
              <div class="flex gap-8 items-center flex-wrap">
                <span class="text-sm text-muted">排序</span>
                <select v-model="filters.sort" class="select select--sm" style="width:150px" @change="applyFilters">
                  <option value="default">综合排序</option>
                  <option value="sales">销量优先</option>
                  <option value="price_asc">价格从低到高</option>
                  <option value="price_desc">价格从高到低</option>
                  <option value="newest">最新上架</option>
                  <option value="rating">评分优先</option>
                </select>
              </div>
              <div class="flex gap-8 items-center flex-wrap">
                <span v-if="filters.q" class="tag tag--brand">关键词：{{ filters.q }}</span>
                <span v-if="categoryLabel" class="tag tag--sky">分类：{{ categoryLabel }}</span>
                <span v-if="filters.minPrice !== '' || filters.maxPrice !== ''" class="tag">价格：{{ filters.minPrice || 0 }} - {{ filters.maxPrice || '不限' }}</span>
              </div>
            </div>
          </div>
        </div>
        <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
        <div v-if="loading" class="product-grid-4">
          <div v-for="i in 8" :key="i" class="card" style="padding:12px"><div class="skeleton" style="height:150px"></div><div class="skeleton skeleton--text mt-12"></div><div class="skeleton skeleton--text" style="width:55%"></div></div>
        </div>
        <template v-else>
          <EmptyState v-if="!list.length" icon="search" title="没有找到匹配的商品" desc="试试更换关键词、放宽价格区间或选择其他分类。">
            <button class="btn btn-primary btn-sm mt-8" type="button" @click="resetFilters">清空筛选条件</button>
          </EmptyState>
          <template v-else>
            <div class="product-grid-4">
              <ProductCard v-for="p in list" :key="p.id" :product="p" :scene="sceneName" />
            </div>
            <Pagination :page="page" :size="size" :total="total" @change="changePage" />
          </template>
        </template>
      </section>
    </div>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import ProductCard from '../../components/ProductCard.vue'
import EmptyState from '../../components/EmptyState.vue'
import Pagination from '../../components/Pagination.vue'
import http from '../../api/http'
import { useShopStore } from '../../stores/shop'
import { useAuthStore } from '../../stores/auth'
import { uuid } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const shop = useShopStore()
const auth = useAuthStore()
const categories = ref([])
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)
const error = ref('')
const filters = reactive({ q: '', categoryId: null, minPrice: '', maxPrice: '', sort: 'default' })
const quickPrices = [{ label: '50 元以下', min: '', max: '50' }, { label: '50-150', min: '50', max: '150' }, { label: '150-300', min: '150', max: '300' }, { label: '300 元以上', min: '300', max: '' }]

const categoryLabel = computed(() => {
  if (filters.categoryId == null) return ''
  for (const c of categories.value) {
    if (c.id === filters.categoryId) return c.name
    for (const ch of c.children || []) if (ch.id === filters.categoryId) return ch.name
  }
  return ''
})
const pageTitle = computed(() => filters.q ? `“${filters.q}”的搜索结果` : (categoryLabel.value || '全部商品'))
const sceneName = computed(() => filters.q ? 'SEARCH_RESULT' : (filters.categoryId ? 'CATEGORY' : 'PRODUCT_LIST'))

function syncFromRoute() {
  filters.q = typeof route.query.q === 'string' ? route.query.q : ''
  filters.categoryId = route.query.categoryId ? Number(route.query.categoryId) : null
  filters.minPrice = route.query.minPrice ?? ''
  filters.maxPrice = route.query.maxPrice ?? ''
  filters.sort = route.query.sort || 'default'
  page.value = route.query.page ? Number(route.query.page) : 1
}
function pushRoute() {
  const query = {}
  if (filters.q) query.q = filters.q
  if (filters.categoryId != null) query.categoryId = filters.categoryId
  if (filters.minPrice !== '') query.minPrice = filters.minPrice
  if (filters.maxPrice !== '') query.maxPrice = filters.maxPrice
  if (filters.sort !== 'default') query.sort = filters.sort
  if (page.value > 1) query.page = page.value
  router.replace({ path: '/products', query })
}
function validate() {
  const min = filters.minPrice === '' ? null : Number(filters.minPrice)
  const max = filters.maxPrice === '' ? null : Number(filters.maxPrice)
  if (min !== null && (Number.isNaN(min) || min < 0)) return '最低价格不能小于 0'
  if (max !== null && (Number.isNaN(max) || max < 0)) return '最高价格不能小于 0'
  if (min !== null && max !== null && min > max) return '最低价格不能高于最高价格'
  return ''
}
function recordSearch() {
  if (!filters.q || !auth.isUser) return
  http.post('/behaviors/batch', { events: [{ eventId: uuid(), type: 'SEARCH', keyword: filters.q.slice(0, 50), scene: 'SEARCH_RESULT' }] }).catch(() => {})
}
async function load() {
  error.value = ''
  const v = validate()
  if (v) { error.value = v; return }
  loading.value = true
  try {
    const params = { page: page.value, size, sort: filters.sort }
    if (filters.q) params.q = filters.q
    if (filters.categoryId != null) params.categoryId = filters.categoryId
    if (filters.minPrice !== '') params.minPrice = Number(filters.minPrice)
    if (filters.maxPrice !== '') params.maxPrice = Number(filters.maxPrice)
    const data = await http.get('/products', { params })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '商品加载失败' } finally { loading.value = false }
}
function applyFilters() {
  page.value = 1
  if (validate()) { error.value = validate(); return }
  pushRoute()
}
function resetFilters() {
  filters.q = ''; filters.categoryId = null; filters.minPrice = ''; filters.maxPrice = ''; filters.sort = 'default'; page.value = 1
  pushRoute()
}
function selectCategory(id) { filters.categoryId = id; applyFilters() }
function quickPrice(r) { filters.minPrice = r.min; filters.maxPrice = r.max; applyFilters() }
function changePage(p) { page.value = p; pushRoute(); window.scrollTo({ top: 0, behavior: 'smooth' }) }

watch(() => route.query, async () => {
  const beforeQ = filters.q
  syncFromRoute()
  await load()
  if (filters.q && filters.q !== beforeQ) recordSearch()
}, { deep: true })
onMounted(async () => {
  try { categories.value = await shop.loadCategories() } catch (e) { categories.value = [] }
  syncFromRoute()
  await load()
  if (filters.q) recordSearch()
})
</script>
