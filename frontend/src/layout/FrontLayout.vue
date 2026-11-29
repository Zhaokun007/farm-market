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

const navItems = [
  { label: '首页', path: '/' },
  { label: '全部商品', path: '/goods' },
  { label: '购物车', path: '/cart' },
  { label: '我的订单', path: '/order' },
  { label: 'AI 导购', path: '/ai' }
]

// 判断导航项是否为当前激活路由。
function isActive(path) {
  return path === '/' ? route.path === '/' : route.path.startsWith(path)
}

// 跳转到指定路由。
function go(target) {
  router.push(target)
}

const loginTarget = computed(() => ({ name: 'Login' }))
const registerTarget = computed(() => ({ name: 'Login', query: { tab: 'register' } }))

// 处理用户下拉菜单：个人中心、订单、后台入口和退出登录。
async function handleCommand(command) {
  if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        type: 'warning',
        confirmButtonText: '退出登录',
        cancelButtonText: '取消'
      })
    } catch (e) {
      return
    }
    userStore.clear()
    ElMessage.success('已退出登录')
    if (route.meta.requiresAuth) router.push('/')
    return
  }
  if (command === 'admin') {
    router.push('/admin/user')
    return
  }
  if (command === 'farmer') {
    router.push('/farmer/goods')
    return
  }
  if (command === 'messages') {
    router.push('/messages')
    return
  }
  const map = { profile: '/profile', order: '/order' }
  router.push(map[command] || '/')
}
</script>

<template>
  <div class="front-layout">
    <header class="front-header">
      <div class="app-container front-header__inner">
        <router-link class="brand" to="/">
          <img class="brand__logo" :src="logoUrl" alt="助农集市" />
          <span class="brand__text">
            <span class="brand__name">助农集市</span>
            <span class="brand__slogan">产地直供 · 助农增收</span>
          </span>
        </router-link>

        <nav class="front-nav" aria-label="主导航">
          <router-link
            v-for="item in navItems"
            :key="item.path"
            :to="item.path"
            class="front-nav__link"
            :class="{ 'is-active': isActive(item.path) }"
          >
            {{ item.label }}
          </router-link>
        </nav>

        <div class="front-actions">
          <template v-if="userStore.isLogin">
            <el-dropdown trigger="click" @command="handleCommand">
              <button class="user-entry" type="button">
                <el-avatar
                  class="user-entry__avatar"
                  :size="28"
                  :src="userStore.userInfo?.avatar ? resolveImageUrl(userStore.userInfo.avatar) : ''"
                >
                  {{ userStore.avatarText }}
                </el-avatar>
                <span class="user-entry__name">{{ userStore.displayName }}</span>
                <span class="user-entry__role">{{ userStore.roleText }}</span>
              </button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="order">我的订单</el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isBuyer" command="messages">
                    我的留言
                  </el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isFarmer" command="farmer" divided>
                    农户工作台
                  </el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isAdmin" command="admin" divided>
                    管理后台
                  </el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button class="front-actions__login" text @click="go(loginTarget)">登录</el-button>
            <el-button class="front-actions__register" round @click="go(registerTarget)">
              注册
            </el-button>
          </template>
        </div>
      </div>
    </header>

    <main class="front-main">
      <router-view />
    </main>

    <footer class="front-footer">
      <div class="app-container front-footer__inner">
        <p class="front-footer__brand">助农集市 · 农村农产品线上展销平台</p>
        <p class="front-footer__note">产地直供 · 品质可溯 · 助农增收</p>
      </div>
    </footer>

    <router-link v-if="route.path !== '/ai'" class="ai-fab" to="/ai">
      <span class="ai-fab__dot"></span>
      AI 客服
    </router-link>
  </div>
</template>

