import { defineConfig, loadEnv } from 'vite'
import uniPlugin from '@dcloudio/vite-plugin-uni'

// 这个插件是按 CommonJS 发布的，不同打包方式下 default 可能多包一层，这里兼容一下
const uni = ((uniPlugin as any).default ?? uniPlugin) as typeof uniPlugin

export default defineConfig(({ mode }) => {
  // 先读 .env 文件，再让真正的环境变量盖过它
  const env = { ...loadEnv(mode, process.cwd(), ''), ...process.env }
  const port = Number(env.APP_PORT || 5174)
  const apiBase = env.API_BASE || 'http://localhost:8080'

  return {
    // 用相对路径，打包出来的文件放在哪个子目录下都能打开
    base: './',
    plugins: [uni()],
    server: {
      port,
      strictPort: true,
      // 页面和后端端口不同，浏览器会拦跨域请求；让开发服务器代为转发就没有这个问题
      proxy: { '/api': { target: apiBase, changeOrigin: true } },
    },
  }
})
