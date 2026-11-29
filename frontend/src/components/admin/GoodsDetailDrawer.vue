<script setup>
import { computed } from 'vue'
import {
  AUDIT_STATUS,
  AUDIT_STATUS_TAG
} from '@/utils/constants'
import { formatMoney, resolveImageUrl } from '@/utils'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  goods: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue'])

const auditText = computed(() => {
  if (!props.goods) return ''
  return AUDIT_STATUS[props.goods.auditStatus] || '未知'
})

const auditTagType = computed(() => {
  if (!props.goods) return 'info'
  return AUDIT_STATUS_TAG[props.goods.auditStatus] || 'info'
})

// 关闭商品详情抽屉。
function close() {
  emit('update:modelValue', false)
}
</script>

<template>
  <el-drawer
    :model-value="modelValue"
    title="商品详情"
    size="480px"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <template v-if="goods">
      <div class="goods-detail__media">
        <el-image
          class="goods-detail__image"
          :src="resolveImageUrl(goods.imageUrl)"
          :alt="goods.goodsName"
          fit="cover"
        >
          <template #error>
            <div class="goods-detail__placeholder">
              <strong>{{ goods.goodsName.slice(0, 1) }}</strong>
              <small>暂无图片</small>
            </div>
          </template>
        </el-image>
        <div class="goods-detail__media-text">
          <h3>{{ goods.goodsName }}</h3>
          <p class="admin-muted">
            {{ goods.categoryName }} · {{ goods.farmerName }} · {{ goods.origin || '产地未填写' }}
          </p>
          <p class="goods-detail__price">
            ¥{{ formatMoney(goods.price) }}<small>/{{ goods.unit }}</small>
          </p>
          <el-tag :type="auditTagType" size="small" effect="plain">{{ auditText }}</el-tag>
        </div>
      </div>

      <el-descriptions class="goods-detail__desc" :column="2" border size="small">
        <el-descriptions-item label="库存">{{ goods.stock }}</el-descriptions-item>
        <el-descriptions-item label="销量">{{ goods.sales ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="上架状态">
          {{ goods.isSale === 1 ? '上架中' : '已下架' }}
        </el-descriptions-item>
        <el-descriptions-item label="种植/采摘">
          {{ goods.plantTime || '未填写' }}
        </el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ goods.createTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ goods.auditTime || '未审核' }}</el-descriptions-item>
      </el-descriptions>

      <div class="goods-detail__section">
        <h4>商品简介</h4>
        <p>{{ goods.intro || '暂无简介' }}</p>
      </div>

      <div class="goods-detail__section">
        <h4>溯源信息</h4>
        <p>{{ goods.traceInfo || '暂无溯源信息' }}</p>
      </div>

      <div v-if="goods.rejectReason" class="goods-detail__section">
        <h4>驳回原因</h4>
        <p class="goods-detail__reject">{{ goods.rejectReason }}</p>
      </div>
    </template>

    <template #footer>
      <el-button @click="close">关闭</el-button>
    </template>
  </el-drawer>
</template>

<style scoped lang="scss">
.goods-detail__media {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.goods-detail__image {
  flex-shrink: 0;
  width: 132px;
  height: 96px;
  overflow: hidden;
  border-radius: 12px;
}

.goods-detail__placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 132px;
  height: 96px;
  color: #047857;
  background: linear-gradient(135deg, #d1fae5, #a7f3d0);
}

.goods-detail__placeholder strong {
  font-size: 26px;
  line-height: 1.2;
}

.goods-detail__placeholder small {
  font-size: 11px;
}

.goods-detail__media-text {
  min-width: 0;
}

.goods-detail__media-text h3 {
  font-size: 17px;
  font-weight: 600;
  color: #0f172a;
}

.goods-detail__media-text p {
  margin-top: 4px;
  font-size: 12px;
  color: #64748b;
}

.goods-detail__price {
  margin: 6px 0 !important;
  font-size: 18px !important;
  font-weight: 700;
  color: #dc2626 !important;
}

.goods-detail__price small {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
}

.goods-detail__desc {
  margin-top: 18px;
}

.goods-detail__section {
  margin-top: 18px;
}

.goods-detail__section h4 {
  margin-bottom: 6px;
  font-size: 14px;
  color: #334155;
}

.goods-detail__section p {
  font-size: 13px;
  line-height: 1.8;
  color: #64748b;
  white-space: pre-wrap;
}

.goods-detail__reject {
  color: #dc2626 !important;
}
</style>
