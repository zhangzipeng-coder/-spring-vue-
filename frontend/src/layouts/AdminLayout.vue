<template>
  <div class="admin-shell">
    <aside class="admin-sidebar">
      <RouterLink class="brand brand--sm" to="/admin">
        <span class="brand__mark"><Icon name="sparkles" :size="17" /></span>
        <div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">ADMIN CONSOLE</div></div>
      </RouterLink>
      <div class="side-badge"><Icon name="shield" :size="14" /><span>管理后台 · 真实数据</span></div>
      <div v-for="g in nav" :key="g.group" class="side-group">
        <div class="side-group__title">{{ g.group }}</div>
        <RouterLink v-for="it in g.items" :key="it.to" class="side-link" :class="{ 'is-active': isActive(it) }" :to="it.to">
          <Icon :name="it.icon" :size="18" /><span>{{ it.label }}</span>
        </RouterLink>
      </div>
      <div class="admin-sidebar__foot">
        <RouterLink class="side-link" to="/"><Icon name="home" :size="18" /><span>返回商城首页</span></RouterLink>
        <div class="side-help"><b>运营提示</b>推荐配置发布后立即对用户端生效；AI 客服需在服务端配置 SILICONFLOW_API_KEY 后启用。</div>
      </div>
    </aside>
    <div class="admin-main">
      <header class="admin-topbar">
        <div class="admin-topbar__title">
          <div class="crumb"><Icon name="layout" :size="12" /><span>管理后台</span><Icon name="chevron-right" :size="12" /><span>{{ route.meta.group || '运营管理' }}</span></div>
          <h1>{{ route.meta.title || '管理后台' }}</h1>
        </div>
        <div class="admin-topbar__actions">
          <RouterLink class="btn btn-outline btn-sm" to="/"><Icon name="shopping-bag" :size="15" />用户端</RouterLink>
          <div style="position:relative">
            <button class="admin-user" type="button" @click.stop="menuOpen = !menuOpen">
              <span class="avatar avatar--user avatar--sm">{{ (auth.user?.nickname || '管').slice(0, 1) }}</span>
              <span style="text-align:left"><span class="admin-user__name" style="display:block">{{ auth.user?.nickname || '管理员' }}</span><span class="admin-user__role">ADMIN · {{ auth.user?.username }}</span></span>
              <Icon name="chevron-down" :size="14" />
            </button>
            <div v-if="menuOpen" class="menu-pop" style="right:0;top:calc(100% + 8px)" @click="menuOpen = false">
              <div class="menu-label">{{ auth.user?.username }} · 管理员</div>
              <RouterLink class="menu-item" to="/"><Icon name="shopping-bag" :size="17" />返回商城首页</RouterLink>
              <div class="menu-sep"></div>
              <button class="menu-item danger" type="button" @click="logout"><Icon name="logout" :size="17" />退出登录</button>
            </div>
          </div>
        </div>
      </header>
      <div class="admin-content">
        <RouterView />
      </div>
    </div>
  </div>
</template>
<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const menuOpen = ref(false)
const nav = [
  { group: '概览', items: [{ to: '/admin', label: '经营概览', icon: 'layout' }, { to: '/admin/users', label: '用户管理', icon: 'users' }] },
  { group: '商品与交易', items: [{ to: '/admin/categories', label: '分类管理', icon: 'grid' }, { to: '/admin/products', label: '商品管理', icon: 'package' }, { to: '/admin/orders', label: '订单管理', icon: 'receipt' }, { to: '/admin/reviews', label: '评价管理', icon: 'star' }] },
  { group: '推荐与 AI', items: [{ to: '/admin/recommend', label: '推荐运营', icon: 'target' }, { to: '/admin/ai/knowledge', label: '知识库', icon: 'book' }, { to: '/admin/ai/tickets', label: 'AI 工单', icon: 'headset' }, { to: '/admin/ai/quality', label: 'AI 质量', icon: 'shield' }, { to: '/admin/jobs', label: '任务中心', icon: 'server' }] }
]
function isActive(it) {
  if (it.to === '/admin') return route.path === '/admin'
  if (it.to === '/admin/ai/tickets') return route.path.startsWith('/admin/ai/tickets') || route.path.startsWith('/admin/tickets')
  return route.path.startsWith(it.to)
}
function logout() {
  auth.logout()
  menuOpen.value = false
  router.push('/login')
}
function onDocClick() { menuOpen.value = false }
onMounted(() => document.addEventListener('click', onDocClick))
onBeforeUnmount(() => document.removeEventListener('click', onDocClick))
</script>
