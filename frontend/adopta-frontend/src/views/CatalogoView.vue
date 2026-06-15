<!--
  ===========================================================
  CATÁLOGO DE ANIMALES
  - Listado público profesional
  - Filtros por nombre, especie, tamaño, estado y edad
  - Favoritos para usuarios autenticados
  - Paginación y tarjetas mejoradas
  ===========================================================
-->
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import TarjetaAnimal from '@/components/TarjetaAnimal.vue'
import { animalService } from '@/services/animalService'
import { favoritoService } from '@/services/favoritoService'
import { authStore } from '@/stores/auth'

const router = useRouter()

const animales = ref([])
const paginaActual = ref(0)
const totalPaginas = ref(0)
const totalElementos = ref(0)
const tamanoPagina = ref(8)
const cargando = ref(false)
const error = ref(null)

const especiesDisponibles = ref([])
const idsFavoritos = ref(new Set())

const filtros = ref({
  nombre: '',
  especie: '',
  edadMin: null,
  edadMax: null,
  tamano: '',
  estado: ''
})

const estados = [
  { value: 'DISPONIBLE', label: 'Disponibles', icon: 'bi-check-circle' },
  { value: 'RESERVADO', label: 'Reservados', icon: 'bi-clock-history' },
  { value: 'ADOPTADO', label: 'Adoptados', icon: 'bi-heart-fill' }
]

const hayFiltrosActivos = computed(() => {
  return Boolean(
    filtros.value.nombre ||
    filtros.value.especie ||
    filtros.value.edadMin ||
    filtros.value.edadMax ||
    filtros.value.tamano ||
    filtros.value.estado
  )
})

const disponibles = computed(() => animales.value.filter((a) => a.estado === 'DISPONIBLE').length)
const reservados = computed(() => animales.value.filter((a) => a.estado === 'RESERVADO').length)
const adoptados = computed(() => animales.value.filter((a) => a.estado === 'ADOPTADO').length)

const textoResultados = computed(() => {
  const total = Number(totalElementos.value || animales.value.length || 0)
  const visibles = animales.value.length

  if (cargando.value) {
    return 'Cargando catálogo...'
  }

  if (hayFiltrosActivos.value) {
    return `${visibles} resultado${visibles === 1 ? '' : 's'} encontrado${visibles === 1 ? '' : 's'} con los filtros actuales`
  }

  return `Mostrando ${visibles} de ${total} animales`
})

const paginasVisibles = computed(() => {
  const total = Number(totalPaginas.value || 0)
  const actual = Number(paginaActual.value || 0)

  if (total <= 1) {
    return []
  }

  const inicio = Math.max(0, actual - 2)
  const fin = Math.min(total - 1, actual + 2)
  const paginas = []

  for (let i = inicio; i <= fin; i++) {
    paginas.push(i)
  }

  return paginas
})


const normalizarImagenAnimal = (img) => {
  if (!img) return ''

  if (typeof img === 'string') return img

  return img.urlCompleta || img.urlImagen || img.nombreArchivo || img.imagen || ''
}

const enriquecerAnimalesConImagenes = async (lista) => {
  const base = Array.isArray(lista) ? lista : []

  return Promise.all(
    base.map(async (animal) => {
      const id = animal.idAnimal || animal.id_animal || animal.id

      if (!id) return animal

      try {
        const resp = await animalService.listarImagenes(id)
        const imagenes = Array.isArray(resp.data) ? resp.data : []

        if (imagenes.length === 0) {
          return animal
        }

        const primera = normalizarImagenAnimal(imagenes[0])

        return {
          ...animal,
          imagenes,
          imagenPrincipal: animal.imagenPrincipal || primera
        }
      } catch {
        return animal
      }
    })
  )
}

const cargarEspecies = async () => {
  try {
    const resp = await animalService.listarEspecies()
    especiesDisponibles.value = Array.isArray(resp.data) ? resp.data : []
  } catch {
    especiesDisponibles.value = []
  }
}

