import { createApp } from 'vue'
import './style.css'
import App from './App.vue'
import pinia from './stores/index.js'

// 创建应用实例
const app = createApp(App)

// 使用 Pinia
app.use(pinia)

// 挂载应用
app.mount('#app')

// 初始化应用 store
import { useAppStore } from './stores/index.js'
const appStore = useAppStore()
appStore.initialize()
