<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getFarmerMessages, replyMessage } from '@/api/message'

const loading = ref(false)
const loadError = ref('')
const keyword = ref('')
const list = ref([])

// 按关键字加载自己商品下的留言。
async function loadList() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await getFarmerMessages(
      { keyword: keyword.value.trim() || undefined },
      { silent: true }
    )
    list.value = Array.isArray(data) ? data : []
  } catch (e) {
    loadError.value = '留言加载失败，请确认后端（8080）已启动'
    list.value = []
  } finally {
    loading.value = false
  }
}

// 首次挂载时加载留言列表。
onMounted(loadList)

// 按关键字搜索留言。
function handleSearch() {
  loadList()
}

// 清空关键字并重新加载。
function handleReset() {
  keyword.value = ''
  loadList()
}

// ---------------- 回复 ----------------
const replyVisible = ref(false)
const replyTarget = ref(null)
const replyContent = ref('')
const sending = ref(false)

// 打开回复弹窗并回填已有回复。
function openReply(message) {
  replyTarget.value = message
  replyContent.value = message.replyContent || ''
  replyVisible.value = true
}

// 校验后提交回复内容。
async function submitReply() {
  if (!replyTarget.value) return
  const content = replyContent.value.trim()
  if (!content) {
    ElMessage.warning('请输入回复内容')
    return
  }

  sending.value = true
  try {
    await replyMessage({
      messageId: replyTarget.value.id,
      replyContent: content
    })
    ElMessage.success('回复成功')
    replyVisible.value = false
    loadList()
  } catch (e) {
    // 错误提示由 request.js 统一处理
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <div class="admin-page">
    <header class="admin-page__head">
      <div>
        <h1 class="admin-page__title">留言回复</h1>
        <p class="admin-page__desc">
          查看买家在自己商品下的留言，及时回复；被管理员隐藏的留言也会保留在这里。
        </p>
      </div>
      <div class="admin-page__actions">
        <el-tag type="success" effect="plain" round>共 {{ list.length }} 条</el-tag>
      </div>
    </header>

    <section class="admin-card">
      <div class="admin-toolbar">
        <el-input
          v-model="keyword"
          placeholder="搜索留言内容"
          clearable
          style="width: 260px"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <div class="admin-toolbar__right">
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </div>

      <el-alert
        v-if="loadError"
        class="admin-error"
        type="warning"
        :closable="false"
        show-icon
        :title="loadError"
      >
        <el-button size="small" @click="loadList">重新加载</el-button>
      </el-alert>

      <div v-loading="loading" class="message-list">
        <el-empty
          v-if="!loading && !list.length"
          description="还没有买家留言，等商品有了人气就会收到"
        />

        <article v-for="message in list" :key="message.id" class="message-card">
          <header class="message-card__head">
            <div class="message-card__title">
              <strong>{{ message.goodsName }}</strong>
              <span class="admin-muted">
                {{ message.userName || '买家' }} · {{ message.createTime }}
              </span>
            </div>
            <div class="message-card__tags">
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
            </div>
          </header>

          <p class="message-card__content">{{ message.content }}</p>

          <div v-if="message.replyContent" class="message-card__reply">
            <span class="message-card__reply-label">我的回复</span>
            <p>{{ message.replyContent }}</p>
            <small v-if="message.replyTime">{{ message.replyTime }}</small>
          </div>

          <footer class="message-card__actions">
            <el-button size="small" type="primary" plain @click="openReply(message)">
              {{ message.replyContent ? '修改回复' : '回复买家' }}
            </el-button>
          </footer>
        </article>
      </div>
    </section>

    <el-dialog v-model="replyVisible" title="回复留言" width="520px">
      <div v-if="replyTarget" class="reply-summary">
        <strong>{{ replyTarget.goodsName }}</strong>
        <p>{{ replyTarget.userName || '买家' }}：{{ replyTarget.content }}</p>
      </div>

      <el-form label-position="top">
        <el-form-item label="回复内容" required>
          <el-input
            v-model="replyContent"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="回复会展示在商品留言区，请友善沟通"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="sending" @click="submitReply">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.message-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 120px;
}

.message-card {
  padding: 14px 16px;
  background-color: #fff;
  border: 1px solid var(--farm-border);
  border-radius: 12px;
}

.message-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  align-items: flex-start;
  justify-content: space-between;
}

.message-card__title {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: baseline;
}

.message-card__title strong {
  font-size: 14px;
  color: #0f172a;
}

.message-card__tags {
  display: flex;
  gap: 6px;
}

.message-card__content {
  margin-top: 8px;
  font-size: 13.5px;
  line-height: 1.8;
  color: #334155;
  white-space: pre-wrap;
}

.message-card__reply {
  padding: 10px 12px;
  margin-top: 10px;
  background-color: #f0fdf4;
  border-radius: 8px;
}

.message-card__reply-label {
  font-size: 12px;
  font-weight: 600;
  color: #047857;
}

.message-card__reply p {
  margin-top: 2px;
  font-size: 13px;
  line-height: 1.7;
  color: #365314;
  white-space: pre-wrap;
}

.message-card__reply small {
  font-size: 11px;
  color: #94a3b8;
}

.message-card__actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.reply-summary {
  padding: 10px 12px;
  margin-bottom: 14px;
  background-color: #f8fafc;
  border-radius: 8px;
}

.reply-summary strong {
  font-size: 14px;
  color: #0f172a;
}

.reply-summary p {
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.7;
  color: #64748b;
}
</style>
