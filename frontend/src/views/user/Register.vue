<template>
  <div class="auth-page">
    <section class="auth-visual">
      <div class="auth-visual__inner">
        <RouterLink class="brand" to="/">
          <span class="brand__mark"><Icon name="sparkles" :size="21" /></span>
          <div class="brand__text"><div class="brand__name">拾光优选</div><div class="brand__sub">SHIGUANG SELECT</div></div>
        </RouterLink>
        <h1 class="auth-visual__title">注册拾光优选，<br>让好物<em>主动找到你</em>。</h1>
        <p class="auth-visual__desc">只需 30 秒完成注册。告诉我们你偏好的品类与价格带，推荐引擎会从第一刻起就为你提供带理由的个性化推荐。</p>
        <div class="auth-feature-list">
          <div class="auth-feature"><span class="auth-feature__icon"><Icon name="sparkles" :size="17" /></span><div><b>注册即登录</b><span>无需等待，完成后直接获得 24 小时有效的登录令牌</span></div></div>
          <div class="auth-feature"><span class="auth-feature__icon"><Icon name="target" :size="17" /></span><div><b>越用越懂你的推荐</b><span>浏览、收藏、加购都会即时影响推荐结果，并可随时调整购物偏好</span></div></div>
          <div class="auth-feature"><span class="auth-feature__icon"><Icon name="shield" :size="17" /></span><div><b>隐私友好</b><span>个人数据仅用于本系统购物、推荐与客服流程，AI 请求前自动脱敏</span></div></div>
        </div>
      </div>
    </section>
    <section class="auth-panel">
      <div class="auth-card">
        <div class="auth-card__head"><h1>创建账号</h1><p>填写基本信息即可开始你的拾光之旅。</p></div>
        <form class="auth-form" novalidate @submit.prevent="submit">
          <div class="field">
            <label class="label" for="reg-username">用户名</label>
            <div class="input-wrap"><Icon name="user" :size="17" /><input id="reg-username" v-model.trim="form.username" class="input" type="text" placeholder="4-20 位，字母开头，可含数字与下划线" autocomplete="username" /></div>
            <div v-if="errors.username" class="field-error">{{ errors.username }}</div>
          </div>
          <div class="field">
            <label class="label" for="reg-nickname">昵称（选填）</label>
            <div class="input-wrap"><Icon name="smile" :size="17" /><input id="reg-nickname" v-model.trim="form.nickname" class="input" type="text" placeholder="2-20 个字符，留空默认使用用户名" /></div>
            <div v-if="errors.nickname" class="field-error">{{ errors.nickname }}</div>
          </div>
          <div class="field">
            <label class="label" for="reg-password">密码</label>
            <div class="input-wrap"><Icon name="lock" :size="17" />
              <input id="reg-password" v-model="form.password" class="input" :type="showPwd ? 'text' : 'password'" placeholder="8-32 位，需同时包含字母与数字" autocomplete="new-password" style="padding-right:44px" />
              <button type="button" class="input-wrap__btn" aria-label="显示或隐藏密码" @click="showPwd = !showPwd"><Icon :name="showPwd ? 'eye-off' : 'eye'" :size="17" /></button>
            </div>
            <div v-if="form.password" class="progress progress--sm mt-8"><div class="progress__bar" :style="{ width: strength + '%' }" :class="{ }"></div></div>
            <div class="hint mt-8">密码强度：{{ strengthLabel }}</div>
            <div v-if="errors.password" class="field-error">{{ errors.password }}</div>
          </div>
          <div class="field">
            <label class="label" for="reg-confirm">确认密码</label>
            <div class="input-wrap"><Icon name="lock" :size="17" /><input id="reg-confirm" v-model="form.confirm" class="input" type="password" placeholder="请再次输入密码" autocomplete="new-password" /></div>
            <div v-if="errors.confirm" class="field-error">{{ errors.confirm }}</div>
          </div>
          <label class="check"><input v-model="form.agree" type="checkbox" /><span class="check__box"><Icon name="check" :size="12" /></span>我已阅读并同意平台规则与隐私说明</label>
          <div v-if="errors.agree" class="field-error">{{ errors.agree }}</div>
          <div v-if="errors.global" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div>{{ errors.global }}</div></div>
          <button class="btn btn-primary btn-lg btn-block auth-submit" type="submit" :disabled="loading">
            <Icon v-if="loading" name="loader" :size="18" cls="spin" />{{ loading ? '注册中…' : '注册并登录' }}<Icon v-if="!loading" name="arrow-right" :size="18" />
          </button>
        </form>
        <div class="auth-foot">已有账号？<RouterLink class="auth-link" to="/login">返回登录</RouterLink></div>
      </div>
    </section>
  </div>
</template>
<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import { useAuthStore } from '../../stores/auth'
import { toast } from '../../utils/toast'

const router = useRouter()
const auth = useAuthStore()
const form = reactive({ username: '', nickname: '', password: '', confirm: '', agree: true })
const errors = reactive({ username: '', nickname: '', password: '', confirm: '', agree: '', global: '' })
const loading = ref(false)
const showPwd = ref(false)
const strength = computed(() => {
  const p = form.password
  let s = 0
  if (p.length >= 8) s += 35
  if (/[A-Za-z]/.test(p) && /\d/.test(p)) s += 35
  if (/[^A-Za-z0-9]/.test(p) || p.length >= 12) s += 30
  return Math.min(100, s)
})
const strengthLabel = computed(() => strength.value >= 90 ? '强' : strength.value >= 60 ? '中' : strength.value > 0 ? '弱' : '—')

function validate() {
  errors.username = /^[A-Za-z][A-Za-z0-9_]{3,19}$/.test(form.username) ? '' : '用户名需为 4-20 位，字母开头，仅字母、数字、下划线'
  errors.nickname = !form.nickname || (form.nickname.length >= 2 && form.nickname.length <= 20) ? '' : '昵称长度需为 2-20 个字符'
  errors.password = /^(?=.*[A-Za-z])(?=.*\d).{8,32}$/.test(form.password) ? '' : '密码需为 8-32 位且同时包含字母和数字'
  errors.confirm = form.confirm === form.password && form.confirm ? '' : '两次输入的密码不一致'
  errors.agree = form.agree ? '' : '请先阅读并同意平台规则与隐私说明'
  return !errors.username && !errors.nickname && !errors.password && !errors.confirm && !errors.agree
}
async function submit() {
  errors.global = ''
  if (!validate()) return
  loading.value = true
  try {
    await auth.register({ username: form.username, password: form.password, nickname: form.nickname || null })
    toast('注册成功，已自动登录', 'success')
    router.replace('/')
  } catch (e) {
    errors.global = e.message || '注册失败'
  } finally {
    loading.value = false
  }
}
</script>
