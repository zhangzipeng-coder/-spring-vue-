<template>
  <div>
    <div class="admin-page-head">
      <div><h2>用户管理</h2><div class="sub">支持按关键词、角色与状态筛选；仅可启停普通用户，禁用后旧令牌立即失效</div></div>
    </div>
    <div class="panel mb-16"><div class="panel__body" style="padding:14px 18px">
      <div class="toolbar-row">
        <div class="flex gap-8 items-center flex-wrap">
          <input v-model.trim="filters.keyword" class="input input--sm" style="width:220px" placeholder="用户名 / 昵称 / 手机号" @keyup.enter="search" />
          <select v-model="filters.role" class="select select--sm" style="width:120px" @change="search"><option value="">全部角色</option><option value="USER">普通用户</option><option value="ADMIN">管理员</option></select>
          <select v-model="filters.status" class="select select--sm" style="width:120px" @change="search"><option value="">全部状态</option><option value="ENABLED">启用</option><option value="DISABLED">禁用</option></select>
          <button class="btn btn-primary btn-sm" type="button" @click="search"><Icon name="search" :size="15" />查询</button>
          <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        </div>
        <span class="text-xs text-muted">共 {{ total }} 位用户</span>
      </div>
    </div></div>
    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <div class="table-wrap">
      <div class="table-scroll"><table class="table">
        <thead><tr><th>ID</th><th>用户</th><th>角色</th><th>状态</th><th>手机号 / 邮箱</th><th>注册时间</th><th>最近登录</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="8" class="text-center text-muted" style="padding:28px">加载中…</td></tr>
          <tr v-else-if="!list.length"><td colspan="8"><div class="empty" style="padding:30px"><p>没有符合条件的用户</p></div></td></tr>
          <template v-else>
          <tr v-for="u in list" :key="u.id">
            <td style="font-family:var(--font-num)">{{ u.id }}</td>
            <td><div class="flex items-center gap-8"><span class="avatar avatar--sm" :class="u.role === 'ADMIN' ? 'avatar--sky' : 'avatar--brand'">{{ (u.nickname || u.username).slice(0, 1) }}</span><div><div class="cell-main">{{ u.nickname }}</div><div class="cell-sub">@{{ u.username }}</div></div></div></td>
            <td><span class="badge" :class="u.role === 'ADMIN' ? 'badge--sky' : 'badge--outline'">{{ statusLabel(u.role) }}</span></td>
            <td><span class="badge" :class="u.status === 'ENABLED' ? 'badge--green' : 'badge--rose'"><span class="dot"></span>{{ statusLabel(u.status) }}</span></td>
            <td><div class="text-sm">{{ u.phone || '—' }}</div><div class="cell-sub">{{ u.email || '未填写邮箱' }}</div></td>
            <td>{{ fmtDate(u.createdAt) }}</td>
            <td>{{ fmtDate(u.lastLoginAt) }}</td>
            <td>
              <span v-if="u.role === 'ADMIN' || u.id === auth.user?.id" class="text-xs text-muted">不可操作</span>
              <button v-else class="link-btn" :class="{ danger: u.status === 'ENABLED' }" type="button" @click="askToggle(u)"><Icon :name="u.status === 'ENABLED' ? 'ban' : 'check-circle'" :size="14" />{{ u.status === 'ENABLED' ? '禁用账号' : '启用账号' }}</button>
            </td>
          </tr>
          </template>
        </tbody>
      </table></div>
    </div>
    <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />
    <Modal :open="!!confirmUser" :title="confirmUser?.status === 'ENABLED' ? '禁用用户账号' : '启用用户账号'" @close="confirmUser = null">
      <p class="text-sm" style="line-height:1.8">确定{{ confirmUser?.status === 'ENABLED' ? '禁用' : '启用' }}用户 <b>{{ confirmUser?.nickname }}（@{{ confirmUser?.username }}）</b> 吗？<template v-if="confirmUser?.status === 'ENABLED'">禁用后该用户现有登录令牌会立即失效，且无法再登录。</template><template v-else>启用后该用户可以重新登录，之前被禁用的旧令牌仍然无效。</template></p>
      <template #foot><button class="btn btn-ghost" type="button" @click="confirmUser = null">取消</button><button class="btn" :class="confirmUser?.status === 'ENABLED' ? 'btn-danger' : 'btn-primary'" type="button" :disabled="acting" @click="toggleStatus"><Icon v-if="acting" name="loader" :size="16" cls="spin" />确认{{ confirmUser?.status === 'ENABLED' ? '禁用' : '启用' }}</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { fmtDate, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const auth = useAuthStore()
const filters = reactive({ keyword: '', role: '', status: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const error = ref('')
const confirmUser = ref(null)
const acting = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = { page: page.value, size }
    if (filters.keyword) params.keyword = filters.keyword
    if (filters.role) params.role = filters.role
    if (filters.status) params.status = filters.status
    const data = await http.get('/admin/users', { params })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '用户列表加载失败' } finally { loading.value = false }
}
function search() { page.value = 1; load() }
function reset() { filters.keyword = ''; filters.role = ''; filters.status = ''; search() }
function askToggle(u) { confirmUser.value = u }
async function toggleStatus() {
  if (!confirmUser.value) return
  const u = confirmUser.value
  const next = u.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  acting.value = true
  try {
    await http.put(`/admin/users/${u.id}/status`, { status: next })
    toast(next === 'DISABLED' ? '账号已禁用，旧令牌立即失效' : '账号已启用', 'success')
    confirmUser.value = null
    await load()
  } catch (e) { toastError(e) } finally { acting.value = false }
}
onMounted(load)
</script>