const cargar = async () => {
  cargando.value = true
  error.value = null

  try {
    const resp = await animalService.listarPaginado(
      paginaActual.value,
      tamanoPagina.value,
      'idAnimal'
    )

    const lista = resp.data?.content || []
    animales.value = await enriquecerAnimalesConImagenes(lista)
    totalPaginas.value = resp.data?.totalPages || 0
    totalElementos.value = resp.data?.totalElements || 0
  } catch {
    error.value = 'No se pudieron cargar los animales. Inténtalo de nuevo en unos segundos.'
    animales.value = []
    totalPaginas.value = 0
    totalElementos.value = 0
  } finally {
    cargando.value = false
  }
}

const cargarFavoritos = async () => {
  if (!authStore.state.autenticado) return

  try {
    const resp = await favoritoService.listar()

    if (Array.isArray(resp.data)) {
      idsFavoritos.value = new Set(
        resp.data.map((f) => f.idAnimal || f.animal?.idAnimal)
      )
    }
  } catch {
    idsFavoritos.value = new Set()
  }
}

const aplicarFiltros = async () => {
  cargando.value = true
  error.value = null
  paginaActual.value = 0

  try {
    const params = {}

    if (filtros.value.nombre?.trim()) params.nombre = filtros.value.nombre.trim()
    if (filtros.value.especie) params.especie = filtros.value.especie
    if (filtros.value.edadMin !== null && filtros.value.edadMin !== '') params.edadMin = filtros.value.edadMin
    if (filtros.value.edadMax !== null && filtros.value.edadMax !== '') params.edadMax = filtros.value.edadMax
    if (filtros.value.tamano) params.tamano = filtros.value.tamano
    if (filtros.value.estado) params.estado = filtros.value.estado

    const resp = await animalService.buscarConFiltros(params)

    const lista = Array.isArray(resp.data) ? resp.data : []
    animales.value = await enriquecerAnimalesConImagenes(lista)
    totalElementos.value = animales.value.length
    totalPaginas.value = 1
  } catch {
    error.value = 'No se pudieron aplicar los filtros. Revisa los datos introducidos.'
    animales.value = []
    totalElementos.value = 0
    totalPaginas.value = 0
  } finally {
    cargando.value = false
  }
}

const limpiarFiltros = async () => {
  filtros.value = {
    nombre: '',
    especie: '',
    edadMin: null,
    edadMax: null,
    tamano: '',
    estado: ''
  }

  paginaActual.value = 0
  await cargar()
}

const aplicarEstadoRapido = async (estado) => {
  filtros.value.estado = filtros.value.estado === estado ? '' : estado
  await aplicarFiltros()
}

