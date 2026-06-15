<script setup>
import { computed, onMounted, ref } from 'vue'
import { donacionService } from '@/services/donacionService'

const donaciones = ref([])
const cargando = ref(false)
const error = ref('')
const busqueda = ref('')
const filtroTipo = ref('TODOS')
const filtroEstado = ref('TODOS')
const cantidadMin = ref('')
const cantidadMax = ref('')
const fechaDesde = ref('')
const fechaHasta = ref('')

const obtenerMensajeError = (e, fallback = 'No se pudieron cargar las donaciones') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const normalizarDonacion = (d) => {
  return {
    idDonacion: d.idDonacion || d.id_donacion || d.id,
    cantidad: Number(d.cantidad || 0),
    mensaje: d.mensaje || '',
    fecha: d.fecha || d.createdAt || '',
    estado: d.estado || 'COMPLETADA',
    metodoPago: d.metodoPago || d.metodo_pago || 'DONACION_LOCAL',
    referenciaPago: d.referenciaPago || d.referencia_pago || '',
    idUsuario: d.idUsuario || d.id_usuario || null,
    nombreUsuario: d.nombreUsuario || d.nombre_usuario || d.nombreVisitante || d.nombre_visitante || 'Visitante',
    emailUsuario: d.emailUsuario || d.email_usuario || d.emailVisitante || d.email_visitante || '',
    nombreVisitante: d.nombreVisitante || d.nombre_visitante || '',
    emailVisitante: d.emailVisitante || d.email_visitante || '',
    tipoDonante: d.tipoDonante || d.tipo_donante || (d.idUsuario || d.id_usuario ? 'CLIENTE' : 'VISITANTE')
  }
}

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''

    const resp = await donacionService.admin()

    donaciones.value = Array.isArray(resp.data)
      ? resp.data.map(normalizarDonacion)
      : []
  } catch (e) {
    error.value = obtenerMensajeError(e)
    donaciones.value = []
  } finally {
    cargando.value = false
  }
}

onMounted(cargar)

const estados = computed(() => {
  const set = new Set()

  donaciones.value.forEach((d) => {
    if (d.estado) set.add(d.estado)
  })

  return Array.from(set).sort()
})

const donacionesFiltradas = computed(() => {
  const q = busqueda.value.trim().toLowerCase()
  const min = cantidadMin.value !== '' ? Number(cantidadMin.value) : null
  const max = cantidadMax.value !== '' ? Number(cantidadMax.value) : null
  const desde = fechaDesde.value ? new Date(fechaDesde.value) : null
  const hasta = fechaHasta.value ? new Date(fechaHasta.value + 'T23:59:59') : null

  return donaciones.value.filter((d) => {
    const fecha = d.fecha ? new Date(d.fecha) : null

    const texto = [
      d.idDonacion,
      d.nombreUsuario,
      d.emailUsuario,
      d.nombreVisitante,
      d.emailVisitante,
      d.tipoDonante,
      d.estado,
      d.metodoPago,
      d.referenciaPago,
      d.mensaje,
      d.idUsuario
    ]
      .join(' ')
      .toLowerCase()

    if (q && !texto.includes(q)) return false
    if (filtroTipo.value !== 'TODOS' && d.tipoDonante !== filtroTipo.value) return false
    if (filtroEstado.value !== 'TODOS' && d.estado !== filtroEstado.value) return false
    if (min !== null && d.cantidad < min) return false
    if (max !== null && d.cantidad > max) return false
    if (desde && fecha && fecha < desde) return false
    if (hasta && fecha && fecha > hasta) return false

    return true
  })
})

const totalRecaudado = computed(() => {
  return donacionesFiltradas.value.reduce((acc, d) => acc + Number(d.cantidad || 0), 0)
})

const totalClientes = computed(() => {
  return donacionesFiltradas.value.filter((d) => d.tipoDonante === 'CLIENTE').length
})

const totalVisitantes = computed(() => {
  return donacionesFiltradas.value.filter((d) => d.tipoDonante === 'VISITANTE').length
})

const donacionMedia = computed(() => {
  if (donacionesFiltradas.value.length === 0) return 0
  return totalRecaudado.value / donacionesFiltradas.value.length
})

const limpiarFiltros = () => {
  busqueda.value = ''
  filtroTipo.value = 'TODOS'
  filtroEstado.value = 'TODOS'
  cantidadMin.value = ''
  cantidadMax.value = ''
  fechaDesde.value = ''
  fechaHasta.value = ''
}

