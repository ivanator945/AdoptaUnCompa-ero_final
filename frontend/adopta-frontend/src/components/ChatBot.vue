<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { animalService } from '@/services/animalService'
import { authStore } from '@/stores/auth'

const router = useRouter()

/* =========================
   UI
========================= */
const abierto = ref(false)
const loading = ref(false)
const modo = ref('recomendados') // recomendados | buscar

/* =========================
   DATA
========================= */
const animales = ref(null) // null = nunca buscado

/* =========================
   USER
========================= */
const usuario = computed(() => authStore.state.email)

/* =========================
   FILTROS
========================= */
const filtros = ref({
  nombre: '',
  especie: '',
  tamano: '',
  edadMax: null
})

/* =========================
   RESET
========================= */
const reset = () => {
  filtros.value = {
    nombre: '',
    especie: '',
    tamano: '',
    edadMax: null
  }
  animales.value = null
}

/* =========================
   BUSCAR BD
========================= */
const buscar = async (params) => {
  loading.value = true
  try {
    const res = await animalService.buscarConFiltros(params)
    animales.value = res.data || []
  } catch {
    animales.value = []
  } finally {
    loading.value = false
  }
}

/* =========================
   RECOMENDADOS
========================= */
const cargarRecomendados = async () => {
  modo.value = 'recomendados'
  await buscar({ estado: 'DISPONIBLE' })
}

/* =========================
   IR A BUSCAR (VACÍO)
========================= */
const abrirBuscar = () => {
  modo.value = 'buscar'
  reset()
}

/* =========================
   SEARCH MANUAL (SOLO BOTÓN)
========================= */
const handleSearch = async () => {
  const params = {}

  if (filtros.value.nombre) params.nombre = filtros.value.nombre
  if (filtros.value.especie) params.especie = filtros.value.especie
  if (filtros.value.tamano) params.tamano = filtros.value.tamano
  if (filtros.value.edadMax) params.edadMax = filtros.value.edadMax

  await buscar(params)
}

/* =========================
   VER FICHA
========================= */
const verFicha = (a) => {
  const id = a.idAnimal || a.id
  if (!id) return
  router.push(`/animal/${id}`)
}

/* =========================
   TOGGLE PANEL
========================= */
const toggle = () => {
  abierto.value = !abierto.value
  if (!abierto.value) reset()
}

onMounted(() => {
  cargarRecomendados()
})

onUnmounted(() => {
  reset()
})
</script>

<template>
  <!-- BOTÓN -->
  <div class="chat-float" @click="toggle">
    🐾
  </div>

  <!-- PANEL -->
  <div v-if="abierto" class="chat-panel">

    <!-- HEADER -->
    <div class="chat-header">
      <span>🐶 Adopción inteligente <small v-if="usuario">· {{ usuario }}</small></span>
      <button @click="toggle">✖</button>
    </div>

    <!-- BOTONES -->
    <div class="chat-tabs">
      <button :class="{ active: modo === 'recomendados' }" @click="cargarRecomendados">
        Recomendados
      </button>

      <button :class="{ active: modo === 'buscar' }" @click="abrirBuscar">
        Buscar
      </button>
    </div>

    <!-- BODY -->
    <div class="chat-body">

      <!-- BUSCAR -->
      <div v-if="modo === 'buscar'" class="filtros">

        <input v-model="filtros.nombre" placeholder="Nombre" />
        <input v-model="filtros.especie" placeholder="Especie (perro, gato)" />
        <input v-model="filtros.tamano" placeholder="Tamaño (pequeño, grande...)" />
        <input type="number" v-model="filtros.edadMax" placeholder="Edad máxima" />

        <button class="btn" @click="handleSearch">
          Buscar
        </button>

      </div>

      <!-- LOADING -->
      <div v-if="loading">Buscando...</div>

      <!-- EMPTY -->
      <div v-if="!loading && animales && animales.length === 0" class="empty">
        No hay resultados 😿
      </div>

      <!-- RESULTADOS -->
      <div v-for="a in animales" :key="a.idAnimal || a.id" class="animal-card">

        <strong>{{ a.nombre }}</strong>
        <p>{{ a.especie }} · {{ a.edad }} años · {{ a.tamano }}</p>

        <button class="btn-mini" @click="verFicha(a)">
          Ver ficha
        </button>

      </div>

    </div>
  </div>
</template>

<style scoped>
.chat-float {
  position: fixed;
  bottom: 20px;
  right: 20px;
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: var(--color-primario);
  color: white;
  font-size: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 9999;
}

.chat-panel {
  position: fixed;
  bottom: 90px;
  right: 20px;
  width: 380px;
  height: 520px;
  background: white;
  border-radius: var(--radius);
  box-shadow: var(--sombra-premium);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  z-index: 9999;
}

.chat-header {
  background: var(--color-primario);
  color: white;
  padding: 10px;
  display: flex;
  justify-content: space-between;
}

.chat-tabs {
  display: flex;
}

.chat-tabs button {
  flex: 1;
  padding: 10px;
  border: none;
  background: #eee;
}

.chat-tabs .active {
  background: var(--color-primario);
  color: white;
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 10px;
}

.filtros {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.animal-card {
  background: #f5f5f5;
  margin-top: 10px;
  padding: 10px;
  border-radius: 10px;
}

.btn {
  background: var(--color-primario);
  color: white;
  padding: 8px;
  border: none;
}

.btn-mini {
  background: var(--color-primario);
  color: white;
  border: none;
  padding: 6px;
  border-radius: 8px;
}

.empty {
  text-align: center;
  margin-top: 20px;
  color: #777;
}
</style>