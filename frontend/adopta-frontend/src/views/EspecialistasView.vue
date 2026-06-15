<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink } from 'vue-router'
import { especialistaService } from '@/services/especialistaService'

const especialistas = ref([])
const seleccionado = ref(null)
const cargando = ref(false)
const error = ref('')
const busqueda = ref('')
const filtroTipo = ref('TODOS')

const imagenPorDefecto = 'https://images.unsplash.com/photo-1559839734-2b71ea197ec2?auto=format&fit=crop&w=1000&q=80'

const limpiarTexto = (valor) => {
  return String(valor || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .trim()
    .toUpperCase()
}

const normalizarTipo = (especialista) => {
  const tipo = limpiarTexto(especialista?.tipo)
  const especialidad = limpiarTexto(especialista?.especialidad)
  const descripcion = limpiarTexto(especialista?.descripcion || especialista?.resumen)
  const combinado = `${tipo} ${especialidad} ${descripcion}`

  if (tipo === 'VETERINARIO' || tipo === 'VETERINARIA') {
    return 'VETERINARIO'
  }

  if (tipo === 'ESPECIALISTA') {
    return 'ESPECIALISTA'
  }

  if (
    combinado.includes('VETERINARI') ||
    combinado.includes('MEDICINA GENERAL') ||
    combinado.includes('FELINA') ||
    combinado.includes('VACUN') ||
    combinado.includes('REVISION')
  ) {
    return 'VETERINARIO'
  }

  return 'ESPECIALISTA'
}

const etiquetaTipo = (tipo) => {
  return tipo === 'VETERINARIO' ? 'Veterinario' : 'Especialista'
}

const normalizar = (e) => ({
  idEspecialista: e.idEspecialista || e.id_especialista || e.id,
  nombre: e.nombre || 'Especialista',
  especialidad: e.especialidad || 'Especialidad no indicada',
  tipo: normalizarTipo(e),
  email: e.email || '',
  telefono: e.telefono || '',
  descripcion: e.descripcion || '',
  imagen: e.imagen || '',
  resumen: e.resumen || e.descripcion || '',
  historia: e.historia || '',
  experiencia: e.experiencia || '',
  formacion: e.formacion || '',
  horario: e.horario || '',
  servicios: e.servicios || '',
  activo: e.activo !== false && e.activo !== 0,
  visible: e.visible !== false && e.visible !== 0,
  orden: Number(e.orden || 0)
})

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''

    const resp = await especialistaService.listarPublicos()
    especialistas.value = Array.isArray(resp.data)
      ? resp.data.map(normalizar)
      : []

    seleccionado.value = especialistas.value[0] || null
  } catch (e) {
    error.value = e?.response?.data?.mensaje || e?.mensajeSeguro || 'No se pudieron cargar los especialistas.'
  } finally {
    cargando.value = false
  }
}

onMounted(cargar)

const especialistasFiltrados = computed(() => {
  const q = limpiarTexto(busqueda.value)
  const tipoSeleccionado = limpiarTexto(filtroTipo.value || 'TODOS')

  return especialistas.value.filter((e) => {
    const tipoActual = normalizarTipo(e)

    const coincideTipo =
      tipoSeleccionado === 'TODOS' ||
      tipoActual === tipoSeleccionado

    const textoBuscable = limpiarTexto([
      e.nombre,
      e.especialidad,
      e.resumen,
      e.descripcion,
      e.historia,
      e.servicios,
      e.formacion,
      e.experiencia
    ].join(' '))

    const coincideTexto = !q || textoBuscable.includes(q)

    return coincideTipo && coincideTexto
  })
})

watch(
  especialistasFiltrados,
  (lista) => {
    if (!lista.length) {
      seleccionado.value = null
      return
    }

    const sigueVisible = lista.some((e) => {
      return Number(e.idEspecialista) === Number(seleccionado.value?.idEspecialista)
    })

    if (!sigueVisible) {
      seleccionado.value = lista[0]
    }
  },
  { immediate: false }
)

const elegir = (especialista) => {
  seleccionado.value = especialista
}

const imagen = (especialista) => especialista?.imagen || imagenPorDefecto

const lineas = (texto) => String(texto || '')
  .split(/\n+/)
  .map((l) => l.trim())
  .filter(Boolean)
</script>

