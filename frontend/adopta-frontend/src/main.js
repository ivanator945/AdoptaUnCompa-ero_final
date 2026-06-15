import './assets/main.css'

import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { createPinia } from 'pinia'

// Bootstrap
import 'bootstrap/dist/css/bootstrap.min.css'
import 'bootstrap/dist/js/bootstrap.bundle.min.js'
import 'bootstrap-icons/font/bootstrap-icons.css'

// Estilos propios
import './assets/styles/variables.css'
import './assets/styles/primaria.css'

const app = createApp(App)

// Pinia
const pinia = createPinia()

app.use(pinia)

// Router
app.use(router)

// Montar app
app.mount('#app')