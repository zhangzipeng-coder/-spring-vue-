<template>
  <div>
    <div class="admin-page-head">
      <div><h2>分类管理</h2><div class="sub">固定两级分类：一级分类用于导航，二级分类用于商品归属；启用/禁用与删除受在售商品与子分类约束</div></div>
      <div class="flex gap-8"><button class="btn btn-outline btn-sm" type="button" :disabled="loading" @click="load"><Icon name="refresh" :size="15" :cls="loading ? 'spin' : ''" />刷新</button><button class="btn btn-primary btn-sm" type="button" @click="openEdit(null, null)"><Icon name="plus" :size="15" />新增一级分类</button></div>
    </div>
    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:70%"></div></div>
    <div v-else-if="!tree.length" class="card"><EmptyState icon="grid" title="还没有分类" desc="先创建一级分类，再在分类下添加二级分类。" /></div>
    <div v-else class="grid-2">
      <section v-for="p in tree" :key="p.id" class="card" :style="{ opacity: p.status === 'ENABLED' ? 1 : 0.82 }">
        <div class="panel__head" style="padding:14px 18px">
          <div class="flex items-center gap-8" style="min-width:0">
            <span class="cat-card__icon" style="width:38px;height:38px;border-radius:12px"><Icon :name="categoryIcon(p.name)" :size="19" /></span>
            <div><div class="flex items-center gap-8"><b>{{ p.name }}</b><span class="badge" :class="p.status === 'ENABLED' ? 'badge--green' : 'badge--gray'" style="height:20px;font-size:11px"><span class="dot"></span>{{ p.status === 'ENABLED' ? '启用' : '已禁用' }}</span></div><div class="cell-sub">ID {{ p.id }} · 排序 {{ p.sortNo }} · {{ (p.children || []).length }} 个二级分类</div></div>
          </div>
          <div class="flex gap-8 flex-wrap">
            <button class="link-btn" type="button" :disabled="p.status !== 'ENABLED'" :title="p.status !== 'ENABLED' ? '父分类启用后才能新增二级分类' : ''" @click="openEdit(null, p)"><Icon name="plus" :size="14" />二级分类</button>
            <button class="link-btn" type="button" @click="openEdit(p, null)"><Icon name="edit" :size="14" />编辑</button>
            <button class="link-btn" :class="{ danger: p.status === 'ENABLED' }" type="button" @click="askStatus(p)">{{ p.status === 'ENABLED' ? '禁用' : '启用' }}</button>
            <button class="link-btn danger" type="button" @click="askDelete(p)">删除</button>
          </div>
        </div>
        <div style="padding:6px 18px 14px">
          <div v-if="!(p.children || []).length" class="text-xs text-muted" style="padding:12px 4px">暂无二级分类，点击“二级分类”添加。</div>
          <div v-for="c in p.children" :key="c.id" class="flex items-center justify-between gap-8" style="padding:9px 10px;border-radius:11px;margin-top:6px" :style="{ background: c.status === 'ENABLED' ? 'var(--surface-soft)' : '#F3F6F7' }">
            <div class="flex items-center gap-8" style="min-width:0">
              <span class="dot" :class="c.status === 'ENABLED' ? 'dot--green' : 'dot--gray'"></span>
              <span class="text-sm" :style="{ color: c.status === 'ENABLED' ? 'var(--ink-800)' : 'var(--ink-400)' }">{{ c.name }}</span>
              <span class="text-xs text-muted">ID {{ c.id }} · 排序 {{ c.sortNo }}</span>
              <span v-if="c.status !== 'ENABLED'" class="badge badge--gray badge--sm">已禁用</span>
            </div>
            <div class="flex gap-8" style="flex:none">
              <button class="link-btn" type="button" @click="openEdit(c, p)"><Icon name="edit" :size="13" />编辑</button>
              <button class="link-btn" :class="{ danger: c.status === 'ENABLED' }" type="button" @click="askStatus(c)">{{ c.status === 'ENABLED' ? '禁用' : '启用' }}</button>
              <button class="link-btn danger" type="button" @click="askDelete(c)">删除</button>
            </div>
          </div>
        </div>
      </section>
    </div>

    <Modal :open="editOpen" :title="editForm.id ? '编辑分类' : (editForm.parentId === 0 ? '新增一级分类' : '新增二级分类')" :sub="editForm.parentName ? '所属一级分类：' + editForm.parentName : ''" @close="editOpen = false">
      <div class="form-grid">
        <div class="field span-2"><label class="label">分类名称（1-20 字）</label><input v-model.trim="editForm.name" class="input" maxlength="20" placeholder="请输入分类名称" /><div class="hint">同一父级下分类名称不可重复</div></div>
        <div class="field"><label class="label">排序号（升序展示）</label><input v-model.number="editForm.sortNo" class="input" type="number" placeholder="数值越小越靠前" /></div>
        <div class="field"><label class="label">图标 URL（选填）</label><input v-model.trim="editForm.iconUrl" class="input" maxlength="255" placeholder="如 /uploads/... 或留空" /></div>
      </div>
      <div v-if="editError" class="alert alert--danger mt-12" style="padding:9px 11px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>{{ editError }}</div></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="editOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="editSaving" @click="saveEdit"><Icon v-if="editSaving" name="loader" :size="16" cls="spin" />保存</button></template>
    </Modal>

    <Modal :open="!!confirmState" :title="confirmState?.title || ''" @close="confirmState = null">
      <p class="text-sm" style="line-height:1.8">{{ confirmState?.text }}</p>
      <template #foot><button class="btn btn-ghost" type="button" @click="confirmState = null">取消</button><button class="btn" :class="confirmState?.danger ? 'btn-danger' : 'btn-primary'" type="button" :disabled="acting" @click="runConfirm"><Icon v-if="acting" name="loader" :size="16" cls="spin" />{{ confirmState?.okText || '确认' }}</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import EmptyState from '../../components/EmptyState.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { useShopStore } from '../../stores/shop'