const cambiarPagina = (n) => {
  if (n < 0 || n >= totalPaginas.value || n === paginaActual.value) return
  paginaActual.value = n
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

watch(paginaActual, async () => {
  if (!hayFiltrosActivos.value) {
    await cargar()
  }
})

const verFicha = (id) => {
  router.push(`/animal/${id}`)
}

const toggleFavorito = async (idAnimal) => {
  if (!authStore.state.autenticado) {
    router.push({
      name: 'Login',
      query: {
        redirect: '/catalogo',
        mensaje: 'Inicia sesión para guardar animales favoritos.'
      }
    })
    return
  }

  try {
    if (idsFavoritos.value.has(idAnimal)) {
      await favoritoService.quitar(idAnimal)
      idsFavoritos.value.delete(idAnimal)
    } else {
      await favoritoService.agregar(idAnimal)
      idsFavoritos.value.add(idAnimal)
    }

    idsFavoritos.value = new Set(idsFavoritos.value)
  } catch {
    alert('No se pudo actualizar el favorito. Inténtalo de nuevo.')
  }
}

onMounted(async () => {
  await cargarEspecies()
  await cargar()
  await cargarFavoritos()
})
</script>

<template>
  <div class="catalogo-page">
    <section class="catalogo-hero">
      <div class="hero-copy">
        <span class="hero-kicker">
          <i class="bi bi-house-heart"></i>
          Adopción responsable
        </span>

        <h1>
          Catálogo de animales
        </h1>

        <p>
          Encuentra a tu compañero ideal filtrando por especie, tamaño, edad o estado.
          Cada ficha contiene la información necesaria para iniciar una adopción segura.
        </p>
      </div>

      <div class="hero-panel">
        <span>Animales visibles</span>
        <strong>{{ totalElementos || animales.length }}</strong>
        <small>actualizado en tiempo real</small>
      </div>
    </section>

    <section class="stats-grid">
      <article class="stat-card">
        <span>Total</span>
        <strong>{{ totalElementos || animales.length }}</strong>
      </article>

      <article class="stat-card success">
        <span>Disponibles</span>
        <strong>{{ disponibles }}</strong>
      </article>

      <article class="stat-card warning">
        <span>Reservados</span>
        <strong>{{ reservados }}</strong>
      </article>

      <article class="stat-card muted">
        <span>Adoptados</span>
        <strong>{{ adoptados }}</strong>
      </article>
    </section>

    <section class="filtros-card">
      <div class="filtros-head">
        <div>
          <span class="section-kicker">Filtros</span>
          <h2>Busca por características</h2>
        </div>

        <button
          type="button"
          class="btn btn-outline-secondary"
          :disabled="!hayFiltrosActivos"
          @click="limpiarFiltros"
        >
          Limpiar filtros
        </button>
      </div>

      <form
        class="filtros-grid"
        @submit.prevent="aplicarFiltros"
      >
        <div class="campo campo-grande">
          <label>Nombre</label>
          <div class="input-icon">
            <i class="bi bi-search"></i>
            <input
              v-model="filtros.nombre"
              type="text"
              class="form-control"
              placeholder="Ejemplo: Luna, Coco, Mia..."
            />
          </div>
        </div>

        <div class="campo">
          <label>Especie</label>
          <select
            v-model="filtros.especie"
            class="form-select"
          >
            <option value="">Todas</option>
            <option
              v-for="esp in especiesDisponibles"
              :key="esp"
              :value="esp"
            >
              {{ esp }}
            </option>
          </select>
        </div>

        <div class="campo">
          <label>Tamaño</label>
          <select
            v-model="filtros.tamano"
            class="form-select"
          >
            <option value="">Todos</option>
            <option value="Pequeño">Pequeño</option>
            <option value="Mediano">Mediano</option>
            <option value="Grande">Grande</option>
          </select>
        </div>

        <div class="campo">
          <label>Estado</label>
          <select
            v-model="filtros.estado"
            class="form-select"
          >
            <option value="">Todos</option>
            <option value="DISPONIBLE">Disponible</option>
            <option value="RESERVADO">Reservado</option>
            <option value="ADOPTADO">Adoptado</option>
          </select>
        </div>

        <div class="campo">
          <label>Edad mín.</label>
          <input
            v-model.number="filtros.edadMin"
            type="number"
            min="0"
            max="40"
            class="form-control"
            placeholder="0"
          />
        </div>

        <div class="campo">
          <label>Edad máx.</label>
          <input
            v-model.number="filtros.edadMax"
            type="number"
            min="0"
            max="40"
            class="form-control"
            placeholder="20"
          />
        </div>

        <button
          type="submit"
          class="btn btn-success btn-buscar"
        >
          <i class="bi bi-search"></i>
          Buscar
        </button>
      </form>

      <div class="chips-estado">
        <button
          v-for="estado in estados"
          :key="estado.value"
          type="button"
          class="chip-estado"
          :class="{ activo: filtros.estado === estado.value }"
          @click="aplicarEstadoRapido(estado.value)"
        >
          <i :class="`bi ${estado.icon}`"></i>
          {{ estado.label }}
        </button>
      </div>
    </section>

    <section class="resultados-head">
      <div>
        <span class="section-kicker">Resultados</span>
        <h2>{{ textoResultados }}</h2>
      </div>

      <div
        v-if="hayFiltrosActivos"
        class="active-filters"
      >
        <span v-if="filtros.nombre">Nombre: {{ filtros.nombre }}</span>
        <span v-if="filtros.especie">{{ filtros.especie }}</span>
        <span v-if="filtros.tamano">{{ filtros.tamano }}</span>
        <span v-if="filtros.estado">{{ filtros.estado }}</span>
        <span v-if="filtros.edadMin !== null && filtros.edadMin !== ''">Desde {{ filtros.edadMin }} años</span>
        <span v-if="filtros.edadMax !== null && filtros.edadMax !== ''">Hasta {{ filtros.edadMax }} años</span>
      </div>
    </section>

    <div
      v-if="error"
      class="alert alert-danger shadow-sm"
    >
      {{ error }}
    </div>

    <div
      v-if="cargando"
      class="grid-animales"
    >
      <div
        v-for="n in 8"
        :key="n"
        class="skeleton-card"
      >
        <div class="skeleton-img"></div>
        <div class="skeleton-line w-75"></div>
        <div class="skeleton-line w-50"></div>
        <div class="skeleton-line"></div>
      </div>
    </div>

    <div
      v-else-if="animales.length === 0"
      class="empty-card"
    >
      <div class="empty-icon">
        <i class="bi bi-search-heart"></i>
      </div>

      <h3>No hay animales que coincidan</h3>
      <p>Prueba a cambiar los filtros o limpiar la búsqueda para ver más resultados.</p>

      <button
        type="button"
        class="btn btn-success"
        @click="limpiarFiltros"
      >
        Ver todos los animales
      </button>
    </div>

    <div
      v-else
      class="grid-animales"
    >
      <TarjetaAnimal
        v-for="a in animales"
        :key="a.idAnimal"
        :animal="a"
        :es-favorito="idsFavoritos.has(a.idAnimal)"
        :mostrar-boton-favorito="authStore.state.autenticado"
        @ver-ficha="verFicha"
        @toggle-favorito="toggleFavorito"
      />
    </div>

    <nav
      v-if="totalPaginas > 1 && !hayFiltrosActivos"
      class="paginacion"
    >
      <button
        class="btn-pag"
        :disabled="paginaActual === 0"
        @click="cambiarPagina(paginaActual - 1)"
      >
        <i class="bi bi-chevron-left"></i>
        Anterior
      </button>

      <button
        v-for="p in paginasVisibles"
        :key="p"
        class="btn-num"
        :class="{ activo: p === paginaActual }"
        @click="cambiarPagina(p)"
      >
        {{ p + 1 }}
      </button>

      <button
        class="btn-pag"
        :disabled="paginaActual + 1 >= totalPaginas"
        @click="cambiarPagina(paginaActual + 1)"
      >
        Siguiente
        <i class="bi bi-chevron-right"></i>
      </button>
    </nav>
  </div>
</template>

<style scoped>
.catalogo-page {
  min-height: 100vh;
  max-width: 1240px;
  margin: 0 auto;
  padding: 34px 18px 56px;
}

.catalogo-hero {
  background:
    linear-gradient(135deg, rgba(25, 135, 84, 0.96), rgba(32, 201, 151, 0.88)),
    url('https://images.unsplash.com/photo-1450778869180-41d0601e046e?auto=format&fit=crop&w=1400&q=80');
  background-size: cover;
  background-position: center;
  color: white;
  border-radius: 32px;
  padding: 42px;
  box-shadow: 0 24px 65px rgba(25, 135, 84, 0.24);
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  margin-bottom: 22px;
}

.hero-copy {
  max-width: 760px;
}

.hero-kicker,
.section-kicker {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-weight: 950;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  font-size: 0.78rem;
}

.hero-kicker {
  background: rgba(255, 255, 255, 0.92);
  color: #198754;
  border-radius: 999px;
  padding: 8px 14px;
  margin-bottom: 16px;
}

.section-kicker {
  color: #198754;
}

.catalogo-hero h1 {
  font-size: clamp(2.2rem, 5vw, 4rem);
  line-height: 1;
  font-weight: 950;
  margin-bottom: 14px;
}

.catalogo-hero p {
  font-size: 1.08rem;
  opacity: 0.96;
  margin: 0;
}

.hero-panel {
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.32);
  backdrop-filter: blur(8px);
  border-radius: 24px;
  padding: 22px 26px;
  min-width: 210px;
  text-align: right;
}

