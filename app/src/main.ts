import { createSSRApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'

// uni-app 约定导出 createApp，由框架来调用和挂载
export function createApp() {
  const app = createSSRApp(App)
  app.use(createPinia())
  return { app }
}
