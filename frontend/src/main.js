import { createApp } from 'vue'
import { createPinia } from 'pinia'

// 样式顺序：
// 1) 显式引入 Message/MessageBox/Loading 的按需样式（这些是 JS API，不是模板组件）；
// 2) styles/element/index.scss 只做 Element Plus 主色 CSS 变量覆盖；
// 3) 项目全局样式最后引入，覆盖组件细节。
// 不要再 import 'element-plus/dist/index.css'：那一份是完整默认蓝色主题。
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import 'element-plus/es/components/loading/style/css'
import './styles/element/index.scss'
import './styles/index.scss'
import './styles/admin.scss'

import App from './App.vue'
import router from './router'

const app = createApp(App)

app.use(createPinia())
app.use(router)

app.mount('#app')
