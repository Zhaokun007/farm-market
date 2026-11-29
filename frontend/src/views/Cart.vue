<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  clearCart,
  deleteCartItem,
  getCartList,
  updateCartNum
} from '@/api/cart'
import { deleteAddress, getAddressList } from '@/api/address'
import { createOrder } from '@/api/order'
import AddressFormDialog from '@/components/address/AddressFormDialog.vue'
import { useUserStore } from '@/store/user'
import { formatMoney, resolveImageUrl } from '@/utils'

const router = useRouter()
const userStore = useUserStore()

const isBuyer = computed(() => userStore.isBuyer)

// ---------------- 购物车列表 ----------------
const loading = ref(false)
const loadError = ref('')
const cartList = ref([])
const selectedIds = ref([])
const updatingId = ref(null)

// 返回购物车项不可结算的原因，空串表示可结算。
function invalidReason(item) {
  if (!item || !item.goodsName) return '商品已删除'
  if (item.isDelete !== 0) return '商品已删除'
  if (item.auditStatus !== 1) return '商品未通过审核'
  if (item.isSale !== 1) return '商品已下架'
  if (Number(item.stock) < Number(item.num)) return '库存不足'
  return ''
}

// 判断购物车项是否可结算。
function isValid(item) {
  return Boolean(item) && !invalidReason(item)
}

const validItems = computed(() => cartList.value.filter(isValid))
const selectedItems = computed(() =>
  cartList.value.filter((item) => selectedIds.value.includes(item.id) && isValid(item))
)
const selectedTotal = computed(() =>
  selectedItems.value.reduce(
    (sum, item) => sum + Number(item.price || 0) * Number(item.num || 0),
    0
  )
)
const selectedCount = computed(() =>
  selectedItems.value.reduce((sum, item) => sum + Number(item.num || 0), 0)
)

const allChecked = computed({
  get: () =>
    validItems.value.length > 0 && selectedIds.value.length === validItems.value.length,
  set: (checked) => {
    selectedIds.value = checked ? validItems.value.map((item) => item.id) : []
  }
})

const indeterminate = computed(
  () =>
    selectedIds.value.length > 0 && selectedIds.value.length < validItems.value.length
)

