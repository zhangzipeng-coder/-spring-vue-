import { createRouter, createWebHistory } from 'vue-router'
import UserLayout from '../layouts/UserLayout.vue'
import AdminLayout from '../layouts/AdminLayout.vue'

const routes = [
  { path: '/login', name: 'login', component: () => import('../views/user/Login.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'register', component: () => import('../views/user/Register.vue'), meta: { title: '注册' } },
  {
    path: '/', component: UserLayout,
    children: [
      { path: '', name: 'home', component: () => import('../views/user/Home.vue'), meta: { title: '首页' } },
      { path: 'products', name: 'products', component: () => import('../views/user/Products.vue'), meta: { title: '全部商品' } },
      { path: 'products/:id', name: 'product-detail', component: () => import('../views/user/ProductDetail.vue'), meta: { title: '商品详情' } },
      { path: 'cart', name: 'cart', component: () => import('../views/user/Cart.vue'), meta: { title: '购物车', requiresAuth: true, role: 'USER' } },
      { path: 'checkout', name: 'checkout', component: () => import('../views/user/Checkout.vue'), meta: { title: '确认订单', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'orders', name: 'orders', component: () => import('../views/user/Orders.vue'), meta: { title: '我的订单', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'orders/:id', name: 'order-detail', component: () => import('../views/user/OrderDetail.vue'), meta: { title: '订单详情', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'account/profile', name: 'account-profile', component: () => import('../views/user/AccountProfile.vue'), meta: { title: '个人资料与偏好', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'account/favorites', name: 'account-favorites', component: () => import('../views/user/AccountFavorites.vue'), meta: { title: '我的收藏', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'account/reviews', name: 'account-reviews', component: () => import('../views/user/AccountReviews.vue'), meta: { title: '我的评价', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'account/tickets', name: 'account-tickets', component: () => import('../views/user/AccountTickets.vue'), meta: { title: '我的工单', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'account/tickets/:id', name: 'ticket-detail', component: () => import('../views/user/TicketDetail.vue'), meta: { title: '工单详情', requiresAuth: true, role: 'USER', narrow: true } },
      { path: 'assistant', name: 'assistant', component: () => import('../views/user/Assistant.vue'), meta: { title: 'AI 智能客服', requiresAuth: true, role: 'USER', bare: true } },
      { path: '403', name: 'forbidden', component: () => import('../views/user/Forbidden.vue'), meta: { title: '无权限访问' } },
      { path: ':pathMatch(.*)*', name: 'not-found', component: () => import('../views/user/NotFound.vue'), meta: { title: '页面不存在' } }
    ]
  },
  {
    path: '/admin', component: AdminLayout, meta: { requiresAuth: true, role: 'ADMIN' },
    children: [
      { path: '', name: 'admin-dashboard', component: () => import('../views/admin/Dashboard.vue'), meta: { title: '经营概览', group: '概览' } },
      { path: 'users', name: 'admin-users', component: () => import('../views/admin/Users.vue'), meta: { title: '用户管理', group: '概览' } },
      { path: 'categories', name: 'admin-categories', component: () => import('../views/admin/Categories.vue'), meta: { title: '分类管理', group: '商品与交易' } },
      { path: 'products', name: 'admin-products', component: () => import('../views/admin/Products.vue'), meta: { title: '商品管理', group: '商品与交易' } },
      { path: 'orders', name: 'admin-orders', component: () => import('../views/admin/Orders.vue'), meta: { title: '订单管理', group: '商品与交易' } },
      { path: 'reviews', name: 'admin-reviews', component: () => import('../views/admin/Reviews.vue'), meta: { title: '评价管理', group: '商品与交易' } },
      { path: 'recommend', name: 'admin-recommend', component: () => import('../views/admin/Recommend.vue'), meta: { title: '推荐运营', group: '推荐与 AI' } },
      { path: 'ai/knowledge', name: 'admin-knowledge', component: () => import('../views/admin/Knowledge.vue'), meta: { title: '知识库管理', group: '推荐与 AI' } },
      { path: 'ai/tickets', name: 'admin-tickets', component: () => import('../views/admin/Tickets.vue'), meta: { title: 'AI 工单管理', group: '推荐与 AI' } },
      { path: 'ai/quality', name: 'admin-quality', component: () => import('../views/admin/Quality.vue'), meta: { title: 'AI 质量评测', group: '推荐与 AI' } },
      { path: 'jobs', name: 'admin-jobs', component: () => import('../views/admin/Jobs.vue'), meta: { title: '任务中心', group: '推荐与 AI' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach(to => {
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '拾光优选'
  let user = null
  try { user = JSON.parse(localStorage.getItem('sg_user') || 'null') } catch (e) { user = null }
  const token = localStorage.getItem('sg_token')
  const logged = !!token && !!user
  if (to.meta.requiresAuth) {
    if (!logged) return { path: '/login', query: { redirect: to.fullPath } }
    if (to.meta.role && user.role !== to.meta.role) return { path: '/403' }
  }
  if ((to.path === '/login' || to.path === '/register') && logged) {
    return user.role === 'ADMIN' ? '/admin' : '/'
  }
  return true
})

export default router
