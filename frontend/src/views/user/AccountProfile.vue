<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/">首页</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">个人资料与偏好</span></nav>
    <div class="page-title-row"><div><h1>个人资料与偏好</h1><div class="sub">管理账号资料、登录密码、推荐偏好与收货地址</div></div></div>
    <div style="display:grid;grid-template-columns:220px minmax(0,1fr);gap:20px;align-items:start">
      <AccountNav />
      <div>
        <section class="card card-pad mb-16">
          <h3 style="font-size:16px" class="mb-16"><Icon name="user" :size="18" style="vertical-align:-3px" /> 基本资料</h3>
          <div v-if="loadingProfile" class="skeleton skeleton--text"></div>
          <div v-else class="flex gap-20 items-start flex-wrap">
            <div class="text-center">
              <div style="width:92px;height:92px;border-radius:28px;overflow:hidden;background:var(--grad-brand-soft);display:grid;place-items:center;border:1px solid var(--line)">
                <img v-if="profile.avatarUrl" :src="profile.avatarUrl" alt="头像" style="width:100%;height:100%;object-fit:cover" />
                <span v-else style="font-size:30px;font-weight:700;color:var(--brand-700)">{{ (profile.nickname || '我').slice(0, 1) }}</span>
              </div>
              <label class="btn btn-outline btn-sm mt-12 upload-btn">
                <Icon v-if="!avatarUploading" name="upload" :size="14" /><Icon v-else name="loader" :size="14" cls="spin" />{{ avatarUploading ? '上传中' : '更换头像' }}
                <input class="file-hidden" type="file" accept="image/jpeg,image/png" @change="uploadAvatar" />
              </label>
              <div class="hint mt-8">JPG/PNG，≤5MB</div>
            </div>
            <div class="flex-1" style="min-width:260px">
              <div class="form-grid">
                <div class="field"><label class="label">用户名（不可修改）</label><input class="input" :value="profile.username" disabled /></div>
                <div class="field"><label class="label">角色</label><input class="input" :value="profile.role === 'ADMIN' ? '管理员' : '普通用户'" disabled /></div>
                <div class="field"><label class="label">昵称</label><input v-model.trim="profileForm.nickname" class="input" maxlength="20" placeholder="2-20 个字符" /></div>
                <div class="field"><label class="label">手机号</label><input v-model.trim="profileForm.phone" class="input" maxlength="11" placeholder="11 位手机号（仅格式校验）" /></div>
                <div class="field span-2"><label class="label">邮箱</label><input v-model.trim="profileForm.email" class="input" maxlength="100" placeholder="用于接收通知（仅格式校验）" /></div>
              </div>
              <div class="flex gap-8 items-center mt-12"><button class="btn btn-primary btn-sm" type="button" :disabled="profileSaving" @click="saveProfile"><Icon v-if="profileSaving" name="loader" :size="15" cls="spin" />保存资料</button><span class="text-xs text-muted">注册于 {{ fmtDate(profile.createdAt) }} · 最近登录 {{ fmtDate(profile.lastLoginAt) }}</span></div>
            </div>
          </div>
        </section>

        <section class="card card-pad mb-16">
          <h3 style="font-size:16px" class="mb-16"><Icon name="target" :size="18" style="vertical-align:-3px" /> 购物偏好 <span class="text-xs text-muted" style="font-weight:400">用于冷启动与偏好召回，保存后立即影响首页推荐</span></h3>
          <div class="field">
            <label class="label">偏好分类（最多 5 个启用的二级分类）</label>
            <div class="choice-grid">
              <button v-for="c in secondCategories" :key="c.id" type="button" class="choice-chip" :class="{ 'is-on': prefForm.categoryIds.includes(c.id) }" @click="togglePrefCat(c.id)">
                <span>{{ c.name }}<span class="text-xs text-muted" style="font-weight:400"> · {{ c.parentName }}</span></span><Icon v-if="prefForm.categoryIds.includes(c.id)" name="check" :size="14" />
              </button>
            </div>
          </div>
          <div class="form-grid mt-16">
            <div class="field"><label class="label">预算下限（元）</label><input v-model="prefForm.minPrice" class="input" type="number" min="0" placeholder="不填表示不限" /></div>
            <div class="field"><label class="label">预算上限（元）</label><input v-model="prefForm.maxPrice" class="input" type="number" min="0" placeholder="不填表示不限" /></div>
            <div class="field span-2"><label class="label">偏好标签（最多 10 个，用逗号分隔，每个 1-20 字）</label><input v-model="prefForm.tagsText" class="input" placeholder="例如：降噪, 蓝牙, 保温杯" /></div>
          </div>
          <div class="flex gap-8 items-center mt-12"><button class="btn btn-primary btn-sm" type="button" :disabled="prefSaving" @click="savePreferences"><Icon v-if="prefSaving" name="loader" :size="15" cls="spin" />保存偏好</button><span class="text-xs text-muted">已选 {{ prefForm.categoryIds.length }}/5 个分类；分类被禁用后读取时会自动忽略</span></div>
        </section>

        <section class="card card-pad mb-16">
          <div class="toolbar-row mb-16"><h3 style="font-size:16px"><Icon name="map-pin" :size="18" style="vertical-align:-3px" /> 收货地址 <span class="text-xs text-muted" style="font-weight:400">最多 20 条</span></h3><button class="btn btn-soft btn-sm" type="button" @click="openAddr()"><Icon name="plus" :size="15" />新增地址</button></div>
          <EmptyState v-if="!addresses.length" icon="map-pin" title="还没有收货地址" desc="添加常用地址后，下单时可直接选择。" />
          <div v-else style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px">
            <div v-for="a in addresses" :key="a.id" class="card card-pad-sm" :style="{ borderColor: a.isDefault ? 'var(--brand-300)' : 'var(--line)' }">
              <div class="flex items-center justify-between gap-8"><b class="text-sm">{{ a.receiverName }} <span class="text-muted" style="font-weight:400">· {{ a.phone }}</span></b><span v-if="a.isDefault" class="badge badge--brand badge--sm">默认</span></div>
              <div class="text-xs text-muted mt-8" style="line-height:1.7">{{ a.province }}{{ a.city }}{{ a.district }} {{ a.detailAddress }}</div>
              <div class="flex gap-8 mt-12" style="justify-content:flex-end">
                <button v-if="!a.isDefault" class="link-btn" type="button" @click="setDefault(a)">设为默认</button>
                <button class="link-btn" type="button" @click="openAddr(a)">编辑</button>
                <button class="link-btn danger" type="button" @click="removeAddr(a)">删除</button>
              </div>
            </div>
          </div>
        </section>

        <section class="card card-pad">
          <h3 style="font-size:16px" class="mb-16"><Icon name="lock" :size="18" style="vertical-align:-3px" /> 修改密码</h3>
          <div class="form-grid">
            <div class="field span-2"><label class="label">当前密码</label><input v-model="pwd.oldPassword" class="input" type="password" autocomplete="current-password" placeholder="请输入当前密码" /></div>
            <div class="field"><label class="label">新密码</label><input v-model="pwd.newPassword" class="input" type="password" autocomplete="new-password" placeholder="8-32 位，含字母和数字" /></div>
            <div class="field"><label class="label">确认新密码</label><input v-model="pwd.confirm" class="input" type="password" autocomplete="new-password" placeholder="再次输入新密码" /></div>
          </div>
          <div class="alert alert--warn mt-12" style="padding:10px 12px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>修改密码后所有旧登录令牌立即失效，需要用新密码重新登录。</div></div>
          <button class="btn btn-outline btn-sm mt-12" type="button" :disabled="pwdSaving" @click="changePwd"><Icon v-if="pwdSaving" name="loader" :size="15" cls="spin" />修改密码并重新登录</button>
        </section>
      </div>
    </div>

    <Modal :open="addrOpen" :title="addrForm.id ? '编辑收货地址' : '新增收货地址'" @close="addrOpen = false">
      <div class="form-grid">
        <div class="field"><label class="label">收货人</label><input v-model.trim="addrForm.receiverName" class="input" maxlength="20" placeholder="2-20 字" /></div>
        <div class="field"><label class="label">手机号</label><input v-model.trim="addrForm.phone" class="input" maxlength="11" placeholder="11 位手机号" /></div>
        <div class="field"><label class="label">省份</label><input v-model.trim="addrForm.province" class="input" maxlength="40" /></div>
        <div class="field"><label class="label">城市</label><input v-model.trim="addrForm.city" class="input" maxlength="40" /></div>
        <div class="field"><label class="label">区/县</label><input v-model.trim="addrForm.district" class="input" maxlength="40" /></div>
        <div class="field"><label class="label">设为默认</label><label class="switch" style="height:42px"><input v-model="addrForm.isDefault" type="checkbox" /><span class="switch__track"></span><span>{{ addrForm.isDefault ? '是' : '否' }}</span></label></div>
        <div class="field span-2"><label class="label">详细地址</label><input v-model.trim="addrForm.detailAddress" class="input" maxlength="200" placeholder="5-200 字" /></div>
      </div>
      <template #foot><button class="btn btn-ghost" type="button" @click="addrOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="addrSaving" @click="saveAddr"><Icon v-if="addrSaving" name="loader" :size="16" cls="spin" />保存</button></template>
    </Modal>
    <Modal :open="!!deleteTarget" title="删除收货地址" @close="deleteTarget = null">
      <p class="text-sm" style="line-height:1.8">确定删除收货地址「{{ deleteTarget?.receiverName }} · {{ deleteTarget?.detailAddress }}」吗？若删除的是默认地址，系统会自动把最近更新的一条设为默认。</p>
      <template #foot><button class="btn btn-ghost" type="button" @click="deleteTarget = null">取消</button><button class="btn btn-danger" type="button" :disabled="addrSaving" @click="confirmDeleteAddr">删除地址</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import AccountNav from '../../components/AccountNav.vue'
