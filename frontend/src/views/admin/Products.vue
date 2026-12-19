<template>
  <div>
    <div class="admin-page-head">
      <div><h2>商品管理</h2><div class="sub">新建商品默认为草稿；编辑采用 version 乐观锁；仅从未出现在订单项的商品可删除</div></div>
      <button class="btn btn-primary btn-sm" type="button" @click="openCreate"><Icon name="plus" :size="15" />新增商品</button>
    </div>
    <div class="panel mb-16"><div class="panel__body" style="padding:14px 18px">
      <div class="toolbar-row">
        <div class="flex gap-8 items-center flex-wrap">
          <input v-model.trim="filters.keyword" class="input input--sm" style="width:220px" placeholder="商品名称关键词" @keyup.enter="search" />
          <select v-model="filters.categoryId" class="select select--sm" style="width:170px" @change="search"><option value="">全部分类</option><template v-for="p in categories" :key="p.id"><option :value="p.id">{{ p.name }}（全部）</option><option v-for="c in p.children" :key="c.id" :value="c.id">　{{ c.name }}</option></template></select>
          <select v-model="filters.status" class="select select--sm" style="width:120px" @change="search"><option value="">全部状态</option><option value="DRAFT">草稿</option><option value="ON_SALE">在售</option><option value="OFF_SHELF">已下架</option></select>
          <button class="btn btn-primary btn-sm" type="button" @click="search"><Icon name="search" :size="15" />查询</button>
          <button class="btn btn-ghost btn-sm" type="button" @click="reset">重置</button>
        </div>
        <span class="text-xs text-muted">共 {{ total }} 件商品</span>
      </div>
    </div></div>
    <div v-if="error" class="alert alert--danger mb-16"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <div class="table-wrap">
      <div class="table-scroll"><table class="table">
        <thead><tr><th>商品</th><th>分类</th><th class="col-num">售价 / 原价</th><th class="col-num">库存 / 销量</th><th class="col-num">评分 / 评价</th><th>状态</th><th>版本 / 更新</th><th>操作</th></tr></thead>
        <tbody>
          <tr v-if="loading"><td colspan="8" class="text-center text-muted" style="padding:28px">加载中…</td></tr>
          <tr v-else-if="!list.length"><td colspan="8"><div class="empty" style="padding:30px"><p>没有符合条件的商品</p></div></td></tr>
          <template v-else>
            <tr v-for="p in list" :key="p.id">
              <td><div class="table-product"><span class="table-product__img"><img :src="p.mainImage" :alt="p.name" /></span><div><div class="cell-main">{{ p.name }}</div><div class="cell-sub">ID {{ p.id }}</div></div></div></td>
              <td>{{ p.categoryName }}</td>
              <td class="col-num"><div class="fw-600" style="color:var(--rose-600)">¥{{ fmtMoney(p.price) }}</div></td>
              <td class="col-num"><div :style="{ color: p.stock <= 0 ? 'var(--rose-600)' : '', fontWeight: 600 }">{{ p.stock }}</div><div class="cell-sub">{{ p.salesCount }}</div></td>
              <td class="col-num"><div>{{ Number(p.ratingAvg || 0).toFixed(2) }}</div><div class="cell-sub">{{ p.reviewCount }} 条</div></td>
              <td><span class="badge" :class="statusClass(p.status)"><span class="dot"></span>{{ statusLabel(p.status) }}</span><div v-if="p.status === 'ON_SALE' && p.stock <= 0" class="cell-sub" style="color:var(--rose-600)">已售罄</div></td>
              <td><div class="text-xs">v{{ p.version }}</div><div class="cell-sub">{{ fmtDate(p.updatedAt) }}</div></td>
              <td>
                <div class="table-actions">
                  <button class="link-btn" type="button" @click="openEdit(p)"><Icon name="edit" :size="14" />编辑</button>
                  <button v-if="p.status !== 'ON_SALE'" class="link-btn" type="button" @click="askAction('onSale', p)">上架</button>
                  <button v-else class="link-btn" type="button" @click="askAction('offShelf', p)">下架</button>
                  <button class="link-btn danger" type="button" @click="askAction('delete', p)">删除</button>
                </div>
              </td>
            </tr>
          </template>
        </tbody>
      </table></div>
    </div>
    <Pagination :page="page" :size="size" :total="total" @change="p => { page = p; load() }" />

    <Modal :open="editOpen" :title="form.id ? '编辑商品' : '新增商品（草稿）'" :sub="form.id ? '当前版本 v' + form.version + '，保存后版本号 +1' : '新建商品默认状态为草稿，完善信息后可上架'" size="xl" @close="editOpen = false">
      <div class="form-grid form-grid--3">
        <div class="field span-2"><label class="label">商品名称（2-100 字）</label><input v-model.trim="form.name" class="input" maxlength="100" placeholder="商品名称" /></div>
        <div class="field"><label class="label">所属二级分类</label><select v-model="form.categoryId" class="select"><option :value="null" disabled>请选择分类</option><option v-for="c in enabledChildren" :key="c.id" :value="c.id">{{ c.parentName }} / {{ c.name }}</option></select></div>
        <div class="field"><label class="label">副标题 / 卖点（≤150 字）</label><input v-model.trim="form.subtitle" class="input" maxlength="150" placeholder="一句话卖点" /></div>
        <div class="field"><label class="label">品牌（≤60 字）</label><input v-model.trim="form.brand" class="input" maxlength="60" placeholder="品牌名称" /></div>
        <div class="field"><label class="label">单位</label><input v-model.trim="form.unit" class="input" maxlength="10" placeholder="默认 件" /></div>
        <div class="field"><label class="label">售价（元，&gt;0）</label><input v-model="form.price" class="input" type="number" min="0.01" step="0.01" placeholder="0.00" /></div>
        <div class="field"><label class="label">划线原价（选填，≥售价）</label><input v-model="form.originalPrice" class="input" type="number" min="0" step="0.01" placeholder="不填则无原价" /></div>
        <div class="field"><label class="label">库存（≥0）</label><input v-model="form.stock" class="input" type="number" min="0" step="1" placeholder="0" /></div>
      </div>
      <div class="field mt-12">
        <label class="label">商品图集（1-6 张 JPG/PNG，≤5MB；点击缩略图设为主图）</label>
        <div class="upload-thumbs">
          <div v-for="(img, i) in form.images" :key="img + i" class="upload-thumb" :style="{ width: '92px', height: '92px', border: img === form.mainImage ? '2px solid var(--brand-500)' : '1px solid var(--line)', cursor: 'pointer' }" @click="form.mainImage = img">
            <img :src="img" alt="商品图" />
            <span v-if="img === form.mainImage" class="badge badge--brand" style="position:absolute;left:4px;bottom:4px;height:18px;font-size:10px;padding:0 5px">主图</span>
            <button class="upload-thumb__x" type="button" aria-label="移除图片" @click.stop="removeImage(i)"><Icon name="close" :size="12" /></button>
          </div>
          <label v-if="form.images.length < 6" class="dropzone upload-btn" style="width:92px;height:92px;padding:6px">
            <Icon v-if="!uploading" name="upload" :size="19" /><Icon v-else name="loader" :size="19" cls="spin" /><span class="text-xs">{{ uploading ? '上传中' : '上传图片' }}</span>
            <input class="file-hidden" type="file" accept="image/jpeg,image/png" multiple @change="uploadImages" />
          </label>
        </div>
        <div v-if="!form.images.length" class="hint mt-8">至少上传 1 张商品图片；第一张上传的图片会默认作为主图。</div>
      </div>
      <div class="form-grid mt-12">
        <div class="field span-2"><label class="label">标签（最多 10 个，用逗号分隔，每个 1-20 字）</label><input v-model="form.tagsText" class="input" placeholder="例如：降噪, 蓝牙, 长续航" /></div>
        <div class="field span-2"><label class="label">商品描述（≤10000 字，纯文本或受限 Markdown）</label><textarea v-model="form.description" class="textarea" style="min-height:96px" maxlength="10000" placeholder="介绍商品材质、规格、使用场景等静态信息；价格、库存、销量等动态字段不会进入商品知识文档。"></textarea></div>
      </div>
      <div class="field mt-12">
        <div class="toolbar-row"><label class="label" style="margin:0">商品属性（最多 20 项，例如 材质 / 容量 / 适用人群）</label><button class="btn btn-soft btn-sm" type="button" :disabled="form.attributes.length >= 20" @click="form.attributes.push({ name: '', value: '' })"><Icon name="plus" :size="14" />添加属性</button></div>
        <div v-for="(a, i) in form.attributes" :key="i" class="flex gap-8 items-center mt-8">
          <input v-model.trim="a.name" class="input input--sm" maxlength="30" placeholder="属性名，如 材质" style="width:180px" />
          <input v-model.trim="a.value" class="input input--sm flex-1" maxlength="100" placeholder="属性值，如 食品级钛合金" />
          <button class="icon-btn" style="width:32px;height:32px" type="button" aria-label="删除属性" @click="form.attributes.splice(i, 1)"><Icon name="trash" :size="14" /></button>
        </div>
      </div>
      <div v-if="formError" class="alert alert--danger mt-12" style="padding:9px 11px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>{{ formError }}</div></div>
      <template #foot><button class="btn btn-ghost" type="button" @click="editOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="saving || uploading" @click="saveProduct"><Icon v-if="saving" name="loader" :size="16" cls="spin" />{{ form.id ? '保存修改' : '创建草稿' }}</button></template>
    </Modal>

    <Modal :open="!!confirmState" :title="confirmState?.title || ''" @close="confirmState = null">
      <p class="text-sm" style="line-height:1.8">{{ confirmState?.text }}</p>
      <template #foot><button class="btn btn-ghost" type="button" @click="confirmState = null">取消</button><button class="btn" :class="confirmState?.danger ? 'btn-danger' : 'btn-primary'" type="button" :disabled="acting" @click="runConfirm"><Icon v-if="acting" name="loader" :size="16" cls="spin" />{{ confirmState?.okText || '确认' }}</button></template>
    </Modal>
  </div>
