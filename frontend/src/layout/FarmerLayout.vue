<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'
import logoUrl from '@/assets/logo.svg'
import { resolveImageUrl } from '@/utils'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const menus = [
  { path: '/farmer/dashboard', title: '工作台概览' },
  { path: '/farmer/goods', title: '我的商品' },
  { path: '/farmer/goods/create', title: '发布商品' },
  { path: '/farmer/orders', title: '销售订单' },
  { path: '/farmer/after-sales', title: '售后处理' },
  { path: '/farmer/messages', title: '留言回复' }
]

const activeMenu = computed(() => {
  if (route.name === 'FarmerGoodsCreate') return '/farmer/goods/create'
  if (route.name === 'FarmerGoodsEdit') return '/farmer/goods'
  if (route.name === 'FarmerDashboard') return '/farmer/dashboard'
  return route.path
})

const currentTitle = computed(() => route.meta.title || '农户工作台')

// 处理右上角用户菜单命令：回首页或退出登录。
function handleCommand(command) {
  if (command === 'home') {
    router.push('/')
    return
  }
  if (command === 'logout') {
    logout()
  }
}

// 二次确认后清理登录态并回到登录页。
async function logout() {
  try {
    await ElMessageBox.confirm('确定要退出农户工作台吗？', '提示', {
      type: 'warning',
      confirmButtonText: '退出登录',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  userStore.clear()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<template>
  <el-container class="farmer-layout">
    <el-aside width="232px" class="farmer-aside">
      <router-link class="farmer-brand" to="/farmer/goods">
        <img class="farmer-brand__logo" :src="logoUrl" alt="助农集市" />
        <span class="farmer-brand__text">
          <strong>助农集市</strong>
          <small>农户工作台</small>
        </span>
      </router-link>

      <p class="farmer-menu-title">经营菜单</p>
      <el-menu
        :default-active="activeMenu"
        router
        class="farmer-menu"
        background-color="#0f172a"
        text-color="#94a3b8"
        active-text-color="#10b981"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          {{ item.title }}
        </el-menu-item>
      </el-menu>

      <div class="farmer-aside__footer">
        <router-link class="farmer-back" to="/">← 返回前台首页</router-link>
      </div>
    </el-aside>

    <el-container>
      <el-header class="farmer-header">
        <div class="farmer-header__left">
          <h1 class="farmer-header__title">{{ currentTitle }}</h1>
          <el-tag size="small" type="success" effect="dark" round>农户</el-tag>
        </div>

        <el-dropdown trigger="click" @command="handleCommand">
          <button class="farmer-user" type="button">
            <el-avatar
              class="farmer-user__avatar"
              :size="28"
              :src="userStore.userInfo?.avatar ? resolveImageUrl(userStore.userInfo.avatar) : ''"
            >
              {{ userStore.avatarText }}
            </el-avatar>
            <span class="farmer-user__name">{{ userStore.displayName }}</span>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="home">返回前台首页</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="farmer-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped lang="scss">
.farmer-layout {
  min-height: 100vh;
  background-color: var(--farm-bg);
}

.farmer-aside {
  display: flex;
  flex-direction: column;
  padding: 18px 0 14px;
  color: #cbd5e1;
  background-color: #0f172a;
}

.farmer-brand {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 0 18px 18px;
  color: #fff;
  border-bottom: 1px solid rgb(148 163 184 / 14%);
}

.farmer-brand__logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
}

.farmer-brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.farmer-brand__text strong {
  font-size: 15px;
  letter-spacing: 0.5px;
}

.farmer-brand__text small {
  font-size: 10.5px;
  color: #94a3b8;
  letter-spacing: 1px;
}

.farmer-menu-title {
  padding: 16px 20px 6px;
  font-size: 10.5px;
  color: #64748b;
  letter-spacing: 1.5px;
}

.farmer-menu {
  flex: 1;
  overflow-y: auto;
  border-right: 0;
}

.farmer-aside__footer {
  padding: 12px 22px 0;
  border-top: 1px solid rgb(148 163 184 / 14%);
}

.farmer-back {
  font-size: 12px;
  color: #94a3b8;
}

.farmer-back:hover {
  color: #10b981;
}

.farmer-header {
  display: flex;
  height: 60px;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background-color: #fff;
  border-bottom: 1px solid var(--farm-border);
}

.farmer-header__left {
  display: flex;
  gap: 12px;
  align-items: center;
}

.farmer-header__title {
  font-size: 17px;
  font-weight: 600;
}

.farmer-user {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 4px 10px 4px 4px;
  font-size: 13px;
  color: var(--farm-text);
  cursor: pointer;
  background-color: #f1f5f9;
  border: 0;
  border-radius: 999px;
}

.farmer-user:hover {
  background-color: #e2e8f0;
}

.farmer-user__avatar {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  font-weight: 700;
  color: #fff;
  background-color: #10b981;
  border-radius: 50%;
}

.farmer-main {
  padding: 20px;
}

:deep(.farmer-menu .el-menu-item) {
  height: 42px;
  margin: 2px 12px;
  font-size: 13px;
  line-height: 42px;
  border-radius: 8px;
}

:deep(.farmer-menu .el-menu-item:hover) {
  color: #fff;
  background-color: rgb(16 185 129 / 14%);
}

:deep(.farmer-menu .el-menu-item.is-active) {
  font-weight: 600;
  color: #10b981;
  background-color: rgb(16 185 129 / 16%);
}

@media (width <= 1280px) {
  .farmer-aside {
    width: 208px !important;
  }

  .farmer-main {
    padding: 16px;
  }
}

@media (width <= 1024px) {
  .farmer-aside {
    width: 180px !important;
  }

  .farmer-header {
    padding: 0 14px;
  }

  .farmer-header__title {
    font-size: 16px;
  }

  .farmer-main {
    padding: 12px;
  }

  .farmer-menu-title {
    display: none;
  }
}

@media (width <= 768px) {
  .farmer-aside {
    width: 160px !important;
  }

  :deep(.farmer-menu .el-menu-item) {
    margin: 2px 8px;
  }

  .farmer-main {
    padding: 10px;
  }
}
</style>
