<template>
  <div class="empty" style="background:#fff;border:1px solid var(--line);border-radius:24px;padding:64px 24px">
    <div class="empty__art"><Icon name="shield" :size="40" /></div>
    <div class="badge badge--rose">403 · 无权限访问</div>
    <h4 style="font-size:20px;margin-top:8px">当前账号无法访问该页面</h4>
    <p>普通用户与管理员端相互隔离：管理员账号无法进入购物车、AI 客服等用户端页面；普通用户无法访问管理后台接口。</p>
    <div class="flex gap-8 mt-12">
      <RouterLink class="btn btn-primary" to="/"><Icon name="home" :size="16" />返回商城首页</RouterLink>
      <RouterLink v-if="auth.isAdmin" class="btn btn-outline" to="/admin"><Icon name="layout" :size="16" />进入管理后台</RouterLink>
      <RouterLink v-else class="btn btn-outline" to="/products"><Icon name="grid" :size="16" />逛逛商品</RouterLink>
    </div>
  </div>
</template>
<script setup>
import Icon from '../../components/Icon.vue'
import { useAuthStore } from '../../stores/auth'
const auth = useAuthStore()
</script>
