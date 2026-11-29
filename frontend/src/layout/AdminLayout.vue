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

/**
 * 菜单配置：roles 控制哪些角色能看到。
 * 目前后台只对 admin 开放；后续如果给农户加“我的商品/我的订单”工作台，
 * 在这里加 { roles: ['farmer'] } 的条目即可，布局不用改。
 */
const allMenus = [
  { path: '/admin/user', title: '用户管理', roles: ['admin'] },
  { path: '/admin/goods', title: '商品审核', roles: ['admin'] },
  { path: '/admin/category', title: '分类管理', roles: ['admin'] },
  { path: '/admin/farmer-goods', title: '农户商品', roles: ['admin'] },
  { path: '/admin/farmer-orders', title: '农户订单', roles: ['admin'] },
  { path: '/admin/after-sales', title: '售后处理', roles: ['admin'] },
  { path: '/admin/messages', title: '留言管理', roles: ['admin'] },
  { path: '/admin/banners', title: 'Banner 管理', roles: ['admin'] },
  { path: '/admin/stats', title: '数据统计', roles: ['admin'] }
]

const menus = computed(() => allMenus.filter((item) => item.roles.includes(userStore.role)))
const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta.title || '管理后台')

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
    await ElMessageBox.confirm('确定要退出管理后台吗？', '提示', {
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
  <el-container class="admin-layout">
    <el-aside width="232px" class="admin-aside">
      <router-link class="admin-brand" to="/admin/user">
        <img class="admin-brand__logo" :src="logoUrl" alt="助农集市" />
        <span class="admin-brand__text">
          <strong>助农集市</strong>
          <small>管理后台</small>
        </span>
      </router-link>

      <p class="admin-menu-title">功能菜单</p>
      <el-menu
        :default-active="activeMenu"
        router
        class="admin-menu"
        background-color="#0f172a"
        text-color="#94a3b8"
        active-text-color="#10b981"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          {{ item.title }}
        </el-menu-item>
      </el-menu>

      <div class="admin-aside__footer">
        <router-link class="admin-back" to="/">← 返回前台首页</router-link>
      </div>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="admin-header__left">
          <h1 class="admin-header__title">{{ currentTitle }}</h1>
          <el-tag size="small" type="success" effect="dark" round>
            {{ userStore.roleText }}
          </el-tag>
        </div>

        <el-dropdown trigger="click" @command="handleCommand">
          <button class="admin-user" type="button">
            <el-avatar
              class="admin-user__avatar"
              :size="28"
              :src="userStore.userInfo?.avatar ? resolveImageUrl(userStore.userInfo.avatar) : ''"
            >
              {{ userStore.avatarText }}
            </el-avatar>
            <span class="admin-user__name">{{ userStore.displayName }}</span>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="home">返回前台首页</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped lang="scss">
.admin-layout {
  min-height: 100vh;
  background-color: var(--farm-bg);
}

.admin-aside {
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  height: 100vh;
  max-height: 100vh;
  padding: 18px 0 14px;
  overflow: hidden;
  color: #cbd5e1;
  background-color: #0f172a;
}

.admin-brand {
  display: flex;
  gap: 10px;
  align-items: center;
  padding: 0 18px 18px;
  color: #fff;
  border-bottom: 1px solid rgb(148 163 184 / 14%);
}

.admin-brand__logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
}

.admin-brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.admin-brand__text strong {
  font-size: 15px;
  letter-spacing: 0.5px;
}

.admin-brand__text small {
  font-size: 10.5px;
  color: #94a3b8;
  letter-spacing: 1px;
}

.admin-menu-title {
  padding: 16px 20px 6px;
  font-size: 10.5px;
  color: #64748b;
  letter-spacing: 1.5px;
}

.admin-menu {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  border-right: 0;
}

.admin-aside__footer {
  padding: 12px 22px 0;
  border-top: 1px solid rgb(148 163 184 / 14%);
}

.admin-back {
  font-size: 12px;
  color: #94a3b8;
}

.admin-back:hover {
  color: #10b981;
}

.admin-header {
  display: flex;
  height: 60px;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  background-color: #fff;
  border-bottom: 1px solid var(--farm-border);
}

.admin-header__left {
  display: flex;
  gap: 12px;
  align-items: center;
}

.admin-header__title {
  font-size: 17px;
  font-weight: 600;
}

.admin-user {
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

.admin-user:hover {
  background-color: #e2e8f0;
}

.admin-user__avatar {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  font-weight: 700;
  color: #fff;
  background-color: #10b981;
  border-radius: 50%;
}

.admin-main {
  padding: 20px;
}

:deep(.admin-menu .el-menu-item) {
  height: 42px;
  margin: 2px 12px;
  font-size: 13px;
  line-height: 42px;
  border-radius: 8px;
}

:deep(.admin-menu .el-menu-item:hover) {
  color: #fff;
  background-color: rgb(16 185 129 / 14%);
}

:deep(.admin-menu .el-menu-item.is-active) {
  font-weight: 600;
  color: #10b981;
  background-color: rgb(16 185 129 / 16%);
}

@media (width <= 1280px) {
  .admin-aside {
    width: 208px !important;
  }

  .admin-main {
    padding: 16px;
  }
}

@media (width <= 1024px) {
  .admin-aside {
    width: 180px !important;
  }

  .admin-header {
    padding: 0 14px;
  }

  .admin-header__title {
    font-size: 16px;
  }

  .admin-main {
    padding: 12px;
  }

  .admin-menu-title {
    display: none;
  }
}

@media (width <= 768px) {
  .admin-aside {
    width: 160px !important;
  }

  :deep(.admin-menu .el-menu-item) {
    margin: 2px 8px;
  }

  .admin-main {
    padding: 10px;
  }
}
</style>
