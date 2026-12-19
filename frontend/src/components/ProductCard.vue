<template>
  <article ref="root" class="p-card" :class="{ 'p-card--soldout': soldOut }" :data-pid="product.id">
    <div class="p-card__media" @click="go">
      <div class="p-card__badges">
        <span v-if="soldOut" class="badge badge--gray">已售罄</span>
        <span v-else-if="product.originalPrice && Number(product.originalPrice) > Number(product.price)" class="badge badge--rose">限时好价</span>
        <span v-if="reasonCode === 'NEW_EXPLORE'" class="badge badge--yellow">新品</span>
      </div>
      <button class="p-card__fav" :class="{ 'is-on': isFav }" type="button" :aria-label="'收藏 ' + product.name" @click.stop="toggleFav">
        <Icon name="heart" :size="16" />
      </button>
      <img :src="product.mainImage" :alt="product.name" loading="lazy" />
    </div>
    <div class="p-card__body">
      <a class="p-card__title" href="javascript:void(0)" @click.prevent="go">{{ product.name }}</a>
      <div class="p-card__sub">{{ product.subtitle || product.categoryName }}</div>
      <div class="p-card__meta">
        <Stars :rating="product.ratingAvg" />
        <b>{{ Number(product.ratingAvg || 0).toFixed(1) }}</b>
        <span>{{ product.reviewCount || 0 }} 条评价</span>
        <span>· 已售 {{ product.salesCount || 0 }}</span>
      </div>
      <div v-if="reasonCode || showDismiss" class="p-card__footer-reason">
        <ReasonChip v-if="reasonCode" :code="reasonCode" :text="reasonText" />
        <button v-if="showDismiss" class="p-card__dismiss" type="button" @click.stop="$emit('dismiss', product)">不感兴趣</button>
      </div>
      <div class="p-card__foot">
        <div class="p-card__price">
          <span class="price"><span class="sym">¥</span>{{ fmtMoney(product.price) }}</span>
          <span v-if="product.originalPrice && Number(product.originalPrice) > Number(product.price)" class="price-origin">¥{{ fmtMoney(product.originalPrice) }}</span>
        </div>
        <button class="p-card__add" :class="{ 'is-disabled': soldOut }" type="button" :title="soldOut ? '暂时缺货' : '加入购物车'" :aria-label="soldOut ? '暂时缺货' : '加入购物车'" @click.stop="addCart">
          <Icon :name="soldOut ? 'ban' : 'plus'" :size="17" />
        </button>
      </div>
    </div>
  </article>
</template>
<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import Icon from './Icon.vue'
import Stars from './Stars.vue'
import ReasonChip from './ReasonChip.vue'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { useShopStore } from '../stores/shop'
import { toast, toastError } from '../utils/toast'
import { fmtMoney, uuid } from '../utils/format'
import { reportExposure } from '../api/exposure'

const props = defineProps({
  product: { type: Object, required: true },
  reasonCode: { type: String, default: '' },
  reasonText: { type: String, default: '' },
  requestId: { type: String, default: '' },
  scene: { type: String, default: '' },
  position: { type: Number, default: 0 },
  showDismiss: Boolean
})
const emit = defineEmits(['dismiss', 'add'])
const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const shop = useShopStore()
const root = ref(null)
let observer = null
let timer = null
let reported = false

const soldOut = computed(() => props.product.available === false || Number(props.product.stock) <= 0)
const isFav = computed(() => shop.favoriteIds.includes(props.product.id))

function go() {
  if (auth.isUser) {
    const evt = { eventId: uuid(), type: 'CLICK', productId: props.product.id, scene: props.scene || 'PRODUCT_DETAIL' }
    if (props.requestId) { evt.requestId = props.requestId; if (props.position) evt.position = props.position }
    http.post('/behaviors/batch', { events: [evt] }).catch(() => {})
  }
  router.push({ path: '/products/' + props.product.id, query: props.requestId ? { scene: props.scene, requestId: props.requestId, position: props.position } : (props.scene ? { scene: props.scene } : {}) })
}

function needLogin() {
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function toggleFav() {
  if (!auth.isUser) { needLogin(); return }
  try {
    const on = await shop.toggleFavorite(props.product.id)
    toast(on ? '已加入收藏' : '已取消收藏', 'success')
  } catch (e) { toastError(e) }
}

async function addCart() {
  if (!auth.isUser) { needLogin(); return }
  if (soldOut.value) { toast('该商品暂时缺货，看看其他好物吧', 'warn'); return }
  try {
    await http.post('/cart/items', { productId: props.product.id, quantity: 1 })
    await auth.refreshCartCount()
    toast('已加入购物车', 'success')
    emit('add', props.product)
  } catch (e) { toastError(e) }
}

onMounted(() => {
  if (!props.requestId || !auth.isUser || typeof IntersectionObserver === 'undefined') return
  observer = new IntersectionObserver(entries => {
    for (const entry of entries) {
      if (entry.isIntersecting && entry.intersectionRatio >= 0.5) {
        if (!timer && !reported) {
          timer = setTimeout(() => { reported = true; reportExposure(props.requestId, props.product.id); if (observer) observer.disconnect() }, 1000)
        }
      } else if (timer && !reported) { clearTimeout(timer); timer = null }
    }
  }, { threshold: [0, 0.5, 1] })
  if (root.value) observer.observe(root.value)
})
onBeforeUnmount(() => { if (timer) clearTimeout(timer); if (observer) observer.disconnect() })
</script>