<style scoped lang="scss">
.front-layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.front-header {
  position: sticky;
  top: 0;
  z-index: 100;
  color: #fff;
  background: linear-gradient(120deg, #059669 0%, #10b981 55%, #34d399 100%);
  box-shadow: 0 4px 16px rgb(5 150 105 / 18%);
}

.front-header__inner {
  display: flex;
  align-items: center;
  gap: 24px;
  height: var(--farm-header-height);
}

.brand {
  display: flex;
  gap: 10px;
  align-items: center;
  min-width: 0;
}

.brand__logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  box-shadow: 0 2px 8px rgb(0 0 0 / 12%);
}

.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.brand__name {
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
}

.brand__slogan {
  font-size: 11px;
  letter-spacing: 0.4px;
  opacity: 0.82;
}

.front-nav {
  display: flex;
  flex: 1;
  gap: 4px;
  align-items: center;
  margin-left: 8px;
  overflow-x: auto;
  white-space: nowrap;
}

.front-nav__link {
  padding: 6px 14px;
  font-size: 14px;
  color: rgb(255 255 255 / 84%);
  border-radius: 999px;
  transition: background-color 0.2s, color 0.2s;
}

.front-nav__link:hover {
  color: #fff;
  background-color: rgb(255 255 255 / 12%);
}

.front-nav__link.is-active {
  font-weight: 600;
  color: #047857;
  background-color: #fff;
}

.front-actions {
  display: flex;
  flex-shrink: 0;
  gap: 10px;
  align-items: center;
}

.front-actions__login.el-button {
  color: #fff;
}

.front-actions__register.el-button {
  font-weight: 600;
  color: #047857;
  background-color: #fff;
  border-color: #fff;
}

.user-entry {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 4px 10px 4px 4px;
  font-size: 13px;
  color: #fff;
  cursor: pointer;
  background-color: rgb(255 255 255 / 14%);
  border: 0;
  border-radius: 999px;
  transition: background-color 0.2s;
}

.user-entry:hover {
  background-color: rgb(255 255 255 / 22%);
}

.user-entry__avatar {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  overflow: hidden;
  font-weight: 700;
  color: #059669;
  background-color: #fff;
  border-radius: 50%;
}

.user-entry__name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-entry__role {
  padding: 1px 7px;
  font-size: 11px;
  background-color: rgb(255 255 255 / 22%);
  border-radius: 999px;
}

.front-main {
  flex: 1;
  min-height: calc(100vh - var(--farm-header-height) - 88px);
}

.front-footer {
  padding: 18px 0;
  background-color: #fff;
  border-top: 1px solid var(--farm-border);
}

.front-footer__inner {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  justify-content: space-between;
  font-size: 12px;
  color: var(--farm-text-secondary);
}

.ai-fab {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 90;
  display: inline-flex;
  gap: 8px;
  align-items: center;
  padding: 11px 18px;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #10b981, #059669);
  border-radius: 999px;
  box-shadow: 0 10px 26px rgb(5 150 105 / 32%);
  transition: transform 0.2s, box-shadow 0.2s;
}

.ai-fab:hover {
  box-shadow: 0 14px 32px rgb(5 150 105 / 40%);
  transform: translateY(-2px);
}

.ai-fab__dot {
  width: 7px;
  height: 7px;
  background-color: #d1fae5;
  border-radius: 50%;
  box-shadow: 0 0 0 3px rgb(209 250 229 / 25%);
}

@media (width <= 768px) {
  .front-header__inner {
    flex-wrap: wrap;
    gap: 8px 12px;
    height: auto;
    padding: 10px 0 8px;
  }

  .brand {
    flex: 1;
  }

  .brand__slogan,
  .user-entry__name,
  .user-entry__role {
    display: none;
  }

  // 窄屏放不下「Logo + 三个菜单 + 登录/注册」一行，菜单换到第二行整行展示
  .front-nav {
    order: 3;
    flex: 1 0 100%;
    gap: 2px;
    margin: 2px 0 0;
  }

  .front-nav__link {
    padding: 6px 12px;
    font-size: 13px;
  }

  .front-main {
    min-height: auto;
  }
}
</style>
