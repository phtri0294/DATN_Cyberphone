//  Task: S2-09 | Sang
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { initializeSession } from './services/api'
import './style.css'
import './management.css'
await initializeSession()
createApp(App).use(router).mount('#app')
