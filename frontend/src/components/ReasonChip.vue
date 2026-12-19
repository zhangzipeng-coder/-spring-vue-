<template>
  <span class="reason-chip" :class="meta.cls" :title="text || meta.label">
    <Icon :name="meta.icon" :size="12" /> {{ text || meta.label }}
  </span>
</template>
<script setup>
import { computed } from 'vue'
import Icon from './Icon.vue'
const props = defineProps({ code: String, text: String })
const MAP = {
  SIMILAR_BEHAVIOR: { label: '相似商品推荐', icon: 'target', cls: '' },
  CART_COOCCUR: { label: '买了又买', icon: 'cart', cls: '' },
  CONTENT_SIMILAR: { label: '内容相似', icon: 'layers', cls: '' },
  COLD_START_PREF: { label: '偏好推荐', icon: 'sparkles', cls: 'reason-chip--pref' },
  PREFERENCE_CATEGORY: { label: '偏好分类', icon: 'heart', cls: 'reason-chip--pref' },
  HOT_CATEGORY: { label: '同类热销', icon: 'flame', cls: 'reason-chip--hot' },
  HOT_GLOBAL: { label: '大家都在买', icon: 'flame', cls: 'reason-chip--hot' },
  NEW_EXPLORE: { label: '新品探索', icon: 'compass', cls: 'reason-chip--explore' },
  AI_FILTER: { label: 'AI 筛选', icon: 'bot', cls: 'reason-chip--ai' }
}
const meta = computed(() => MAP[props.code] || { label: '为你推荐', icon: 'wand', cls: '' })
</script>