.hero-panel span,
.hero-panel small {
  display: block;
  opacity: 0.9;
  font-weight: 800;
}

.hero-panel strong {
  display: block;
  font-size: 2.3rem;
  font-weight: 950;
  margin: 4px 0;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 22px;
}

.stat-card {
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 22px;
  padding: 20px;
  box-shadow: 0 12px 32px rgba(15, 23, 42, 0.07);
}

.stat-card span {
  color: #667085;
  font-weight: 850;
}

.stat-card strong {
  display: block;
  color: #198754;
  font-size: 2rem;
  font-weight: 950;
  margin-top: 4px;
}

.stat-card.warning strong {
  color: #f59f00;
}

.stat-card.muted strong {
  color: #667085;
}

.filtros-card,
.empty-card,
.resultados-head {
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 26px;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.07);
}

.filtros-card {
  padding: 24px;
  margin-bottom: 24px;
}

.filtros-head,
.resultados-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  align-items: center;
}

.filtros-head {
  margin-bottom: 18px;
}

.filtros-head h2,
.resultados-head h2 {
  color: #111827;
  font-weight: 950;
  margin: 4px 0 0;
}

.filtros-grid {
  display: grid;
  grid-template-columns: 1.7fr 1fr 1fr 1fr 0.75fr 0.75fr auto;
  gap: 12px;
  align-items: end;
}

