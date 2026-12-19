<template>
  <div class="pagination">
    <span v-if="total > 0" class="pagination__info">共 {{ total }} 条 · 第 {{ page }} / {{ pages }} 页</span>
    <span v-else class="pagination__info">共 0 条</span>
    <button class="page-btn" :disabled="page <= 1" @click="$emit('change', page - 1)"><Icon name="chevron-left" :size="15" /></button>
    <template v-for="p in pageList" :key="p">
      <button v-if="p !== '...'" class="page-btn" :class="{ 'is-active': p === page }" @click="$emit('change', p)">{{ p }}</button>
      <span v-else class="hint">…</span>
    </template>
    <button class="page-btn" :disabled="page >= pages" @click="$emit('change', page + 1)"><Icon name="chevron-right" :size="15" /></button>
  </div>
</template>
<script setup>
import { computed } from 'vue'
import Icon from './Icon.vue'
const props = defineProps({ page: { type: Number, default: 1 }, size: { type: Number, default: 10 }, total: { type: Number, default: 0 } })
defineEmits(['change'])
const pages = computed(() => Math.max(1, Math.ceil(props.total / props.size)))
const pageList = computed(() => {
  const total = pages.value, cur = props.page
  if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1)
  const arr = [1]
  if (cur > 4) arr.push('...')
  for (let i = Math.max(2, cur - 1); i <= Math.min(total - 1, cur + 1); i++) arr.push(i)
  if (cur < total - 3) arr.push('...')
  arr.push(total)
  return arr
})
</script>
