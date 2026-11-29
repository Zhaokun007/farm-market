import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// 开发环境后端地址：SpringBoot 默认监听 8080
const BACKEND_ORIGIN = 'http://localhost:8080'

export default defineConfig({
  plugins: [
    vue(),
    // Element Plus 按需注册组件：只打包模板里真正用到的组件。
    // importStyle: 'css' 让组件样式也按需引入，主色由 styles/element/index.scss 的 CSS 变量覆盖。
    Components({
      resolvers: [ElementPlusResolver({ importStyle: 'css' })],
      dts: false
    })
  ],
  resolve: {
    alias: {
      // @ 指向 src，避免出现 ../../../ 这种相对路径
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    proxy: {
      // 后端接口本身带 /api 前缀，这里原样转发，不能加 rewrite
      '/api': {
        target: BACKEND_ORIGIN,
        changeOrigin: true
      },
      // 图片等静态资源也是后端相对路径（/upload/yyyyMMdd/xxx.jpg），单独代理
      '/upload': {
        target: BACKEND_ORIGIN,
        changeOrigin: true
      }
    }
  }
})