.campo label {
  display: block;
  color: #344054;
  font-weight: 850;
  margin-bottom: 7px;
  font-size: 0.9rem;
}

.input-icon {
  position: relative;
}

.input-icon i {
  position: absolute;
  left: 14px;
  top: 50%;
  transform: translateY(-50%);
  color: #198754;
}

.input-icon .form-control {
  padding-left: 40px;
}

.form-control,
.form-select {
  border-radius: 14px;
  padding: 11px 13px;
}

.btn-buscar {
  border-radius: 14px;
  font-weight: 900;
  padding: 11px 20px;
  white-space: nowrap;
}

.chips-estado {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.chip-estado {
  border: 1px solid #ccebd9;
  background: #f4fbf7;
  color: #198754;
  border-radius: 999px;
  padding: 9px 14px;
  font-weight: 900;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  transition: all 0.18s ease;
}

.chip-estado:hover,
.chip-estado.activo {
  background: #198754;
  color: white;
  border-color: #198754;
}

.resultados-head {
  padding: 20px 24px;
  margin-bottom: 24px;
}

.active-filters {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.active-filters span {
  background: #eaf7ef;
  color: #198754;
  border-radius: 999px;
  padding: 6px 10px;
  font-weight: 850;
  font-size: 0.8rem;
}

.grid-animales {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 24px;
  margin-bottom: 34px;
}

.empty-card {
  text-align: center;
  padding: 52px 24px;
  margin-bottom: 34px;
}

.empty-icon {
  width: 78px;
  height: 78px;
  margin: 0 auto 18px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #198754;
  background: #eaf7ef;
  font-size: 2rem;
}

.empty-card h3 {
  color: #111827;
  font-weight: 950;
}

.empty-card p {
  color: #667085;
}

.skeleton-card {
  background: white;
  border-radius: 24px;
  padding: 16px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.skeleton-img,
.skeleton-line {
  background: linear-gradient(90deg, #eef2f3, #f8faf9, #eef2f3);
  background-size: 200% 100%;
  animation: skeleton 1.2s ease-in-out infinite;
}

.skeleton-img {
  height: 200px;
  border-radius: 18px;
  margin-bottom: 14px;
}

.skeleton-line {
  height: 14px;
  border-radius: 999px;
  margin: 10px 0;
}

@keyframes skeleton {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

.paginacion {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
  margin: 36px 0 0;
}

.btn-pag,
.btn-num {
  border: 1px solid #198754;
  border-radius: 14px;
  padding: 10px 15px;
  background: white;
  color: #198754;
  font-weight: 900;
  transition: all 0.18s ease;
}

.btn-pag:hover:not(:disabled),
.btn-num:hover,
.btn-num.activo {
  background: #198754;
  color: white;
}

.btn-pag:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

@media (max-width: 1100px) {
  .filtros-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .campo-grande {
    grid-column: span 3;
  }

  .btn-buscar {
    grid-column: span 3;
  }
}

@media (max-width: 768px) {
  .catalogo-page {
    padding: 20px 14px 42px;
  }

  .catalogo-hero,
  .filtros-head,
  .resultados-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .catalogo-hero {
    padding: 28px;
  }

  .hero-panel {
    width: 100%;
    text-align: left;
  }

  .stats-grid,
  .filtros-grid {
    grid-template-columns: 1fr;
  }

  .campo-grande,
  .btn-buscar {
    grid-column: auto;
  }

  .active-filters {
    justify-content: flex-start;
  }

  .paginacion {
    flex-wrap: wrap;
  }
}
</style>