</template>
<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Icon from '../../components/Icon.vue'
import Pagination from '../../components/Pagination.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { useShopStore } from '../../stores/shop'
import { fmtDate, fmtMoney, statusLabel } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const shop = useShopStore()
const categories = ref([])
const filters = reactive({ keyword: '', categoryId: '', status: '' })
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const loading = ref(false)
const error = ref('')
const editOpen = ref(false)
const saving = ref(false)
const uploading = ref(false)
const formError = ref('')
const confirmState = ref(null)
const acting = ref(false)
const emptyForm = () => ({ id: null, categoryId: null, name: '', subtitle: '', brand: '', price: '', originalPrice: '', stock: 0, unit: '件', mainImage: '', images: [], description: '', tagsText: '', attributes: [], version: 0, status: 'DRAFT' })
const form = reactive(emptyForm())
const enabledChildren = computed(() => {
  const arr = []
  for (const p of categories.value) {
    if (p.status !== 'ENABLED') continue
    for (const c of p.children || []) if (c.status === 'ENABLED') arr.push({ ...c, parentName: p.name })
  }
  return arr
})
const statusClass = s => ({ ON_SALE: 'badge--green', DRAFT: 'badge--gray', OFF_SHELF: 'badge--rose' }[s] || '')

async function loadCategories() {
  try { categories.value = await http.get('/admin/categories/tree') } catch (e) { categories.value = [] }
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    const params = { page: page.value, size }
    if (filters.keyword) params.keyword = filters.keyword
    if (filters.categoryId) params.categoryId = filters.categoryId
    if (filters.status) params.status = filters.status
    const data = await http.get('/admin/products', { params })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) { error.value = e.message || '商品列表加载失败' } finally { loading.value = false }
}
function search() { page.value = 1; load() }
function reset() { filters.keyword = ''; filters.categoryId = ''; filters.status = ''; search() }
function openCreate() {
  Object.assign(form, emptyForm())
  if (enabledChildren.value.length) form.categoryId = enabledChildren.value[0].id
  formError.value = ''
  editOpen.value = true
}
async function openEdit(p) {
  formError.value = ''
  try {
    const d = await http.get('/admin/products/' + p.id)
    Object.assign(form, {
      id: d.id, categoryId: d.categoryId, name: d.name || '', subtitle: d.subtitle || '', brand: d.brand || '',
      price: d.price ?? '', originalPrice: d.originalPrice ?? '', stock: d.stock ?? 0, unit: d.unit || '件',
      mainImage: d.mainImage || '', images: d.images || [], description: d.description || '',
      tagsText: (d.tags || []).join(', '), attributes: (d.attributes || []).map(a => ({ name: a.name || '', value: a.value || '' })),
      version: d.version ?? 0, status: d.status
    })
    editOpen.value = true
  } catch (e) { toastError(e) }
}
async function uploadImages(e) {
  const files = Array.from(e.target.files || []); e.target.value = ''
  if (!files.length) return
  if (form.images.length + files.length > 6) { toast('图集最多 6 张图片', 'warn'); return }
  uploading.value = true
  try {
    for (const file of files) {
      if (form.images.length >= 6) break
      if (file.size > 5 * 1024 * 1024) { toast(`「${file.name}」超过 5MB，已跳过`, 'warn'); continue }
      const fd = new FormData(); fd.append('file', file); fd.append('scene', 'product')
      const res = await http.post('/files/images', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
      form.images.push(res.url)
      if (!form.mainImage) form.mainImage = res.url
    }
  } catch (err) { toastError(err) } finally { uploading.value = false }
}
function removeImage(i) {
  const removed = form.images.splice(i, 1)[0]
  if (removed === form.mainImage) form.mainImage = form.images[0] || ''
}
async function saveProduct() {
  formError.value = ''
  const price = Number(form.price); const stock = Number(form.stock)
  if (!form.categoryId) { formError.value = '请选择所属二级分类'; return }
  if (!form.name || form.name.length < 2 || form.name.length > 100) { formError.value = '商品名称长度需为 2-100 字'; return }
  if (!Number.isFinite(price) || price <= 0) { formError.value = '售价必须大于 0'; return }
  if (!Number.isInteger(stock) || stock < 0) { formError.value = '库存必须为不小于 0 的整数'; return }
  if (form.originalPrice !== '' && Number(form.originalPrice) > 0 && Number(form.originalPrice) < price) { formError.value = '划线原价不能低于售价'; return }
  if (!form.images.length) { formError.value = '请至少上传 1 张商品图片'; return }
  if (!form.images.includes(form.mainImage)) { formError.value = '主图必须在图集中，请点击缩略图选择主图'; return }
  const tags = form.tagsText.split(/[,，]+/).map(s => s.trim()).filter(Boolean)
  if (tags.length > 10) { formError.value = '标签最多 10 个'; return }
  if (tags.some(t => t.length > 20)) { formError.value = '每个标签长度需为 1-20 字'; return }
  const attributes = form.attributes.filter(a => a.name || a.value)
  if (attributes.some(a => !a.name || !a.value)) { formError.value = '商品属性名称和值不能为空，或删除空行'; return }
  const body = {
    categoryId: Number(form.categoryId), name: form.name, subtitle: form.subtitle || null, brand: form.brand || null,
    price, originalPrice: form.originalPrice === '' ? null : Number(form.originalPrice), stock, unit: form.unit || '件',
    mainImage: form.mainImage, images: form.images, description: form.description || null, tags, attributes
  }
  if (form.id) body.version = form.version
  saving.value = true
  try {
    if (form.id) await http.put('/admin/products/' + form.id, body)
    else await http.post('/admin/products', body)
    editOpen.value = false
    toast(form.id ? '商品已保存' : '商品草稿已创建', 'success')
    shop.loadCategories(true).catch(() => {})
    await load()
  } catch (e) {
    if (e.code === 'PRODUCT_VERSION_CONFLICT') { formError.value = '商品已被其他操作修改（版本冲突），请关闭后重新打开编辑'; await load() }
    else formError.value = e.message || '保存失败'
  } finally { saving.value = false }
}
function askAction(type, p) {
  if (type === 'onSale') {
    confirmState.value = { title: '上架商品', text: `确定上架「${p.name}」吗？上架要求分类启用、字段完整且库存大于 0，上架后商品会立即出现在用户端并可进入推荐与知识同步。`, okText: '确认上架', run: async () => { await http.put(`/admin/products/${p.id}/on-sale`, { version: p.version }); toast('商品已上架', 'success'); confirmState.value = null; await load() } }
  } else if (type === 'offShelf') {
    confirmState.value = { title: '下架商品', text: `确定下架「${p.name}」吗？下架后用户端不可见，商品退出推荐；已存在的订单不受影响。`, danger: true, okText: '确认下架', run: async () => { await http.put(`/admin/products/${p.id}/off-shelf`); toast('商品已下架', 'success'); confirmState.value = null; await load() } }
  } else {
    confirmState.value = { title: '删除商品', text: `确定删除「${p.name}」吗？仅从未出现在任何订单项中的商品允许删除；删除为逻辑删除，并同步清理购物车与收藏记录。`, danger: true, okText: '确认删除', run: async () => { await http.delete('/admin/products/' + p.id); toast('商品已删除', 'success'); confirmState.value = null; shop.loadFavorites(true).catch(() => {}); await load() } }
  }
}
async function runConfirm() {
  if (!confirmState.value?.run) return
  acting.value = true
  try { await confirmState.value.run() } catch (e) { toastError(e) } finally { acting.value = false }
}
onMounted(async () => { await Promise.all([loadCategories(), load()]) })
</script>
