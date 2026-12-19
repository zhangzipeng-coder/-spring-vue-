<template>
  <aside class="card card-pad-sm" style="position:sticky;top:86px">
    <div class="flex items-center gap-12 mb-16" style="padding:4px 4px 12px;border-bottom:1px solid var(--line-soft)">
      <span class="avatar avatar--user">{{ (auth.user?.nickname || '我').slice(0, 1) }}</span>
      <div><div class="fw-600 text-sm">{{ auth.user?.nickname }}</div><div class="text-xs text-muted">@{{ auth.user?.username }}</div></div>
    </div>
    <RouterLink v-for="it in items" :key="it.to" class="side-link" :class="{ 'is-active': route.path === it.to }" :to="it.to">
      <Icon :name="it.icon" :size="18" /><span>{{ it.label }}</span>
    </RouterLink>
  </aside>
</template>
<script setup>
import { useRoute } from 'vue-router'
import Icon from './Icon.vue'
import { useAuthStore } from '../stores/auth'
const route = useRoute()
const auth = useAuthStore()
const items = [
  { to: '/account/profile', label: '资料与偏好', icon: 'user' },
  { to: '/account/favorites', label: '我的收藏', icon: 'heart' },
  { to: '/account/reviews', label: '我的评价', icon: 'star' },
  { to: '/account/tickets', label: '我的工单', icon: 'ticket' }
]
</script>