const formatearEuros = (valor) => {
  return Number(valor || 0).toLocaleString('es-ES', {
    style: 'currency',
    currency: 'EUR'
  })
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'

  try {
    return new Date(fecha).toLocaleString('es-ES')
  } catch {
    return 'Sin fecha'
  }
}

const copiar = async (texto) => {
  if (!texto) return

  try {
    await navigator.clipboard.writeText(String(texto))
    alert('Copiado al portapapeles')
  } catch {
    alert(String(texto))
  }
}
</script>

<template>
  <div class="gestion-donaciones-page">
    <div class="container py-4">
      <section class="admin-hero mb-4">
        <div>
          <span>Panel de administración</span>

          <h1>
            Gestión de donaciones
          </h1>

          <p>
            Consulta todas las donaciones de clientes y visitantes con filtros profesionales,
            datos de seguimiento y resumen económico.
          </p>
        </div>

        <button
          type="button"
          class="btn btn-light btn-lg fw-bold"
          @click="cargar"
        >
          Actualizar
        </button>
      </section>

      <div
        v-if="error"
        class="alert alert-danger shadow-sm"
      >
        {{ error }}
      </div>

      <div class="row g-3 mb-4">
        <div class="col-md-3">
          <div class="stat-card">
            <span>Total filtrado</span>
            <strong>{{ formatearEuros(totalRecaudado) }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <span>Donaciones</span>
            <strong>{{ donacionesFiltradas.length }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <span>Clientes</span>
            <strong>{{ totalClientes }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <span>Media</span>
            <strong>{{ formatearEuros(donacionMedia) }}</strong>
          </div>
        </div>
      </div>

      <section class="filters-card mb-4">
        <div class="row g-3">
          <div class="col-lg-4">
            <label class="form-label">Búsqueda admin</label>
            <input
              v-model="busqueda"
              type="text"
              class="form-control"
              placeholder="ID, email, nombre, referencia, mensaje..."
            />
          </div>

          <div class="col-md-4 col-lg-2">
            <label class="form-label">Tipo</label>
            <select
              v-model="filtroTipo"
              class="form-select"
            >
              <option value="TODOS">Todos</option>
              <option value="CLIENTE">Clientes</option>
              <option value="VISITANTE">Visitantes</option>
            </select>
          </div>

          <div class="col-md-4 col-lg-2">
            <label class="form-label">Estado</label>
            <select
              v-model="filtroEstado"
              class="form-select"
            >
              <option value="TODOS">Todos</option>
              <option
                v-for="estado in estados"
                :key="estado"
                :value="estado"
              >
                {{ estado }}
              </option>
            </select>
          </div>

          <div class="col-md-4 col-lg-2">
            <label class="form-label">Mínimo</label>
            <input
              v-model="cantidadMin"
              type="number"
              min="0"
              step="0.01"
              class="form-control"
            />
          </div>

          <div class="col-md-4 col-lg-2">
            <label class="form-label">Máximo</label>
            <input
              v-model="cantidadMax"
              type="number"
              min="0"
              step="0.01"
              class="form-control"
            />
          </div>

          <div class="col-md-4 col-lg-2">
            <label class="form-label">Desde</label>
            <input
              v-model="fechaDesde"
              type="date"
              class="form-control"
            />
          </div>

          <div class="col-md-4 col-lg-2">
            <label class="form-label">Hasta</label>
            <input
              v-model="fechaHasta"
              type="date"
              class="form-control"
            />
          </div>

          <div class="col-md-4 col-lg-2 d-flex align-items-end">
            <button
              type="button"
              class="btn btn-outline-secondary w-100"
              @click="limpiarFiltros"
            >
              Limpiar filtros
            </button>
          </div>
        </div>
      </section>

      <div
        v-if="cargando"
        class="alert alert-info"
      >
        Cargando donaciones...
      </div>

      <div
        v-else-if="donacionesFiltradas.length === 0"
        class="empty-card"
      >
        No hay donaciones que coincidan con los filtros.
      </div>

      <div
        v-else
        class="donaciones-grid"
      >
        <article
          v-for="d in donacionesFiltradas"
          :key="d.idDonacion"
          class="donacion-card"
        >
          <div class="donacion-head">
            <div>
              <span class="kicker">Donación #{{ d.idDonacion }}</span>
              <h2>{{ formatearEuros(d.cantidad) }}</h2>
            </div>

            <span
              class="tipo-pill"
              :class="d.tipoDonante === 'CLIENTE' ? 'cliente' : 'visitante'"
            >
              {{ d.tipoDonante }}
            </span>
          </div>

          <div class="info-list">
            <div>
              <span>Nombre</span>
              <strong>{{ d.nombreUsuario || 'Sin nombre' }}</strong>
            </div>

            <div>
              <span>Email</span>
              <strong>{{ d.emailUsuario || 'Sin email' }}</strong>
            </div>

            <div>
              <span>Fecha</span>
              <strong>{{ formatearFecha(d.fecha) }}</strong>
            </div>

            <div>
              <span>Estado</span>
              <strong>{{ d.estado }}</strong>
            </div>

            <div>
              <span>Método</span>
              <strong>{{ d.metodoPago }}</strong>
            </div>

            <div>
              <span>ID usuario</span>
              <strong>{{ d.idUsuario || 'Visitante' }}</strong>
            </div>
          </div>

          <div class="reference-box">
            <span>Referencia de pago</span>
            <button
              type="button"
              class="reference-btn"
              @click="copiar(d.referenciaPago)"
            >
              {{ d.referenciaPago || 'Sin referencia' }}
            </button>
          </div>

          <div
            v-if="d.mensaje"
            class="mensaje-box"
          >
            <span>Mensaje solidario</span>
            <p>{{ d.mensaje }}</p>
          </div>
        </article>
      </div>

      <div class="admin-note mt-4">
        <strong>Privacidad:</strong>
        esta pantalla es solo para administradores. En la parte pública solo se muestran donaciones destacadas anónimas.
      </div>
    </div>
  </div>
</template>

<style scoped>
.gestion-donaciones-page {
  min-height: 100vh;
  background: #f6f8f7;
}

.admin-hero {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 28px;
  padding: 34px;
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.admin-hero span {
  font-weight: 900;
  opacity: 0.9;
}

.admin-hero h1 {
  font-weight: 950;
  margin: 6px 0;
}

.admin-hero p {
  max-width: 760px;
  margin: 0;
  opacity: 0.95;
}

.stat-card,
.filters-card,
.empty-card,
.donacion-card {
  background: white;
  border-radius: 22px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.stat-card {
  padding: 22px;
  height: 100%;
}

.stat-card span {
  display: block;
  color: #667085;
  font-weight: 800;
  font-size: 0.88rem;
}

.stat-card strong {
  display: block;
  color: #198754;
  font-size: 1.7rem;
  font-weight: 950;
  margin-top: 4px;
}

.filters-card {
  padding: 22px;
}

.form-label {
  color: #344054;
  font-weight: 800;
}

.empty-card {
  padding: 34px;
  text-align: center;
  color: #667085;
}

.donaciones-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.donacion-card {
  padding: 22px;
  border: 1px solid #edf0f2;
}

.donacion-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  border-bottom: 1px solid #edf0f2;
  padding-bottom: 16px;
  margin-bottom: 16px;
}

.kicker {
  color: #667085;
  font-weight: 900;
  text-transform: uppercase;
  font-size: 0.76rem;
  letter-spacing: 0.04em;
}

.donacion-head h2 {
  color: #198754;
  font-weight: 950;
  margin: 4px 0 0;
}

.tipo-pill {
  height: fit-content;
  border-radius: 999px;
  padding: 7px 12px;
  font-weight: 900;
  font-size: 0.78rem;
}

.tipo-pill.cliente {
  color: #166534;
  background: #dcfce7;
}

.tipo-pill.visitante {
  color: #7c2d12;
  background: #ffedd5;
}

.info-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.info-list div,
.reference-box,
.mensaje-box {
  background: #f8faf9;
  border: 1px solid #edf0f2;
  border-radius: 14px;
  padding: 12px;
}

.info-list span,
.reference-box span,
.mensaje-box span {
  display: block;
  color: #667085;
  font-weight: 800;
  font-size: 0.82rem;
  margin-bottom: 4px;
}

.info-list strong {
  color: #111827;
  word-break: break-word;
}

.reference-box,
.mensaje-box {
  margin-top: 12px;
}

.reference-btn {
  background: transparent;
  border: 0;
  color: #198754;
  font-weight: 900;
  padding: 0;
  word-break: break-word;
  text-align: left;
}

.mensaje-box p {
  margin: 0;
  color: #344054;
  white-space: pre-wrap;
}

.admin-note {
  background: #eaf7ef;
  border-left: 5px solid #198754;
  color: #1f5132;
  border-radius: 16px;
  padding: 16px;
}

@media (max-width: 992px) {
  .admin-hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .donaciones-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 576px) {
  .info-list {
    grid-template-columns: 1fr;
  }
}
</style>
