<template>
  <div class="empty" style="background:#fff;border:1px solid var(--line);border-radius:24px;padding:64px 24px">
    <div class="empty__art"><Icon name="compass" :size="40" /></div>
    <div class="badge badge--gray">404 · 页面不存在</div>
    <h4 style="font-size:20px;margin-top:8px">这条小路暂时没有好物</h4>
    <p>你访问的页面可能已被移动或删除，不妨回首页看看为你准备的个性化推荐。</p>
    <div class="flex gap-8 mt-12">
      <RouterLink class="btn btn-primary" to="/"><Icon name="home" :size="16" />返回首页</RouterLink>
      <RouterLink class="btn btn-outline" to="/products"><Icon name="search" :size="16" />搜索商品</RouterLink>
    </div>
  </div>
</template>
<script setup>
import Icon from '../../components/Icon.vue'
</script>
