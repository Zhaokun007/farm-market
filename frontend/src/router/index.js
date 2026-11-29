import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { isTokenExpired } from '@/utils/token'
import FrontLayout from '@/layout/FrontLayout.vue'
import AdminLayout from '@/layout/AdminLayout.vue'
import FarmerLayout from '@/layout/FarmerLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录 / 注册' }
  },
  {
    path: '/',
    component: FrontLayout,
    children: [
      {
        path: '',
        name: 'Home',
        component: () => import('@/views/Home.vue'),
        meta: { title: '首页' }
      },
      {
        path: 'cart',
        name: 'Cart',
        component: () => import('@/views/Cart.vue'),
        meta: { title: '购物车', requiresAuth: true }
      },
      {
        path: 'order',
        name: 'Order',
        component: () => import('@/views/Order.vue'),
        meta: { title: '我的订单', requiresAuth: true }
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/Profile.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      },
      {
        path: 'ai',
        name: 'AiChat',
        component: () => import('@/views/AiChat.vue'),
        meta: { title: 'AI 导购 / 客服' }
      },
      {
        path: 'goods',
        name: 'GoodsList',
        component: () => import('@/views/GoodsList.vue'),
        meta: { title: '全部商品' }
      },
      {
        path: 'goods/:id',
        name: 'GoodsDetail',
        component: () => import('@/views/GoodsDetail.vue'),
        meta: { title: '商品详情' }
      },
      {
        path: 'messages',
        name: 'MyMessages',
        component: () => import('@/views/MyMessages.vue'),
        meta: { title: '我的留言', requiresAuth: true, roles: ['buyer'] }
      }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    redirect: '/admin/user',
    meta: { title: '管理后台', requiresAuth: true, roles: ['admin'] },
    children: [
      {
        path: 'user',
        name: 'AdminUser',
        component: () => import('@/views/admin/UserManage.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'goods',
        name: 'AdminGoods',
        component: () => import('@/views/admin/GoodsAudit.vue'),
        meta: { title: '商品审核' }
      },
      {
        path: 'category',
        name: 'AdminCategory',
        component: () => import('@/views/admin/CategoryManage.vue'),
        meta: { title: '分类管理' }
      },
      {
        path: 'farmer-goods',
        name: 'AdminFarmerGoods',
        component: () => import('@/views/admin/FarmerGoods.vue'),
        meta: { title: '农户商品' }
      },
      {
        path: 'farmer-orders',
        name: 'AdminFarmerOrders',
        component: () => import('@/views/admin/FarmerOrders.vue'),
        meta: { title: '农户订单' }
      },
      {
        path: 'after-sales',
        name: 'AdminAfterSales',
        component: () => import('@/views/admin/AfterSales.vue'),
        meta: { title: '售后处理' }
      },
      {
        path: 'messages',
        name: 'AdminMessages',
        component: () => import('@/views/admin/MessageManage.vue'),
        meta: { title: '留言管理' }
      },
      {
        path: 'banners',
        name: 'AdminBanners',
        component: () => import('@/views/admin/BannerManage.vue'),
        meta: { title: 'Banner 管理' }
      },
      {
        path: 'stats',
        name: 'AdminStats',
        component: () => import('@/views/admin/StatsDashboard.vue'),
        meta: { title: '数据统计' }
      }
    ]
  },
  {
    path: '/farmer',
    component: FarmerLayout,
    redirect: '/farmer/dashboard',
    meta: { title: '农户工作台', requiresAuth: true, roles: ['farmer'] },
    children: [
      {
        path: 'dashboard',
        name: 'FarmerDashboard',
        component: () => import('@/views/farmer/FarmerDashboard.vue'),
        meta: { title: '工作台概览' }
      },
      {
        path: 'goods',
        name: 'FarmerGoods',
        component: () => import('@/views/farmer/FarmerGoods.vue'),
        meta: { title: '我的商品' }
      },
      {
        path: 'goods/create',
        name: 'FarmerGoodsCreate',
        component: () => import('@/views/farmer/FarmerGoodsForm.vue'),
        meta: { title: '发布商品' }
      },
      {
        path: 'goods/:id/edit',
        name: 'FarmerGoodsEdit',
        component: () => import('@/views/farmer/FarmerGoodsForm.vue'),
        meta: { title: '编辑商品' }
      },
      {
        path: 'orders',
        name: 'FarmerOrders',
        component: () => import('@/views/farmer/FarmerOrders.vue'),
        meta: { title: '销售订单' }
      },
      {
        path: 'after-sales',
        name: 'FarmerAfterSales',
        component: () => import('@/views/farmer/FarmerAfterSales.vue'),
        meta: { title: '售后处理' }
      },
      {
        path: 'messages',
        name: 'FarmerMessages',
        component: () => import('@/views/farmer/FarmerMessages.vue'),
        meta: { title: '留言回复' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

/**
 * 全局前置守卫：前端只做体验层拦截，真正的权限仍由后端 AuthUtil 校验。
 * - /admin/** 父路由标了 roles: ['admin']，子路由通过 matched 继承；
 * - 未登录或角色不足一律回首页（避免把游客直接扔到登录页后无法回到原页面）；
 * - 前台购物车/订单等 requiresAuth 路由未登录时去登录页，并带 redirect。
 */
router.beforeEach((to) => {
  document.title = to.meta.title
    ? `${to.meta.title} · 助农集市`
    : '助农集市 · 农村农产品线上展销平台'

  const userStore = useUserStore()
  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  const roles = to.matched.reduce((acc, record) => record.meta.roles || acc, null)

  // token 已过期：先清登录态。受保护页面直接去登录页，避免带废 token 渲染页面后
  // 再被多个 401 打断，出现闪烁/白屏或连续报错；公开页面则静默降级为游客。
  if (userStore.token && isTokenExpired(userStore.token)) {
    userStore.clear()
    if (requiresAuth || roles) {
      ElMessage.warning('登录已过期，请重新登录')
      return { name: 'Login', query: { redirect: to.fullPath } }
    }
  }

  if (roles) {
    const isFarmerArea = roles.includes('farmer')
    const isBuyerArea = roles.includes('buyer')
    if (!userStore.isLogin) {
      ElMessage.warning(
        isFarmerArea ? '请先登录农户账号' : isBuyerArea ? '请先登录买家账号' : '请先登录管理员账号'
      )
      return { name: 'Home' }
    }
    if (!roles.includes(userStore.role)) {
      ElMessage.error(
        isFarmerArea
          ? '无权访问农户工作台'
          : isBuyerArea
            ? '请使用买家账号查看我的留言'
            : '无权访问管理后台'
      )
      return { name: 'Home' }
    }
  }

  if (requiresAuth && !userStore.isLogin) {
    ElMessage.warning('请先登录')
    return { name: 'Login', query: { redirect: to.fullPath } }
  }

  return true
})

export default router
