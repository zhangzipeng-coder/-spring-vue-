<template>
  <div class="empty">
    <div class="empty__art"><Icon :name="icon" :size="40" /></div>
    <h4>{{ title }}</h4>
    <p v-if="desc">{{ desc }}</p>
    <slot />
  </div>
</template>
<script setup>
import Icon from './Icon.vue'
defineProps({ icon: { type: String, default: 'package' }, title: { type: String, default: '暂无数据' }, desc: { type: String, default: '' } })
</script>
