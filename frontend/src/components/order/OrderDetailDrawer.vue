<script setup>
import { computed } from 'vue'
import { ORDER_STATUS, ORDER_STATUS_TAG } from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  order: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const items = computed(() => props.order?.items || [])
const totalNum = computed(() =>
  items.value.reduce((sum, item) => sum + Number(item.num || 0), 0)
)
</script>

<template>
  <el-drawer v-model="visible" title="订单详情" size="560px">
    <template v-if="order">
      <el-descriptions :column="2" border size="small">
        <el-descriptions-item label="订单号" :span="2">
          <span class="order-drawer__no">{{ order.orderNo }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="ORDER_STATUS_TAG[order.orderStatus]" size="small">
            {{ ORDER_STATUS[order.orderStatus] }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="金额">
          ¥{{ formatMoney(order.totalPrice) }}
        </el-descriptions-item>
        <el-descriptions-item label="农户">{{ order.farmerName }}</el-descriptions-item>
        <el-descriptions-item label="物流单号">
          {{ order.logisticsNo || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="收货人">{{ order.receiverName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ order.receiverPhone }}</el-descriptions-item>
        <el-descriptions-item label="收货地址" :span="2">{{ order.address }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">
          {{ order.remark || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="下单时间">
          {{ order.createTime || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="付款时间">
          {{ order.payTime || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="发货时间">
          {{ order.sendTime || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="完成时间">
          {{ order.finishTime || '—' }}
        </el-descriptions-item>
      </el-descriptions>

      <div class="order-drawer__items">
        <h4>商品明细（共 {{ totalNum }} 件）</h4>
        <el-table :data="items" size="small" border>
          <el-table-column label="商品" min-width="190">
            <template #default="{ row }">
              <div class="order-goods">
                <el-image
                  class="order-goods__image"
                  :src="resolveImageUrl(row.goodsImage)"
                  :alt="row.goodsName"
                  fit="cover"
                >
                  <template #error>
                    <span class="order-goods__placeholder">
                      {{ row.goodsName?.slice(0, 1) || '?' }}
                    </span>
                  </template>
                </el-image>
                <span class="order-goods__text">
                  <span class="order-goods__name">{{ row.goodsName }}</span>
                  <span class="order-goods__meta">{{ row.origin || '产地未填' }}</span>
                </span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="单价" width="90">
            <template #default="{ row }">¥{{ formatMoney(row.singlePrice) }}</template>
          </el-table-column>
          <el-table-column prop="num" label="数量" width="70" />
          <el-table-column label="小计" width="100">
            <template #default="{ row }">
              ¥{{ formatMoney(Number(row.singlePrice) * Number(row.num)) }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </template>

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
    </template>
  </el-drawer>
</template>

<style scoped lang="scss">
.order-drawer__no {
  font-family: var(--farm-font-mono);
  font-size: 12.5px;
  color: #334155;
}

.order-drawer__items {
  margin-top: 20px;
}

.order-drawer__items h4 {
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
}

.order-goods {
  display: flex;
  gap: 10px;
  align-items: center;
  min-width: 0;
}

.order-goods__image {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  overflow: hidden;
  background: linear-gradient(135deg, #ecfdf5, #d1fae5);
  border-radius: 8px;
}

.order-goods__placeholder {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  font-size: 16px;
  font-weight: 700;
  color: #047857;
}

.order-goods__text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.order-goods__name {
  overflow: hidden;
  font-size: 13px;
  color: var(--farm-text);
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-goods__meta {
  overflow: hidden;
  font-size: 12px;
  color: #94a3b8;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
