<template>
  <div>
    <nav class="breadcrumb" aria-label="面包屑"><RouterLink to="/cart">购物车</RouterLink><Icon name="chevron-right" :size="13" /><span class="current">确认订单</span></nav>
    <div class="page-title-row">
      <div><h1>确认订单</h1><div class="sub">请核对收货地址与商品清单，提交订单后金额由服务端重新计算</div></div>
      <div class="steps">
        <span class="step is-done"><span class="step__num">1</span>选择商品</span><span class="step__line"></span>
        <span class="step is-active"><span class="step__num">2</span>确认订单</span><span class="step__line"></span>
        <span class="step"><span class="step__num">3</span>模拟支付</span><span class="step__line"></span>
        <span class="step"><span class="step__num">4</span>完成</span>
      </div>
    </div>
    <div v-if="loading" class="card card-pad"><div class="skeleton skeleton--text"></div><div class="skeleton skeleton--text" style="width:60%"></div></div>
    <div v-else-if="error" class="alert alert--danger"><Icon name="alert-triangle" :size="18" /><div class="flex-1">{{ error }}</div><button class="link-btn" @click="load">重试</button></div>
    <EmptyState v-else-if="!items.length" icon="shopping-bag" title="没有可结算的商品" desc="请返回购物车勾选有效商品，或从商品详情页选择立即购买。">
      <RouterLink class="btn btn-primary btn-sm mt-8" to="/cart">返回购物车</RouterLink>
    </EmptyState>
    <template v-else>
      <div style="display:grid;grid-template-columns:minmax(0,1fr) 320px;gap:20px;align-items:start">
        <div>
          <section class="card card-pad mb-16">
            <div class="toolbar-row mb-12"><h3 style="font-size:16px"><Icon name="map-pin" :size="18" style="vertical-align:-3px" /> 收货地址</h3><button class="btn btn-soft btn-sm" type="button" @click="openAddrModal"><Icon name="plus" :size="15" />新增地址</button></div>
            <EmptyState v-if="!addresses.length" icon="map-pin" title="还没有收货地址" desc="请先新增一个收货地址再提交订单。"><button class="btn btn-primary btn-sm mt-8" type="button" @click="openAddrModal">新增收货地址</button></EmptyState>
            <div v-else class="addr-grid" style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px">
              <button v-for="a in addresses" :key="a.id" type="button" class="addr-card" :class="{ 'is-active': selectedAddressId === a.id }" :style="addrStyle(selectedAddressId === a.id)" @click="selectedAddressId = a.id">
                <div class="flex items-center justify-between gap-8"><b class="text-sm">{{ a.receiverName }}</b><span class="badge badge--brand badge--sm" v-if="a.isDefault">默认</span></div>
                <div class="text-xs text-muted mt-8">{{ a.phone }}</div>
                <div class="text-xs text-muted mt-8" style="line-height:1.6">{{ a.province }}{{ a.city }}{{ a.district }} {{ a.detailAddress }}</div>
                <div class="flex items-center gap-8 mt-8"><span class="dot" :class="selectedAddressId === a.id ? 'dot--brand' : ''"></span><span class="text-xs" :style="{ color: selectedAddressId === a.id ? 'var(--brand-700)' : 'var(--ink-400)' }">{{ selectedAddressId === a.id ? '已选择' : '点击选择' }}</span></div>
              </button>
            </div>
          </section>
          <section class="card card-pad mb-16">
            <h3 style="font-size:16px" class="mb-12"><Icon name="truck" :size="18" style="vertical-align:-3px" /> 配送方式</h3>
            <div class="alert alert--brand"><Icon name="package" :size="18" /><div><b>标准配送（免运费）</b><div class="text-xs mt-8">支付成功后由管理员统一发货并填写物流公司与运单号，可在订单详情查看时间线；本系统不提供真实承运商轨迹。</div></div></div>
          </section>
          <section class="card card-pad">
            <h3 style="font-size:16px" class="mb-12"><Icon name="shopping-bag" :size="18" style="vertical-align:-3px" /> 商品清单（{{ items.length }} 项）</h3>
            <div v-for="it in items" :key="it.productId" class="flex items-center gap-12" style="padding:12px 0;border-bottom:1px solid var(--line-soft)">
              <img :src="it.image" :alt="it.name" style="width:62px;height:62px;border-radius:12px;object-fit:cover;border:1px solid var(--line-soft);flex:none" />
              <div class="flex-1"><div class="fw-600 text-sm">{{ it.name }}</div><div class="text-xs text-muted mt-8">单价 ¥{{ fmtMoney(it.price) }} × {{ it.quantity }}</div></div>
              <span class="price"><span class="sym">¥</span>{{ fmtMoney(Number(it.price) * it.quantity) }}</span>
            </div>
            <div class="field mt-16"><label class="label" for="order-remark">订单备注（选填）</label><textarea id="order-remark" v-model="remark" class="textarea" maxlength="200" placeholder="例如：请工作日送达，放前台即可（最多 200 字）"></textarea><div class="hint">{{ remark.length }}/200</div></div>
          </section>
        </div>
        <aside class="card card-pad" style="position:sticky;top:86px">
          <h3 style="font-size:17px">订单摘要</h3>
          <div class="kv mt-16" style="grid-template-columns:1fr auto">
            <span class="text-muted">商品件数</span><b>{{ totalQty }} 件</b>
            <span class="text-muted">商品金额</span><b>¥{{ fmtMoney(totalAmount) }}</b>
            <span class="text-muted">运费 / 优惠</span><span>¥0.00</span>
            <span class="fw-600" style="color:var(--ink-900)">应付金额</span><b class="price" style="font-size:20px"><span class="sym">¥</span>{{ fmtMoney(totalAmount) }}</b>
          </div>
          <div class="pay-mock-box mt-16" style="background:var(--yellow-50);border:1px solid var(--yellow-100);border-radius:14px;padding:11px 13px;font-size:12.5px;color:var(--yellow-700);line-height:1.7">本系统仅提供<b>模拟支付</b>，提交订单后不会产生真实扣款；请在 30 分钟内完成支付，超时订单自动取消并回补库存。</div>
          <button class="btn btn-primary btn-lg btn-block mt-16" type="button" :disabled="submitting || !selectedAddressId" @click="submit">
            <Icon v-if="submitting" name="loader" :size="18" cls="spin" /><Icon v-else name="check-circle" :size="18" />{{ submitting ? '提交中…' : '提交订单' }}
          </button>
          <div v-if="submitError" class="alert alert--danger mt-12" style="padding:10px 12px;font-size:12.5px"><Icon name="alert-triangle" :size="16" /><div>{{ submitError }}</div></div>
          <div class="hint mt-8">提交即表示你已核对商品、数量与收货地址；重复点击会使用同一幂等键，不会生成重复订单。</div>
        </aside>
      </div>
      <Modal :open="addrOpen" title="新增收货地址" sub="保存后将自动选中该地址" @close="addrOpen = false">
        <div class="form-grid">
          <div class="field"><label class="label">收货人</label><input v-model.trim="addrForm.receiverName" class="input" maxlength="20" placeholder="2-20 字" /></div>
          <div class="field"><label class="label">手机号</label><input v-model.trim="addrForm.phone" class="input" maxlength="11" placeholder="11 位手机号" /></div>
          <div class="field"><label class="label">省份</label><input v-model.trim="addrForm.province" class="input" maxlength="40" placeholder="如 浙江省" /></div>
          <div class="field"><label class="label">城市</label><input v-model.trim="addrForm.city" class="input" maxlength="40" placeholder="如 杭州市" /></div>
          <div class="field"><label class="label">区/县</label><input v-model.trim="addrForm.district" class="input" maxlength="40" placeholder="如 西湖区" /></div>
          <div class="field"><label class="label">设为默认</label><label class="switch" style="height:42px"><input v-model="addrForm.isDefault" type="checkbox" /><span class="switch__track"></span><span>{{ addrForm.isDefault ? '是' : '否' }}</span></label></div>
          <div class="field span-2"><label class="label">详细地址</label><input v-model.trim="addrForm.detailAddress" class="input" maxlength="200" placeholder="5-200 字，街道、门牌号、楼栋单元等" /></div>
        </div>
        <template #foot><button class="btn btn-ghost" type="button" @click="addrOpen = false">取消</button><button class="btn btn-primary" type="button" :disabled="addrSaving" @click="saveAddress"><Icon v-if="addrSaving" name="loader" :size="16" cls="spin" />保存并使用</button></template>
      </Modal>
    </template>
  </div>