<template>
  <div class="especialistas-page">
    <section class="hero-especialistas">
      <div class="container">
        <span class="hero-badge">
          Equipo veterinario y especialistas
        </span>

        <h1>
          Profesionales que acompañan el bienestar de tu mascota
        </h1>

        <p>
          Conoce a los veterinarios y especialistas colaboradores. Puedes revisar su historia,
          especialidad y solicitar una cita desde tu área personal.
        </p>

        <div class="hero-actions">
          <RouterLink to="/area-personal" class="btn btn-light btn-lg fw-bold">
            Pedir cita
          </RouterLink>

          <a href="#equipo" class="btn btn-outline-light btn-lg fw-bold">
            Ver equipo
          </a>
        </div>
      </div>
    </section>

    <main class="container py-5" id="equipo">
      <div v-if="error" class="alert alert-danger shadow-sm">
        {{ error }}
      </div>

      <div v-if="cargando" class="alert alert-info shadow-sm">
        Cargando especialistas...
      </div>

      <section class="toolbar-card mb-4">
        <div>
          <span class="section-kicker">Especialistas</span>
          <h2>Encuentra el perfil adecuado</h2>
          <p>Filtra por veterinarios, especialistas o por el tipo de ayuda que necesitas.</p>
        </div>

        <div class="toolbar-actions">
          <input
            v-model="busqueda"
            class="form-control"
            placeholder="Buscar por nombre, especialidad o servicio..."
          />

          <select v-model="filtroTipo" class="form-select">
            <option value="TODOS">Todos</option>
            <option value="VETERINARIO">Veterinarios</option>
            <option value="ESPECIALISTA">Especialistas</option>
          </select>
        </div>
      </section>

      <div v-if="!cargando && especialistasFiltrados.length === 0" class="empty-card">
        <div class="empty-icon">🩺</div>
        <h3>No hay especialistas disponibles</h3>
        <p>Prueba con otro filtro o vuelve más tarde.</p>
      </div>

      <div v-else class="row g-4">
        <div class="col-lg-7 especialistas-list-column">
          <div
            class="row g-4 especialistas-scroll-panel"
            :class="{ scrollable: especialistasFiltrados.length > 4 }"
          >
            <div
              v-for="e in especialistasFiltrados"
              :key="e.idEspecialista"
              class="col-md-6"
            >
              <article
                class="specialist-card"
                :class="{ active: seleccionado?.idEspecialista === e.idEspecialista }"
                @click="elegir(e)"
              >
                <div class="image-wrap">
                  <img :src="imagen(e)" :alt="e.nombre" />
                  <span class="type-pill">
                    {{ etiquetaTipo(e.tipo) }}
                  </span>
                </div>

                <div class="card-body-custom">
                  <h3>{{ e.nombre }}</h3>
                  <strong>{{ e.especialidad }}</strong>
                  <p>{{ e.resumen || e.descripcion }}</p>

                  <button type="button" class="btn btn-outline-success w-100">
                    Ver historia
                  </button>
                </div>
              </article>
            </div>
          </div>
        </div>

        <div class="col-lg-5">
          <aside v-if="seleccionado" class="detail-card">
            <img :src="imagen(seleccionado)" :alt="seleccionado.nombre" />

            <div class="detail-body">
              <span class="type-pill static">
                {{ etiquetaTipo(seleccionado.tipo) }}
              </span>

              <h2>{{ seleccionado.nombre }}</h2>
              <h3>{{ seleccionado.especialidad }}</h3>

              <p class="lead-text">
                {{ seleccionado.resumen || seleccionado.descripcion }}
              </p>

              <div class="info-grid">
                <div v-if="seleccionado.experiencia">
                  <span>Experiencia</span>
                  <strong>{{ seleccionado.experiencia }}</strong>
                </div>

                <div v-if="seleccionado.horario">
                  <span>Horario</span>
                  <strong>{{ seleccionado.horario }}</strong>
                </div>
              </div>

              <section v-if="seleccionado.historia" class="detail-section">
                <h4>Su historia</h4>
                <p>{{ seleccionado.historia }}</p>
              </section>

              <section v-if="seleccionado.formacion" class="detail-section">
                <h4>Formación</h4>
                <p>{{ seleccionado.formacion }}</p>
              </section>

              <section v-if="lineas(seleccionado.servicios).length" class="detail-section">
                <h4>Puede ayudarte con</h4>
                <div class="service-list">
                  <span v-for="servicio in lineas(seleccionado.servicios)" :key="servicio">
                    {{ servicio }}
                  </span>
                </div>
              </section>

              <RouterLink to="/area-personal" class="btn btn-success w-100 btn-lg mt-3">
                Solicitar cita con este especialista
              </RouterLink>
            </div>
          </aside>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.especialistas-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(25, 135, 84, 0.13), transparent 28%),
    #f6f8f7;
}

.hero-especialistas {
  background:
    linear-gradient(135deg, rgba(25, 135, 84, 0.96), rgba(32, 201, 151, 0.88)),
    url('https://images.unsplash.com/photo-1628009368231-7bb7cfcb0def?auto=format&fit=crop&w=1400&q=80');
  background-size: cover;
  background-position: center;
  color: white;
  padding: 90px 0;
}

