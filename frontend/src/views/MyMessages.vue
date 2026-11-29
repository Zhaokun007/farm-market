<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getMyMessages } from '@/api/message'

const router = useRouter()
const loading = ref(false)
const loadError = ref('')
const messages = ref([])

// 加载当前买家的留言历史。
async function loadMessages() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getMyMessages({ silent: true })
    messages.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '留言加载失败，请确认后端（8080）已启动'
    messages.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载留言。
onMounted(loadMessages)

// 跳转到留言对应的商品详情。
function openGoods(message) {
  if (message.goodsId) {
    router.push({ name: 'GoodsDetail', params: { id: message.goodsId } })
  }
}
</script>

<template>
  <section class="app-container page my-message-page">
    <header class="my-message-head">
      <div>
        <h1 class="page-title">我的留言</h1>
        <p class="page-desc">查看在商品下发布过的留言与农户回复；被管理员隐藏的留言也会保留在这里。</p>
      </div>
      <el-tag type="success" effect="plain" round>共 {{ messages.length }} 条</el-tag>
    </header>

    <el-alert
      v-if="loadError"
      class="my-message-error"
      type="warning"
      :closable="false"
      show-icon
      :title="loadError"
    >
      <el-button size="small" @click="loadMessages">重新加载</el-button>
    </el-alert>

    <div v-loading="loading" class="my-message-list">
      <el-empty
        v-if="!loading && !messages.length"
        description="还没有留过言，去商品详情页问问农户吧"
      >
        <el-button type="primary" @click="router.push('/goods')">去逛商品</el-button>
      </el-empty>

      <article v-for="message in messages" :key="message.id" class="my-message-card">
        <header class="my-message-card__head">
          <button type="button" class="my-message-card__goods" @click="openGoods(message)">
            {{ message.goodsName }}
          </button>
          <span class="my-message-card__time">{{ message.createTime }}</span>
          <el-tag v-if="message.status === 1" type="info" size="small" effect="plain">
            已隐藏
          </el-tag>
          <el-tag
            :type="message.replyContent ? 'success' : 'warning'"
            size="small"
            effect="plain"
          >
            {{ message.replyContent ? '已回复' : '待回复' }}
          </el-tag>
        </header>

        <p class="my-message-card__content">{{ message.content }}</p>

        <div v-if="message.replyContent" class="my-message-card__reply">
          <span class="my-message-card__reply-label">农户回复</span>
          <p>{{ message.replyContent }}</p>
          <small v-if="message.replyTime">{{ message.replyTime }}</small>
        </div>

        <footer class="my-message-card__foot">
          <el-button link type="primary" @click="openGoods(message)">查看商品 →</el-button>
        </footer>
      </article>
    </div>
  </section>
</template>

<style scoped lang="scss">
.my-message-head {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 16px;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}

.my-message-error {
  margin-bottom: 16px;
}

.my-message-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 160px;
}

.my-message-card {
  padding: 16px 18px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 14px;
}

.my-message-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  align-items: center;
}

.my-message-card__goods {
  padding: 0;
  font: inherit;
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  cursor: pointer;
  background: none;
  border: 0;
}

.my-message-card__goods:hover {
  color: #047857;
}

.my-message-card__time {
  margin-left: auto;
  font-size: 12px;
  color: #94a3b8;
}

.my-message-card__content {
  margin-top: 10px;
  font-size: 13.5px;
  line-height: 1.8;
  color: #334155;
  white-space: pre-wrap;
  word-break: break-word;
}

.my-message-card__reply {
  padding: 10px 12px;
  margin-top: 10px;
  background-color: #f0fdf4;
  border-radius: 8px;
}

.my-message-card__reply-label {
  font-size: 12px;
  font-weight: 600;
  color: #047857;
}

.my-message-card__reply p {
  margin-top: 2px;
  font-size: 13px;
  line-height: 1.7;
  color: #365314;
  white-space: pre-wrap;
}

.my-message-card__reply small {
  font-size: 11px;
  color: #94a3b8;
}

.my-message-card__foot {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

@media (width <= 640px) {
  .my-message-card {
    padding: 12px;
  }

  .my-message-card__time {
    margin-left: 0;
  }
}
</style>