</template>
<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '../../components/Icon.vue'
import EmptyState from '../../components/EmptyState.vue'
import Modal from '../../components/Modal.vue'
import http from '../../api/http'
import { useAuthStore } from '../../stores/auth'
import { fmtMoney, uuid } from '../../utils/format'
import { toast, toastError } from '../../utils/toast'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const loading = ref(true)
const error = ref('')
const items = ref([])
const addresses = ref([])
const selectedAddressId = ref(null)
const remark = ref('')
const submitting = ref(false)
const submitError = ref('')
const mode = route.query.mode === 'direct' ? 'direct' : 'cart'
const addrOpen = ref(false)
const addrSaving = ref(false)
const addrForm = reactive({ receiverName: '', phone: '', province: '', city: '', district: '', detailAddress: '', isDefault: false })
let idemKey = sessionStorage.getItem('sg_idem_key')
if (!idemKey) { idemKey = uuid(); sessionStorage.setItem('sg_idem_key', idemKey) }
let cartItemIds = []

const totalQty = computed(() => items.value.reduce((s, i) => s + i.quantity, 0))
const totalAmount = computed(() => items.value.reduce((s, i) => s + Number(i.price) * i.quantity, 0))
const addrStyle = on => ({ textAlign: 'left', border: on ? '2px solid var(--brand-500)' : '1px solid var(--line)', background: on ? 'var(--brand-25)' : '#fff', borderRadius: '16px', padding: '13px 14px', transition: 'all .18s', cursor: 'pointer' })

