import { fileURLToPath, URL } from 'node:url'
import vue from '@vitejs/plugin-vue'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  // 第三个参数传空串，表示不带 VITE_ 前缀的变量也读进来。
  // 这两个变量只在开发服务器里用，不会被打进页面代码
  const env = loadEnv(mode, process.cwd(), '')
  const apiBase = env.API_BASE || 'http://localhost:8080'

  return {
    plugins: [vue()],
    // 用相对路径，打包结果放在哪个目录下都能打开
    base: './',
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    server: {
      port: Number(env.ADMIN_PORT) || 5173,
      // 端口被占就直接报错，免得悄悄换了端口还以为没启动
      strictPort: true,
      proxy: {
        '/api': { target: apiBase, changeOrigin: true },
      },
    },
    build: {
      // Element Plus 是整包引入的，单个文件一兆多属于正常
      chunkSizeWarningLimit: 1200,
      rollupOptions: {
        output: {
          // 组件库和图表库很少变，单独打包，浏览器能一直用缓存
          manualChunks(id) {
            if (!id.includes('node_modules')) return undefined
            if (id.includes('echarts') || id.includes('zrender')) return 'echarts'
            if (id.includes('element-plus') || id.includes('@element-plus')) return 'element-plus'
            return 'vendor'
          },
        },
      },
    },
  }
})
