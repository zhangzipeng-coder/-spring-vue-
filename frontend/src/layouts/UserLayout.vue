<template>
  <div>
    <template v-if="!route.meta.bare">
      <header class="site-header">
        <div class="container site-header__inner">
          <RouterLink class="brand" to="/">
            <span class="brand__mark"><Icon name="sparkles" :size="21" /></span>
            <div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">SHIGUANG SELECT</div></div>
          </RouterLink>
          <nav class="main-nav" aria-label="主导航">
            <RouterLink to="/" :class="{ 'is-active': route.path === '/' }"><Icon name="home" :size="16" />首页</RouterLink>
            <RouterLink to="/products" :class="{ 'is-active': route.path.startsWith('/products') }"><Icon name="grid" :size="16" />全部商品</RouterLink>
            <RouterLink v-if="!auth.isAdmin" to="/assistant" :class="{ 'is-active': route.path.startsWith('/assistant') }"><Icon name="bot" :size="16" />AI 客服</RouterLink>
            <RouterLink v-if="auth.isUser" to="/orders" :class="{ 'is-active': route.path.startsWith('/orders') }"><Icon name="receipt" :size="16" />我的订单</RouterLink>
            <RouterLink v-if="auth.isUser" to="/account/profile" :class="{ 'is-active': route.path.startsWith('/account') }"><Icon name="user" :size="16" />个人中心</RouterLink>
          </nav>
          <form class="header-search" role="search" @submit.prevent="submitSearch">
            <Icon name="search" :size="17" />
            <input v-model="keyword" type="search" placeholder="搜索商品、品牌或关键词" aria-label="搜索商品" autocomplete="off" />
            <button type="submit" aria-label="搜索"><Icon name="search" :size="16" /></button>
          </form>
          <div class="header-actions">
            <template v-if="auth.isUser">
              <RouterLink class="header-ai-link" to="/assistant" title="AI 智能客服"><Icon name="sparkles" :size="16" /><span>问 AI 客服</span></RouterLink>
              <RouterLink class="icon-btn header-cart tooltip-host" to="/cart" data-tip="购物车" aria-label="购物车">
                <Icon name="shopping-bag" :size="20" />
                <span v-if="auth.cartCount > 0" class="count-badge">{{ auth.cartCount > 99 ? '99+' : auth.cartCount }}</span>
              </RouterLink>
              <div class="header-user-wrap" style="position:relative">
                <button class="header-user" type="button" aria-haspopup="true" @click.stop="menuOpen = !menuOpen">
                  <span class="avatar avatar--user avatar--sm">{{ (auth.user?.nickname || 'U').slice(0, 1) }}</span>
                  <span style="text-align:left"><span class="header-user__name" style="display:block">{{ auth.user?.nickname }}</span><span class="header-user__meta">普通用户</span></span>
                  <Icon name="chevron-down" :size="14" />
                </button>
                <div v-if="menuOpen" class="menu-pop" style="right:0;top:calc(100% + 8px)" @click="menuOpen = false">
                  <div class="menu-label">我的账户</div>
                  <RouterLink class="menu-item" to="/account/profile"><Icon name="user" :size="17" />个人资料与偏好</RouterLink>
                  <RouterLink class="menu-item" to="/account/favorites"><Icon name="heart" :size="17" />我的收藏</RouterLink>
                  <RouterLink class="menu-item" to="/account/reviews"><Icon name="star" :size="17" />我的评价</RouterLink>
                  <RouterLink class="menu-item" to="/account/tickets"><Icon name="ticket" :size="17" />我的工单</RouterLink>
                  <div class="menu-sep"></div>
                  <button class="menu-item danger" type="button" @click="logout"><Icon name="logout" :size="17" />退出登录</button>
                </div>
              </div>
            </template>
            <template v-else-if="auth.isAdmin">
              <RouterLink class="btn btn-primary btn-sm" to="/admin"><Icon name="shield" :size="15" />进入管理后台</RouterLink>
              <button class="btn btn-ghost btn-sm" type="button" @click="logout"><Icon name="logout" :size="15" />退出</button>
            </template>
            <template v-else>
              <RouterLink class="btn btn-ghost btn-sm" to="/login">登录</RouterLink>
              <RouterLink class="btn btn-primary btn-sm" to="/register">免费注册</RouterLink>
            </template>
          </div>
        </div>
      </header>
      <main class="page">
        <div class="container" :class="{ 'page--narrow': route.meta.narrow }">
          <RouterView />
        </div>
      </main>
      <footer class="site-footer">
        <div class="container">
          <div class="site-footer__grid">
            <div>
              <RouterLink class="brand brand--sm" to="/" style="margin-bottom:12px">
                <span class="brand__mark"><Icon name="sparkles" :size="17" /></span>
                <div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">SHIGUANG SELECT</div></div>
              </RouterLink>
              <p style="font-size:12.5px;color:var(--ink-500);line-height:1.8;max-width:300px">基于 Spring Boot + Vue 的商品推荐系统。用可解释的推荐与有温度的 AI 客服，帮你更快找到真正合适的那一件。</p>
              <div class="footer-tags" style="margin-top:12px"><span class="tag tag--brand">可解释推荐</span><span class="tag tag--sky">AI 智能客服</span><span class="tag">演示数据</span></div>
            </div>
            <div><h5>选购与服务</h5><div class="site-footer__links"><RouterLink to="/products">全部商品</RouterLink><RouterLink to="/assistant">AI 智能客服</RouterLink><RouterLink to="/cart">购物车</RouterLink><RouterLink to="/orders">我的订单</RouterLink><RouterLink to="/account/tickets">售后工单</RouterLink></div></div>
            <div><h5>会员中心</h5><div class="site-footer__links"><RouterLink to="/account/profile">个人资料</RouterLink><RouterLink to="/account/favorites">我的收藏</RouterLink><RouterLink to="/account/reviews">我的评价</RouterLink><RouterLink to="/account/tickets">我的工单</RouterLink></div></div>
            <div><h5>服务保障</h5><div class="site-footer__links"><span>模拟支付 · 不产生真实扣款</span><span>订单状态全程可追溯</span><span>人工留言工作时间处理</span><span>AI 内容仅供参考</span></div></div>
          </div>
          <div class="site-footer__bottom"><span>© 2026 拾光优选 · 基于 Spring Boot + Vue 的商品推荐系统</span><span>青绿 + 天空蓝 · 浅色主题 · 演示数据均为虚构</span></div>
        </div>
      </footer>
    </template>
    <RouterView v-else />
  </div>
</template>
<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../components/Icon.vue'
import { useAuthStore } from '../stores/auth'
import { useShopStore } from '../stores/shop'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const shop = useShopStore()
const keyword = ref('')
const menuOpen = ref(false)

function submitSearch() {
  router.push({ path: '/products', query: keyword.value.trim() ? { q: keyword.value.trim() } : {} })
}
function logout() {
  auth.logout()
  shop.reset()
  menuOpen.value = false
  router.push('/login')
}
function onDocClick() { menuOpen.value = false }
watch(() => route.fullPath, () => {
  menuOpen.value = false
  keyword.value = route.path === '/products' ? (route.query.q || '') : ''
})
function syncShop() {
  if (auth.isUser) { auth.refreshCartCount(); shop.loadFavorites(true) }
}
onMounted(() => {
  document.addEventListener('click', onDocClick)
  syncShop()
  window.addEventListener('sg:cart-changed', syncShop)
})
onBeforeUnmount(() => {
  document.removeEventListener('click', onDocClick)
  window.removeEventListener('sg:cart-changed', syncShop)
})
watch(() => auth.user?.id, syncShop)
</script>
