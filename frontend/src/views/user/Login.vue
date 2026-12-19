<template>
  <div class="auth-page">
    <section class="auth-visual">
      <div class="auth-visual__inner">
        <RouterLink class="brand" to="/">
          <span class="brand__mark"><Icon name="sparkles" :size="21" /></span>
          <div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">SHIGUANG SELECT</div></div>
        </RouterLink>
        <h1 class="auth-visual__title">每一次推荐，<br>都有<em>可以解释</em>的理由。</h1>
        <p class="auth-visual__desc">拾光优选基于 Spring Boot + Vue 构建，把「猜你喜欢」变成「懂你喜欢」。登录后即可查看专属推荐、收藏、订单与 AI 智能客服。</p>
        <div class="auth-feature-list">
          <div class="auth-feature"><span class="auth-feature__icon"><Icon name="target" :size="17" /></span><div><b>可解释的个性化推荐</b><span>四路召回融合重排，每条推荐都附带相似行为、偏好品类或热度理由</span></div></div>
          <div class="auth-feature"><span class="auth-feature__icon"><Icon name="bot" :size="17" /></span><div><b>会查数据的 AI 智能客服</b><span>支持政策问答、商品筛选与本人订单查询，并可生成人工工单草稿</span></div></div>
          <div class="auth-feature"><span class="auth-feature__icon"><Icon name="shield" :size="17" /></span><div><b>透明可追溯的交易流程</b><span>模拟支付、库存校验、订单时间线与评价评分闭环完整呈现</span></div></div>
        </div>
      </div>
    </section>
    <section class="auth-panel">
      <div class="auth-card">
        <div class="auth-card__head"><h1>欢迎回来</h1><p>登录你的拾光优选账号，继续发现适合你的好物。</p></div>
        <form class="auth-form" novalidate @submit.prevent="submit">
          <div class="field">
            <label class="label" for="login-username">用户名</label>
            <div class="input-wrap"><Icon name="user" :size="17" /><input id="login-username" v-model.trim="form.username" class="input" type="text" placeholder="请输入用户名" autocomplete="username" /></div>
            <div v-if="errors.username" class="field-error">{{ errors.username }}</div>
          </div>
          <div class="field">
            <label class="label" for="login-password">密码</label>
            <div class="input-wrap"><Icon name="lock" :size="17" />
              <input id="login-password" v-model="form.password" class="input" :type="showPwd ? 'text' : 'password'" placeholder="请输入登录密码" autocomplete="current-password" style="padding-right:44px" />
              <button type="button" class="input-wrap__btn" :aria-label="showPwd ? '隐藏密码' : '显示密码'" @click="showPwd = !showPwd"><Icon :name="showPwd ? 'eye-off' : 'eye'" :size="17" /></button>
            </div>
            <div v-if="errors.password" class="field-error">{{ errors.password }}</div>
          </div>
          <div v-if="errors.global" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div>{{ errors.global }}</div></div>
          <button class="btn btn-primary btn-lg btn-block auth-submit" type="submit" :disabled="loading">
            <Icon v-if="loading" name="loader" :size="18" cls="spin" />{{ loading ? '登录中…' : '登录' }}<Icon v-if="!loading" name="arrow-right" :size="18" />
          </button>
        </form>
        <div class="auth-divider">演示账号 · 一键填入</div>
        <div class="quick-login-grid">
          <button type="button" class="quick-login" :disabled="loading" @click="quick('demo01', 'Demo@123456')">
            <span class="avatar avatar--brand avatar--sm">满</span>
            <span><b>普通用户 · demo01</b><span>浏览推荐、下单与 AI 客服</span></span>
          </button>
          <button type="button" class="quick-login quick-login--admin" :disabled="loading" @click="quick('admin', 'Admin@123456')">
            <span class="avatar avatar--sky avatar--sm">管</span>
            <span><b>管理员 · admin</b><span>经营概览与推荐运营后台</span></span>
          </button>
        </div>
        <div class="login-demo-tip mt-12">演示账号：普通用户 <code>demo01</code> ~ <code>demo32</code>，密码 <code>Demo@123456</code>；管理员 <code>admin</code>，初始密码 <code>Admin@123456</code>（部署时可通过环境变量覆盖）。</div>
        <div class="auth-foot">还没有账号？<RouterLink class="auth-link" to="/register">立即注册</RouterLink></div>
        <p class="auth-terms">登录即表示同意平台规则与隐私说明。演示环境数据均为虚构，模拟支付不产生真实扣款。</p>
      </div>
    </section>
  </div>
</template>
<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import { useAuthStore } from '../../stores/auth'
import { toast } from '../../utils/toast'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const form = reactive({ username: '', password: '' })
const errors = reactive({ username: '', password: '', global: '' })
const showPwd = ref(false)
const loading = ref(false)

function validate() {
  errors.username = form.username ? '' : '请输入用户名'
  errors.password = form.password ? '' : '请输入密码'
  return !errors.username && !errors.password
}
async function doLogin() {
  errors.global = ''
  if (!validate()) return
  loading.value = true
  try {
    const data = await auth.login({ username: form.username, password: form.password })
    if (auth.isAdmin) {
      router.replace('/admin')
    } else {
      const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') && !route.query.redirect.startsWith('/admin') ? route.query.redirect : '/'
      router.replace(redirect)
    }
    toast(`欢迎回来，${data.user.nickname}`, 'success')
  } catch (e) {
    errors.global = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
function submit() { doLogin() }
async function quick(username, password) {
  form.username = username
  form.password = password
  await doLogin()
}
</script>
