<template>
  <div class="ai-products" style="margin-top:10px">
    <div class="text-xs text-muted mb-8" style="display:flex;align-items:center;gap:6px"><Icon name="shopping-bag" :size="14" />为你筛选到的商品（点击卡片查看详情）</div>
    <div class="ai-products__grid" style="display:grid;grid-template-columns:repeat(auto-fill,minmax(190px,1fr));gap:10px">
      <div v-for="(p, idx) in items" :key="p.productId" :ref="el => setCardRef(el, idx)" class="ai-p-card" style="display:flex;gap:10px;padding:10px;border:1px solid var(--line-soft);border-radius:14px;background:#fff;cursor:pointer;transition:all .18s" @click="go(p, idx)">
        <span class="ai-p-card__img" style="width:64px;height:64px;border-radius:11px;overflow:hidden;background:var(--surface-tint);flex:none"><img :src="p.image" :alt="p.name" style="width:100%;height:100%;object-fit:cover" /></span>
        <span class="flex-1" style="min-width:0;display:flex;flex-direction:column;gap:3px">
          <span class="ai-p-card__name" style="font-size:12.5px;font-weight:600;color:var(--ink-900);line-height:1.4;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden">{{ p.name }}</span>
          <span class="ai-p-card__reason" style="font-size:11px;color:var(--brand-700);line-height:1.4">{{ p.reasonText }}</span>
          <span class="ai-p-card__price" style="margin-top:auto"><span class="price" style="font-size:14px"><span class="sym">¥</span>{{ fmtMoney(p.price) }}</span></span>
        </span>
      </div>
    </div>
  </div>
</template>
<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from './Icon.vue'
import http from '../api/http'
import { reportExposure } from '../api/exposure'
import { fmtMoney, uuid } from '../utils/format'

const props = defineProps({ items: { type: Array, default: () => [] }, scene: { type: String, default: 'AI_CHAT' } })
const router = useRouter()
const cardEls = ref([])
const timers = new Map()
let observer = null
function setCardRef(el, idx) { if (el) cardEls.value[idx] = el }
function go(p, idx) {
  http.post('/behaviors/batch', { events: [{ eventId: uuid(), type: 'CLICK', productId: p.productId, scene: 'AI_CHAT', requestId: p.requestId, position: idx + 1 }] }).catch(() => {})
  router.push({ path: '/products/' + p.productId, query: { scene: 'AI_CHAT', requestId: p.requestId, position: idx + 1 } })
}
onMounted(() => {
  if (typeof IntersectionObserver === 'undefined') return
  observer = new IntersectionObserver(entries => {
    for (const entry of entries) {
      const idx = Number(entry.target.dataset.idx)
      const p = props.items[idx]
      if (!p) continue
      if (entry.isIntersecting && entry.intersectionRatio >= 0.5) {
        if (!timers.has(idx)) {
          timers.set(idx, setTimeout(() => { reportExposure(p.requestId, p.productId); timers.delete(idx) }, 1000))
        }
      } else if (timers.has(idx)) { clearTimeout(timers.get(idx)); timers.delete(idx) }
    }
  }, { threshold: [0, 0.5, 1] })
  cardEls.value.forEach((el, idx) => { if (el) { el.dataset.idx = idx; observer.observe(el) } })
})
onBeforeUnmount(() => { if (observer) observer.disconnect(); timers.forEach(t => clearTimeout(t)); timers.clear() })
</script>