import { categoryIcon } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const shop = useShopStore()
const tree = ref([])
const loading = ref(true)
const error = ref('')
const editOpen = ref(false)
const editSaving = ref(false)
const editError = ref('')
const editForm = reactive({ id: null, parentId: 0, parentName: '', name: '', iconUrl: '', sortNo: 0 })
const confirmState = ref(null)
const acting = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try { tree.value = await http.get('/admin/categories/tree') } catch (e) { error.value = e.message || '分类树加载失败' } finally { loading.value = false }
}
function openEdit(node, parent) {
  editError.value = ''
  if (node) Object.assign(editForm, { id: node.id, parentId: node.parentId, parentName: parent ? parent.name : '', name: node.name, iconUrl: node.iconUrl || '', sortNo: node.sortNo })
  else Object.assign(editForm, { id: null, parentId: parent ? parent.id : 0, parentName: parent ? parent.name : '', name: '', iconUrl: '', sortNo: parent ? (parent.children?.length || 0) + 1 : tree.value.length + 1 })
  editOpen.value = true
}
async function saveEdit() {
  if (!editForm.name || editForm.name.length > 20) { editError.value = '分类名称长度需为 1-20 字'; return }
  if (editForm.sortNo === '' || Number.isNaN(Number(editForm.sortNo))) editForm.sortNo = 0
  editSaving.value = true
  editError.value = ''
  try {
    const body = { name: editForm.name, iconUrl: editForm.iconUrl || null, sortNo: Number(editForm.sortNo) }
    if (editForm.id) await http.put('/admin/categories/' + editForm.id, body)
    else await http.post('/admin/categories', { parentId: editForm.parentId, ...body })
    editOpen.value = false
    shop.loadCategories(true).catch(() => {})
    toast(editForm.id ? '分类已更新' : '分类已创建', 'success')
    await load()
  } catch (e) { editError.value = e.message || '保存失败' } finally { editSaving.value = false }
}
function askStatus(c) {
  const disabling = c.status === 'ENABLED'
  confirmState.value = { title: disabling ? '禁用分类' : '启用分类', text: disabling ? `确定禁用“${c.name}”吗？若该分类或其下级分类仍有在售商品，系统会拒绝禁用；禁用后用户端分类树不再展示该分类。` : `确定启用“${c.name}”吗？启用后用户端分类树会重新展示该分类。`, danger: disabling, okText: disabling ? '确认禁用' : '确认启用', run: async () => { await http.put(`/admin/categories/${c.id}/status`, { status: disabling ? 'DISABLED' : 'ENABLED' }); toast(disabling ? '分类已禁用' : '分类已启用', 'success'); confirmState.value = null; shop.loadCategories(true).catch(() => {}); await load() } }
}
function askDelete(c) {
  confirmState.value = { title: '删除分类', text: `确定删除分类“${c.name}”吗？若该分类下仍有二级分类或任何商品（含草稿、下架），系统会拒绝删除。删除为逻辑删除。`, danger: true, okText: '确认删除', run: async () => { await http.delete('/admin/categories/' + c.id); toast('分类已删除', 'success'); confirmState.value = null; shop.loadCategories(true).catch(() => {}); await load() } }
}
async function runConfirm() {
  if (!confirmState.value?.run) return
  acting.value = true
  try { await confirmState.value.run() } catch (e) { toastError(e) } finally { acting.value = false }
}
onMounted(load)
</script>