// 加载购物车并保留或初始化有效勾选项。
async function loadCart() {
  if (!isBuyer.value) return
  loading.value = true
  loadError.value = ''
  try {
    const data = await getCartList({ silent: true })
    cartList.value = Array.isArray(data) ? data : []
    const validIds = cartList.value.filter(isValid).map((item) => item.id)
    selectedIds.value = selectedIds.value.filter((id) => validIds.includes(id))
    if (!selectedIds.value.length && validIds.length) {
      selectedIds.value = validIds
    }
  } catch (e) {
    loadError.value = '购物车加载失败，请确认后端（8080）已启动'
    cartList.value = []
    selectedIds.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载购物车。
onMounted(loadCart)

// 切换单项勾选状态，仅有效商品可勾选。
function toggleItem(item) {
  if (!isValid(item)) return
  const index = selectedIds.value.indexOf(item.id)
  if (index >= 0) {
    selectedIds.value.splice(index, 1)
  } else {
    selectedIds.value.push(item.id)
  }
}

// 修改购物车数量，失败时重新加载以纠正显示。
async function changeNum(item, value) {
  const num = Number(value)
  if (!num || num < 1 || num === Number(item.num)) return
  updatingId.value = item.id
  try {
    await updateCartNum({ cartId: item.id, num })
    item.num = num
  } catch (e) {
    loadCart()
  } finally {
    updatingId.value = null
  }
}

// 二次确认后删除购物车单项。
async function removeItem(item) {
  try {
    await ElMessageBox.confirm(
      `确定从购物车删除「${item.goodsName || '该商品'}」吗？`,
      '提示',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }

  try {
    await deleteCartItem(item.id)
    ElMessage.success('已删除')
    loadCart()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}

// 二次确认后清空购物车。
async function handleClear() {
  try {
    await ElMessageBox.confirm('确定清空购物车吗？清空后不可恢复。', '提示', {
      type: 'warning',
      confirmButtonText: '清空',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }

  try {
    await clearCart()
    ElMessage.success('购物车已清空')
    loadCart()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}

// ---------------- 收货地址 ----------------
const addresses = ref([])
const addressLoading = ref(false)
const selectedAddressId = ref(null)
const addressDialogVisible = ref(false)
const editingAddress = ref(null)

// 拼接省市区和详细地址用于展示。
function fullAddress(address) {
  return [address.province, address.city, address.district, address.detail]
    .filter(Boolean)
    .join('')
}

// 加载收货地址并选中默认地址。
async function loadAddresses() {
  addressLoading.value = true
  try {
    const data = await getAddressList({ silent: true })
    addresses.value = Array.isArray(data) ? data : []
    const stillExists = addresses.value.some((item) => item.id === selectedAddressId.value)
    if (!stillExists) {
      const preferred =
        addresses.value.find((item) => item.isDefault === 1) || addresses.value[0]
      selectedAddressId.value = preferred ? preferred.id : null
    }
  } catch (e) {
    addresses.value = []
    selectedAddressId.value = null
  } finally {
    addressLoading.value = false
  }
}

// 打开新增或编辑地址弹窗。
function openAddressForm(address = null) {
  editingAddress.value = address
  addressDialogVisible.value = true
}

// 地址保存后刷新地址列表。
function onAddressSaved() {
  loadAddresses()
}

// 二次确认后删除收货地址。
async function removeAddressItem(address) {
  try {
    await ElMessageBox.confirm(
      `确定删除收货地址「${address.receiverName} ${address.detail}」吗？`,
      '提示',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }

  try {
    await deleteAddress(address.id)
    ElMessage.success('地址已删除')
    loadAddresses()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  }
}

// ---------------- 结算 ----------------
const checkoutVisible = ref(false)
const remark = ref('')
const submitting = ref(false)

// 打开结算弹窗并加载收货地址。
async function openCheckout() {
  if (!selectedItems.value.length) {
    ElMessage.warning('请先勾选要结算的商品')
    return
  }
  checkoutVisible.value = true
  remark.value = ''
  await loadAddresses()
}

// 校验勾选和地址后创建订单并跳转我的订单。
async function submitOrder() {
  if (!selectedItems.value.length) {
    ElMessage.warning('请先勾选要结算的商品')
    return
  }
  if (!selectedAddressId.value) {
    ElMessage.warning('请先选择或新增收货地址')
    return
  }

  submitting.value = true
  try {
    const orders = await createOrder({
      cartIds: selectedItems.value.map((item) => item.id),
      addressId: selectedAddressId.value,
      remark: remark.value.trim() || undefined
    })
    const orderCount = Array.isArray(orders) ? orders.length : 1
    ElMessage.success(`已创建 ${orderCount} 个订单，请尽快付款`)
    checkoutVisible.value = false
    await loadCart()
    router.push({ name: 'Order' })
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section class="app-container page cart-page">
    <header class="cart-page__head">
      <div>
        <h1 class="page-title">购物车</h1>
        <p class="page-desc">勾选商品后去结算；不同农户的商品会自动拆成多张订单。</p>
      </div>
      <el-tag v-if="isBuyer && cartList.length" type="success" effect="plain" round>
        {{ cartList.length }} 种商品
      </el-tag>
    </header>

    <el-result
      v-if="!userStore.isLogin"
      icon="warning"
      title="请先登录"
      sub-title="登录后即可查看购物车、下单结算"
    >
      <template #extra>
        <el-button
          type="primary"
          @click="router.push({ name: 'Login', query: { redirect: '/cart' } })"
        >
          去登录
        </el-button>
      </template>
    </el-result>

    <el-result
      v-else-if="!isBuyer"
      icon="info"
      title="购物车仅买家可用"
      sub-title="当前账号不是买家角色：农户请等待农户工作台，管理员请使用管理后台。"
    >
      <template #extra>
        <el-button @click="router.push('/')">返回首页</el-button>
      </template>
    </el-result>

    <template v-else>
      <el-alert
        v-if="loadError"
        class="cart-page__error"
        type="warning"
        :closable="false"
        show-icon
        :title="loadError"
      >
        <el-button size="small" @click="loadCart">重新加载</el-button>
      </el-alert>

      <div v-loading="loading" class="cart-card">
        <template v-if="cartList.length">
          <div class="cart-head">
            <el-checkbox
              v-model="allChecked"
              :indeterminate="indeterminate"
              :disabled="!validItems.length"
            >
              全选（{{ validItems.length }} 种可结算）
            </el-checkbox>
            <el-button link type="danger" @click="handleClear">清空购物车</el-button>
          </div>

          <div
            v-for="item in cartList"
            :key="item.id"
            class="cart-item"
            :class="{ 'is-invalid': !isValid(item) }"
          >
            <el-checkbox
              :model-value="selectedIds.includes(item.id)"
              :disabled="!isValid(item)"
              @change="toggleItem(item)"
            />

            <el-image
              class="cart-item__image"
              :src="resolveImageUrl(item.imageUrl)"
              :alt="item.goodsName || '商品'"
              fit="cover"
            >
              <template #error>
                <span class="cart-item__placeholder">
                  {{ item.goodsName?.slice(0, 1) || '?' }}
                </span>
              </template>
            </el-image>

            <div class="cart-item__info">
              <strong>{{ item.goodsName || '商品已删除' }}</strong>
              <p>
                {{ item.origin || '产地未填' }}
                <template v-if="item.farmerName"> · {{ item.farmerName }}</template>
              </p>
              <el-tag v-if="!isValid(item)" type="danger" size="small" effect="plain">
                {{ invalidReason(item) }}
              </el-tag>
            </div>

            <div class="cart-item__price">
              ¥{{ formatMoney(item.price) }}<small>/{{ item.unit }}</small>
            </div>

            <el-input-number
              class="cart-item__num"
              :model-value="item.num"
              :min="1"
              :max="Math.max(Number(item.stock) || 1, 1)"
              size="small"
              controls-position="right"
              :disabled="!isValid(item) || updatingId === item.id"
              @change="(value) => changeNum(item, value)"
            />

            <div class="cart-item__subtotal">
              ¥{{ formatMoney(Number(item.price) * Number(item.num)) }}
            </div>

            <el-button link type="danger" @click="removeItem(item)">删除</el-button>
          </div>

          <div class="cart-foot">
            <el-checkbox
              v-model="allChecked"
              :indeterminate="indeterminate"
              :disabled="!validItems.length"
            >
              全选
            </el-checkbox>
            <span class="cart-foot__count">已选 {{ selectedCount }} 件</span>
            <span class="cart-foot__total">
              合计 <strong>¥{{ formatMoney(selectedTotal) }}</strong>
            </span>
            <el-button
              type="primary"
              size="large"
              :disabled="!selectedItems.length"
              @click="openCheckout"
            >
              去结算
            </el-button>
          </div>
        </template>

        <el-empty v-else-if="!loading" description="购物车还是空的，去挑点产地好物吧">
          <el-button type="primary" @click="router.push('/')">去逛逛</el-button>
        </el-empty>
      </div>
    </template>

    <!-- 结算弹窗 -->
    <el-dialog v-model="checkoutVisible" title="确认订单" width="640px" append-to-body>
      <div class="checkout-summary">
        <span>已选 {{ selectedItems.length }} 种商品，共 {{ selectedCount }} 件</span>
        <strong>¥{{ formatMoney(selectedTotal) }}</strong>
      </div>

      <div class="checkout-section">
        <div class="checkout-section__head">
          <strong>收货地址</strong>
          <el-button link type="primary" @click="openAddressForm(null)">+ 新增地址</el-button>
        </div>

        <div v-loading="addressLoading" class="address-list">
          <div
            v-for="address in addresses"
            :key="address.id"
            class="address-card"
            :class="{ 'is-active': selectedAddressId === address.id }"
            @click="selectedAddressId = address.id"
          >
            <div class="address-card__top">
              <strong>{{ address.receiverName }}</strong>
              <span>{{ address.receiverPhone }}</span>
              <el-tag v-if="address.isDefault === 1" size="small" effect="plain">默认</el-tag>
            </div>
            <p>{{ fullAddress(address) }}</p>
            <div class="address-card__actions" @click.stop>
              <el-button link type="primary" @click="openAddressForm(address)">编辑</el-button>
              <el-button link type="danger" @click="removeAddressItem(address)">删除</el-button>
            </div>
          </div>

          <el-empty
            v-if="!addressLoading && !addresses.length"
            :image-size="60"
            description="还没有收货地址，请先新增"
          />
        </div>
      </div>

      <div class="checkout-section">
        <div class="checkout-section__head"><strong>订单备注</strong></div>
        <el-input
          v-model="remark"
          type="textarea"
          :rows="2"
          maxlength="200"
          show-word-limit
          placeholder="选填，例如：请放在门口 / 周末送达"
        />
      </div>

      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="submitting"
          :disabled="!selectedAddressId"
          @click="submitOrder"
        >
          提交订单
        </el-button>
      </template>
    </el-dialog>

    <AddressFormDialog
      v-model="addressDialogVisible"
      :address="editingAddress"
      @saved="onAddressSaved"
    />
  </section>
</template>

<style scoped lang="scss">
.cart-page__head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
}

.cart-page__error {
  margin-bottom: 12px;
}

.cart-card {
  min-height: 220px;
  padding: 18px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 16px;
}

.cart-head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--farm-border);
}

.cart-item {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  padding: 16px 0;
  border-bottom: 1px dashed var(--farm-border);
}

.cart-item.is-invalid {
  background-color: #fafafa;
}

.cart-item__image {
  flex-shrink: 0;
  width: 64px;
  height: 64px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 12px;
}

.cart-item__placeholder {
  display: grid;
  place-items: center;
  width: 64px;
  height: 64px;
  font-size: 24px;
  font-weight: 700;
  color: #047857;
}

.cart-item__info {
  flex: 1 1 200px;
  min-width: 0;
}

.cart-item__info strong {
  display: block;
  overflow: hidden;
  font-size: 15px;
  color: var(--farm-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cart-item__info p {
  margin: 4px 0;
  font-size: 12px;
  color: #94a3b8;
}

.cart-item__price {
  width: 110px;
  font-size: 14px;
  color: #334155;
}

.cart-item__price small {
  font-size: 12px;
  color: #94a3b8;
}

.cart-item__num {
  width: 120px;
}

.cart-item__subtotal {
  width: 100px;
  font-size: 16px;
  font-weight: 600;
  color: #dc2626;
  text-align: right;
}

.cart-foot {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: flex-end;
  padding-top: 16px;
}

.cart-foot__count {
  font-size: 13px;
  color: #64748b;
}

.cart-foot__total {
  margin-left: 8px;
  font-size: 14px;
  color: #334155;
}

.cart-foot__total strong {
  font-size: 22px;
  color: #dc2626;
}

.checkout-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  align-items: baseline;
  justify-content: space-between;
  padding: 12px 14px;
  margin-bottom: 16px;
  font-size: 13px;
  color: #64748b;
  background-color: #f8fafc;
  border-radius: 10px;
}

.checkout-summary strong {
  font-size: 20px;
  color: #dc2626;
}

.checkout-section + .checkout-section {
  margin-top: 18px;
}

.checkout-section__head {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.checkout-section__head strong {
  font-size: 14px;
  color: #0f172a;
}

.address-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  max-height: 240px;
  overflow-y: auto;
}

.address-card {
  padding: 12px 14px;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 12px;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.address-card:hover {
  border-color: rgb(16 185 129 / 55%);
}

.address-card.is-active {
  border-color: #10b981;
  box-shadow: inset 0 0 0 1px #10b981;
}

.address-card__top {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 14px;
  color: #0f172a;
}

.address-card__top span {
  font-size: 12px;
  color: #64748b;
}

.address-card p {
  margin-top: 4px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #64748b;
}

.address-card__actions {
  display: flex;
  gap: 4px;
  justify-content: flex-end;
  margin-top: 2px;
}

@media (width <= 640px) {
  .cart-card {
    padding: 12px;
  }

  .cart-item__price,
  .cart-item__subtotal {
    width: auto;
  }

  .cart-foot {
    justify-content: space-between;
  }
}
</style>