.hero-badge {
  display: inline-block;
  background: white;
  color: #198754;
  border-radius: 999px;
  padding: 8px 14px;
  font-weight: 950;
  margin-bottom: 18px;
}

.hero-especialistas h1 {
  max-width: 900px;
  font-weight: 950;
  font-size: clamp(2.2rem, 5vw, 4.2rem);
  line-height: 1;
}

.hero-especialistas p {
  max-width: 780px;
  font-size: 1.12rem;
  opacity: 0.96;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 24px;
}

.toolbar-card,
.empty-card,
.specialist-card,
.detail-card {
  background: white;
  border-radius: 26px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);
}

.toolbar-card {
  padding: 24px;
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
}

.section-kicker {
  color: #198754;
  font-weight: 950;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  font-size: 0.78rem;
}

.toolbar-card h2 {
  font-weight: 950;
  color: #111827;
  margin: 4px 0;
}

.toolbar-card p {
  margin: 0;
  color: #667085;
}

.toolbar-actions {
  min-width: min(520px, 100%);
  display: flex;
  gap: 12px;
}

.empty-card {
  text-align: center;
  padding: 44px;
}

.empty-icon {
  font-size: 2.5rem;
  margin-bottom: 12px;
}


.especialistas-list-column {
  min-width: 0;
}

.especialistas-scroll-panel {
  padding-right: 4px;
}

.especialistas-scroll-panel.scrollable {
  max-height: min(880px, calc(100vh - 150px));
  overflow-y: auto;
  overflow-x: hidden;
  padding: 4px 12px 8px 4px;
  margin-right: -4px;
  border-radius: 28px;
  scroll-behavior: smooth;
}

.especialistas-scroll-panel.scrollable::-webkit-scrollbar {
  width: 10px;
}

.especialistas-scroll-panel.scrollable::-webkit-scrollbar-track {
  background: rgba(25, 135, 84, 0.08);
  border-radius: 999px;
}

.especialistas-scroll-panel.scrollable::-webkit-scrollbar-thumb {
  background: rgba(25, 135, 84, 0.45);
  border-radius: 999px;
  border: 2px solid rgba(246, 248, 247, 0.95);
}

.especialistas-scroll-panel.scrollable::-webkit-scrollbar-thumb:hover {
  background: rgba(25, 135, 84, 0.68);
}

.specialist-card {
  overflow: hidden;
  height: 100%;
  cursor: pointer;
  border: 2px solid transparent;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.specialist-card:hover,
.specialist-card.active {
  transform: translateY(-4px);
  border-color: rgba(25, 135, 84, 0.35);
  box-shadow: 0 22px 48px rgba(15, 23, 42, 0.13);
}

.image-wrap {
  position: relative;
  height: 220px;
}

.image-wrap img,
.detail-card > img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.type-pill {
  position: absolute;
  top: 14px;
  left: 14px;
  background: #198754;
  color: white;
  border-radius: 999px;
  padding: 7px 12px;
  font-size: 0.78rem;
  font-weight: 950;
}

.type-pill.static {
  position: static;
  display: inline-block;
  margin-bottom: 12px;
}

.card-body-custom {
  padding: 22px;
}

.card-body-custom h3,
.detail-body h2 {
  font-weight: 950;
  color: #111827;
}

.card-body-custom strong,
.detail-body h3 {
  display: block;
  color: #198754;
  margin-bottom: 10px;
  font-size: 1rem;
}

.card-body-custom p,
.lead-text,
.detail-section p {
  color: #667085;
}

.detail-card {
  position: sticky;
  top: 90px;
  overflow: hidden;
}

.detail-card > img {
  height: 260px;
}

.detail-body {
  padding: 26px;
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin: 18px 0;
}

.info-grid div {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 14px;
}

.info-grid span {
  display: block;
  color: #667085;
  font-weight: 800;
  font-size: 0.8rem;
}

.info-grid strong {
  color: #198754;
  font-size: 0.95rem;
}

.detail-section {
  margin-top: 20px;
}

.detail-section h4 {
  font-weight: 950;
  color: #111827;
}

.service-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.service-list span {
  background: #eaf7ef;
  color: #198754;
  border-radius: 999px;
  padding: 7px 11px;
  font-weight: 900;
  font-size: 0.82rem;
}

@media (max-width: 992px) {
  .especialistas-scroll-panel.scrollable {
    max-height: none;
    overflow: visible;
    padding: 0;
    margin-right: 0;
  }

  .toolbar-card,
  .toolbar-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .detail-card {
    position: static;
  }
}

@media (max-width: 768px) {
  .hero-especialistas {
    padding: 60px 0;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }
}
</style>
