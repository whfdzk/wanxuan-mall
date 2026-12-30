import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import { createPinia } from 'pinia'
import { createApp } from 'vue'
import App from './App.vue'
import { setUnauthorizedHandler } from './api/request'
import router from './router'
import { useUserStore } from './stores/user'
// 自己的样式放在组件库后面，才能盖住它的默认颜色
import './styles/theme.css'
import './styles/base.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })

setUnauthorizedHandler(() => {
  useUserStore().clear()
  const current = router.currentRoute.value
  // 刚打开页面、还没进到任何路由时，由路由守卫负责跳转，这里不抢
  if (current.matched.length > 0 && current.path !== '/login') {
    void router.replace({ path: '/login', query: { redirect: current.fullPath } })
  }
})

app.mount('#app')