async function loadAddresses(selectId) {
  addresses.value = await http.get('/users/me/addresses')
  if (selectId && addresses.value.some(a => a.id === selectId)) selectedAddressId.value = selectId
  else if (!addresses.value.some(a => a.id === selectedAddressId.value)) {
    const def = addresses.value.find(a => a.isDefault) || addresses.value[0]
    selectedAddressId.value = def ? def.id : null
  }
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    await loadAddresses()
    if (mode === 'cart') {
      const data = await http.get('/cart')
      let ids = []
      try { ids = JSON.parse(sessionStorage.getItem('sg_checkout_cart') || '[]') } catch (e) { ids = [] }
      const valid = (data.items || []).filter(i => i.available)
      if (!ids.length) ids = valid.map(i => i.id)
      cartItemIds = ids.filter(id => valid.some(i => i.id === id))
      items.value = valid.filter(i => cartItemIds.includes(i.id)).map(i => ({ productId: i.productId, name: i.name, image: i.mainImage, price: i.price, quantity: i.quantity }))
      if (!items.value.length) { error.value = '' }
    } else {
      let buy = null
      try { buy = JSON.parse(sessionStorage.getItem('sg_buy_now') || 'null') } catch (e) { buy = null }
      if (buy && buy.productId) {
        const p = await http.get('/products/' + buy.productId)
        const qty = Math.max(1, Math.min(99, Number(buy.quantity) || 1, Number(p.stock) || 1))
        items.value = [{ productId: p.id, name: p.name, image: p.mainImage, price: p.price, quantity: qty }]
      } else items.value = []
    }
  } catch (e) { error.value = e.message || '结算信息加载失败' } finally { loading.value = false }
}
function openAddrModal() {
  Object.assign(addrForm, { receiverName: '', phone: '', province: '', city: '', district: '', detailAddress: '', isDefault: addresses.value.length === 0 })
  addrOpen.value = true
}
async function saveAddress() {
  if (!addrForm.receiverName || !/^1[3-9]\d{9}$/.test(addrForm.phone) || !addrForm.province || !addrForm.city || !addrForm.district || addrForm.detailAddress.length < 5) {
    toast('请完整填写地址信息（手机号 11 位、详细地址至少 5 字）', 'warn'); return
  }
  addrSaving.value = true
  try {
    const created = await http.post('/users/me/addresses', { ...addrForm })
    addrOpen.value = false
    await loadAddresses(created.id)
    toast('地址已保存并选中', 'success')
  } catch (e) { toastError(e) } finally { addrSaving.value = false }
}
async function submit() {
  if (submitting.value) return
  submitError.value = ''
  if (!selectedAddressId.value) { submitError.value = '请先选择收货地址'; return }
  if (!items.value.length) { submitError.value = '没有可结算的商品'; return }
  submitting.value = true
  try {
    const body = mode === 'cart'
      ? { addressId: selectedAddressId.value, source: 'CART', cartItemIds, remark: remark.value.trim() || null }
      : { addressId: selectedAddressId.value, source: 'DIRECT', items: items.value.map(i => ({ productId: i.productId, quantity: i.quantity })), remark: remark.value.trim() || null }
    const order = await http.post('/orders', body, { headers: { 'Idempotency-Key': idemKey } })
    sessionStorage.removeItem('sg_idem_key')
    sessionStorage.removeItem('sg_checkout_cart')
    sessionStorage.removeItem('sg_buy_now')
    await auth.refreshCartCount()
    toast('订单提交成功，请在 30 分钟内完成模拟支付', 'success')
    router.replace({ path: '/orders/' + order.id, query: { created: '1' } })
  } catch (e) {
    submitError.value = e.message || '订单提交失败'
    if (e.code === 'STOCK_NOT_ENOUGH' || e.code === 'PRODUCT_NOT_AVAILABLE') {
      toast('部分商品库存或状态发生变化，请返回购物车确认', 'warn')
    }
  } finally { submitting.value = false }
}
onMounted(load)
onBeforeUnmount(() => { /* 幂等键保留至支付前，避免误生成重复订单；成功后清除 */ })
</script>
