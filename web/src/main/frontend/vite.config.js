import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'node:path'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // 加载环境变量
  const env = loadEnv(mode, process.cwd(), '')
  
  return {
    // base: '/agent-hub/frontend/',
      base: '/agent-hub/',
    plugins: [vue()],
    resolve: {
      alias: {
        // 使用带模板编译器的构建，支持在 JS 中以字符串 template 定义组件
        vue: resolve(__dirname, 'node_modules/vue/dist/vue.esm-bundler.js')
      }
    },
    build: {
      outDir: '../resources/static',
      emptyOutDir: true,
      rollupOptions: {
        input: {
          index: resolve(__dirname, 'index.html'),
          assistant: resolve(__dirname, 'assistant.html')
        },
        output: {
          manualChunks: undefined
        }
      }
    },
    server: {
      proxy: {
        '/agent-hub/frontend': {
          target: 'http://localhost:9966',
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/agent-hub\/frontend/, '/agent-hub')
        }
      }
    },
    // 定义全局常量替换
    define: {
      __APP_ENV__: JSON.stringify(env.APP_ENV || mode),
      __VUE_OPTIONS_API__: 'true',
      __VUE_PROD_DEVTOOLS__: 'false',
      __VUE_PROD_HYDRATION_MISMATCH_DETAILS__: 'false'
    }
  }
})
