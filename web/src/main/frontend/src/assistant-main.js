import { createApp } from 'vue'
import './style.css'
import AgentChat from './components/AgentChat.vue'
import pinia from './stores/index.js'

const app = createApp(AgentChat)
app.use(pinia)
app.mount('#app')