import Modal from '../../components/Modal.vue'
import EmptyState from '../../components/EmptyState.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { useShopStore } from '../../stores/shop'
import { fmtDate } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const router = useRouter()
const auth = useAuthStore()
const shop = useShopStore()
const loadingProfile = ref(true)
const profile = reactive({ username: '', nickname: '', avatarUrl: '', phone: '', email: '', role: '', createdAt: '', lastLoginAt: '' })
const profileForm = reactive({ nickname: '', phone: '', email: '' })
const profileSaving = ref(false)
const avatarUploading = ref(false)
const categories = ref([])
const prefForm = reactive({ categoryIds: [], minPrice: '', maxPrice: '', tagsText: '' })
const prefSaving = ref(false)
const addresses = ref([])
const addrOpen = ref(false)
const addrSaving = ref(false)
const addrForm = reactive({ id: null, receiverName: '', phone: '', province: '', city: '', district: '', detailAddress: '', isDefault: false })
const deleteTarget = ref(null)
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const pwdSaving = ref(false)

const secondCategories = computed(() => categories.value.flatMap(c => (c.children || []).map(ch => ({ ...ch, parentName: c.name }))))

async function loadProfile() {
  loadingProfile.value = true
  try {
    const me = await http.get('/users/me')
    Object.assign(profile, me)
    Object.assign(profileForm, { nickname: me.nickname || '', phone: me.phone || '', email: me.email || '' })
  } catch (e) { toastError(e) } finally { loadingProfile.value = false }
}
async function uploadAvatar(e) {
  const file = e.target.files?.[0]; e.target.value = ''
  if (!file) return
  if (file.size > 5 * 1024 * 1024) { toast('图片大小不能超过 5MB', 'danger'); return }
  avatarUploading.value = true
  try {
    const fd = new FormData(); fd.append('file', file); fd.append('scene', 'avatar')
    const res = await http.post('/files/images', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    const updated = await http.put('/users/me', { avatarUrl: res.url })
    profile.avatarUrl = updated.avatarUrl
    auth.user.avatarUrl = updated.avatarUrl
    localStorage.setItem('sg_user', JSON.stringify(auth.user))
    toast('头像已更新', 'success')
  } catch (err) { toastError(err) } finally { avatarUploading.value = false }
}
async function saveProfile() {
  if (profileForm.nickname && (profileForm.nickname.length < 2 || profileForm.nickname.length > 20)) { toast('昵称长度需为 2-20 个字符', 'warn'); return }
  if (profileForm.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(profileForm.email)) { toast('邮箱格式不正确', 'warn'); return }
  if (profileForm.phone && !/^1[3-9]\d{9}$/.test(profileForm.phone)) { toast('手机号格式不正确', 'warn'); return }
  profileSaving.value = true
  try {
    const updated = await http.put('/users/me', { nickname: profileForm.nickname || null, phone: profileForm.phone || '', email: profileForm.email || '' })
    Object.assign(profile, updated)
    auth.user.nickname = updated.nickname; auth.user.avatarUrl = updated.avatarUrl
    localStorage.setItem('sg_user', JSON.stringify(auth.user))
    toast('资料已保存', 'success')
  } catch (e) { toastError(e) } finally { profileSaving.value = false }
}
async function loadPref() {
  try {
    const p = await http.get('/users/me/preferences')
    prefForm.categoryIds = p.categoryIds || []
    prefForm.minPrice = p.minPrice ?? ''
    prefForm.maxPrice = p.maxPrice ?? ''
    prefForm.tagsText = (p.tags || []).join(', ')
  } catch (e) { /* ignore */ }
}
function togglePrefCat(id) {
  const i = prefForm.categoryIds.indexOf(id)
  if (i > -1) prefForm.categoryIds.splice(i, 1)
  else if (prefForm.categoryIds.length < 5) prefForm.categoryIds.push(id)
  else toast('最多选择 5 个偏好分类', 'warn')
}
async function savePreferences() {
  const min = prefForm.minPrice === '' ? null : Number(prefForm.minPrice)
  const max = prefForm.maxPrice === '' ? null : Number(prefForm.maxPrice)
  if (min !== null && (Number.isNaN(min) || min < 0)) { toast('预算下限不能小于 0', 'warn'); return }
  if (max !== null && (Number.isNaN(max) || max < 0)) { toast('预算上限不能小于 0', 'warn'); return }
  if (min !== null && max !== null && min > max) { toast('预算下限不能大于上限', 'warn'); return }
  const tags = prefForm.tagsText.split(/[,，]+/).map(s => s.trim()).filter(Boolean)
  if (tags.length > 10) { toast('偏好标签最多 10 个', 'warn'); return }
  if (tags.some(t => t.length > 20)) { toast('每个偏好标签长度需为 1-20 字', 'warn'); return }
  prefSaving.value = true
  try {
    const res = await http.put('/users/me/preferences', { categoryIds: prefForm.categoryIds, minPrice: min, maxPrice: max, tags })
    prefForm.categoryIds = res.categoryIds || []; prefForm.minPrice = res.minPrice ?? ''; prefForm.maxPrice = res.maxPrice ?? ''; prefForm.tagsText = (res.tags || []).join(', ')
    toast('购物偏好已保存，首页推荐将立即体现偏好', 'success')
  } catch (e) { toastError(e) } finally { prefSaving.value = false }
}
async function loadAddresses() {
  try { addresses.value = await http.get('/users/me/addresses') } catch (e) { toastError(e) }
}
function openAddr(a) {
  if (a) Object.assign(addrForm, { id: a.id, receiverName: a.receiverName, phone: a.phone, province: a.province, city: a.city, district: a.district, detailAddress: a.detailAddress, isDefault: a.isDefault })
  else Object.assign(addrForm, { id: null, receiverName: '', phone: '', province: '', city: '', district: '', detailAddress: '', isDefault: addresses.value.length === 0 })
  addrOpen.value = true
}
async function saveAddr() {
  if (!addrForm.receiverName || addrForm.receiverName.length < 2 || addrForm.receiverName.length > 20) { toast('收货人长度需为 2-20 字', 'warn'); return }
  if (!/^1[3-9]\d{9}$/.test(addrForm.phone)) { toast('请输入 11 位手机号', 'warn'); return }
  if (!addrForm.province || !addrForm.city || !addrForm.district) { toast('请填写省、市、区', 'warn'); return }
  if (!addrForm.detailAddress || addrForm.detailAddress.length < 5 || addrForm.detailAddress.length > 200) { toast('详细地址长度需为 5-200 字', 'warn'); return }
  addrSaving.value = true
  try {
    const body = { receiverName: addrForm.receiverName, phone: addrForm.phone, province: addrForm.province, city: addrForm.city, district: addrForm.district, detailAddress: addrForm.detailAddress, isDefault: addrForm.isDefault }
    if (addrForm.id) await http.put('/users/me/addresses/' + addrForm.id, body)
    else await http.post('/users/me/addresses', body)
    addrOpen.value = false
    toast(addrForm.id ? '地址已更新' : '地址已新增', 'success')
    await loadAddresses()
  } catch (e) { toastError(e) } finally { addrSaving.value = false }
}
async function setDefault(a) {
  try { await http.put(`/users/me/addresses/${a.id}/default`); toast('已设为默认地址', 'success'); await loadAddresses() } catch (e) { toastError(e) }
}
async function confirmDeleteAddr() {
  if (!deleteTarget.value) return
  addrSaving.value = true
  try { await http.delete('/users/me/addresses/' + deleteTarget.value.id); toast('地址已删除', 'success'); deleteTarget.value = null; await loadAddresses() } catch (e) { toastError(e) } finally { addrSaving.value = false }
}
async function changePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) { toast('请填写当前密码与新密码', 'warn'); return }
  if (!/^(?=.*[A-Za-z])(?=.*\d).{8,32}$/.test(pwd.newPassword)) { toast('新密码需为 8-32 位且同时包含字母和数字', 'warn'); return }
  if (pwd.newPassword !== pwd.confirm) { toast('两次输入的新密码不一致', 'warn'); return }
  pwdSaving.value = true
  try {
    await http.put('/users/me/password', { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    toast('密码已修改，请使用新密码重新登录', 'success')
    auth.logout(); shop.reset()
    router.push('/login')
  } catch (e) { toastError(e) } finally { pwdSaving.value = false }
}
onMounted(async () => {
  loadProfile()
  loadPref()
  loadAddresses()
  try { categories.value = await shop.loadCategories() } catch (e) { categories.value = [] }
})
</script>
