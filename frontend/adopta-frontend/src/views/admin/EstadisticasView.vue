<script setup>
import { computed, onMounted, ref } from 'vue'
import estadisticasService from '@/services/estadisticasService'

const cargando = ref(true)
const error = ref('')
const data = ref({
  resumen: {},
  solicitudesPorEstado: [],
  animalesPorEstado: [],
  donacionesPorMes: [],
  pedidosPorMes: [],
  productosBajoStock: [],
  ultimasSolicitudes: [],
  ultimasDonaciones: [],
  usuariosPorRol: [],
  resumenComunidad: {},
  resumenCitas: {},
  citasPorEstado: [],
  ultimasCitas: [],
  resumenOpiniones: {},
  comentariosRecientes: []
})

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''

    const resp = await estadisticasService.dashboard()

    data.value = {
      resumen: resp.data?.resumen || {},
      solicitudesPorEstado: resp.data?.solicitudesPorEstado || [],
      animalesPorEstado: resp.data?.animalesPorEstado || [],
      donacionesPorMes: resp.data?.donacionesPorMes || [],
      pedidosPorMes: resp.data?.pedidosPorMes || [],
      productosBajoStock: resp.data?.productosBajoStock || [],
      ultimasSolicitudes: resp.data?.ultimasSolicitudes || [],
      ultimasDonaciones: resp.data?.ultimasDonaciones || [],
      usuariosPorRol: resp.data?.usuariosPorRol || [],
      resumenComunidad: resp.data?.resumenComunidad || {},
      resumenCitas: resp.data?.resumenCitas || {},
      citasPorEstado: resp.data?.citasPorEstado || [],
      ultimasCitas: resp.data?.ultimasCitas || [],
      resumenOpiniones: resp.data?.resumenOpiniones || {},
      comentariosRecientes: resp.data?.comentariosRecientes || []
    }

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value = 'No se pudieron cargar las estadísticas.'
  } finally {
    cargando.value = false
  }
}

const euros = (value) => {
  return Number(value || 0).toLocaleString('es-ES', {
    style: 'currency',
    currency: 'EUR'
  })
}

const numero = (value) => {
  return Number(value || 0).toLocaleString('es-ES')
}

const fecha = (value) => {
  if (!value) return 'Sin fecha'

  return new Date(value).toLocaleString('es-ES')
}

const maxSolicitudes = computed(() => {
  return Math.max(
    1,
    ...data.value.solicitudesPorEstado.map((i) => Number(i.total || 0))
  )
})

const maxAnimales = computed(() => {
  return Math.max(
    1,
    ...data.value.animalesPorEstado.map((i) => Number(i.total || 0))
  )
})

const maxDonacionesImporte = computed(() => {
  return Math.max(
    1,
    ...data.value.donacionesPorMes.map((i) => Number(i.importe || 0))
  )
})

const maxPedidosImporte = computed(() => {
  return Math.max(
    1,
    ...data.value.pedidosPorMes.map((i) => Number(i.importe || 0))
  )
})

const maxUsuariosRol = computed(() => {
  return Math.max(
    1,
    ...data.value.usuariosPorRol.map((i) => Number(i.total || 0))
  )
})

const maxCitasEstado = computed(() => {
  return Math.max(
    1,
    ...data.value.citasPorEstado.map((i) => Number(i.total || 0))
  )
})

const porcentaje = (value, max) => {
  return Math.max(4, (Number(value || 0) / Number(max || 1)) * 100)
}

const estadoClase = (estado) => {
  const e = String(estado || '').toUpperCase()

  if (e.includes('APROB')) return 'badge bg-success'
  if (e.includes('RECHAZ')) return 'badge bg-danger'
  if (e.includes('REVISION')) return 'badge bg-warning text-dark'
  if (e.includes('FINAL')) return 'badge bg-primary'
  if (e.includes('PROCESO')) return 'badge bg-info text-dark'

  return 'badge bg-secondary'
}

const stockClase = (stock) => {
  const s = Number(stock || 0)

  if (s <= 0) return 'stock-danger'
  if (s <= 2) return 'stock-warning'

  return 'stock-ok'
}

onMounted(cargar)
</script>

<template>
  <div class="container py-5">

    <div class="estadisticas-header mb-4">
      <div>
        <h1 class="fw-bold mb-1">
          Estadísticas
        </h1>

        <p class="mb-0">
          Panel avanzado con datos reales del sistema, actividad reciente y métricas clave.
        </p>
      </div>

      <button
        class="btn btn-light btn-actualizar"
        @click="cargar"
      >
        <i class="bi bi-arrow-clockwise"></i>
        Actualizar
      </button>
    </div>

    <div v-if="cargando" class="text-center my-5">
      <div class="spinner-border text-success"></div>
      <p class="mt-2 text-muted">
        Cargando estadísticas reales...
      </p>
    </div>

    <div v-else-if="error" class="alert alert-danger">
      {{ error }}
    </div>

    <template v-else>

      <!-- KPIS -->

      <div class="grid-kpis mb-4">

        <div
          class="kpi-card"
          title="Total de usuarios registrados en la plataforma"
        >
          <div class="kpi-icon bg-verde">
            <i class="bi bi-people-fill"></i>
          </div>
          <div>
            <span>Usuarios</span>
            <strong>{{ numero(data.resumen.usuarios) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Total de animales registrados"
        >
          <div class="kpi-icon bg-azul">
            <i class="bi bi-heart-fill"></i>
          </div>
          <div>
            <span>Animales</span>
            <strong>{{ numero(data.resumen.animales) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Animales actualmente disponibles para adopción"
        >
          <div class="kpi-icon bg-cian">
            <i class="bi bi-house-heart-fill"></i>
          </div>
          <div>
            <span>Disponibles</span>
            <strong>{{ numero(data.resumen.animalesDisponibles) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Total de solicitudes de adopción recibidas"
        >
          <div class="kpi-icon bg-morado">
            <i class="bi bi-clipboard-heart"></i>
          </div>
          <div>
            <span>Solicitudes</span>
            <strong>{{ numero(data.resumen.solicitudes) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Solicitudes pendientes de revisión por el administrador"
        >
          <div class="kpi-icon bg-amarillo">
            <i class="bi bi-hourglass-split"></i>
          </div>
          <div>
            <span>En revisión</span>
            <strong>{{ numero(data.resumen.solicitudesRevision) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Importe total recibido en donaciones"
        >
          <div class="kpi-icon bg-rojo">
            <i class="bi bi-cash-heart"></i>
          </div>
          <div>
            <span>Total donado</span>
            <strong>{{ euros(data.resumen.totalDonado) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Importe total generado por pedidos de tienda"
        >
          <div class="kpi-icon bg-negro">
            <i class="bi bi-bag-check-fill"></i>
          </div>
          <div>
            <span>Ventas tienda</span>
            <strong>{{ euros(data.resumen.totalPedidos) }}</strong>
          </div>
        </div>

        <div
          class="kpi-card"
          title="Productos con stock igual o inferior a 5 unidades"
        >
          <div class="kpi-icon bg-naranja">
            <i class="bi bi-exclamation-triangle-fill"></i>
          </div>
          <div>
            <span>Bajo stock</span>
            <strong>{{ numero(data.resumen.productosBajoStock) }}</strong>
          </div>
        </div>

      </div>

      <!-- GRÁFICOS -->

      <div class="row g-4 mb-4">

        <div class="col-lg-6">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Solicitudes por estado</h3>
                <p>Pasa el ratón por cada barra para ver detalles.</p>
              </div>
              <i class="bi bi-bar-chart-fill"></i>
            </div>

            <div
              v-if="data.solicitudesPorEstado.length === 0"
              class="empty"
            >
              Sin datos de solicitudes.
            </div>

            <div v-else class="bar-list">
              <div
                v-for="item in data.solicitudesPorEstado"
                :key="item.label"
                class="bar-row"
                :title="`${item.label}: ${item.total} solicitudes`"
              >
                <div class="bar-label">
                  {{ item.label }}
                </div>

                <div class="bar-track">
                  <div
                    class="bar-fill verde"
                    :style="{ width: porcentaje(item.total, maxSolicitudes) + '%' }"
                  ></div>
                </div>

                <strong>{{ item.total }}</strong>
              </div>
            </div>
          </div>
        </div>

        <div class="col-lg-6">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Animales por estado</h3>
                <p>Distribución actual del catálogo.</p>
              </div>
              <i class="bi bi-pie-chart-fill"></i>
            </div>

            <div
              v-if="data.animalesPorEstado.length === 0"
              class="empty"
            >
              Sin datos de animales.
            </div>

            <div v-else class="bar-list">
              <div
                v-for="item in data.animalesPorEstado"
                :key="item.label"
                class="bar-row"
                :title="`${item.label}: ${item.total} animales`"
              >
                <div class="bar-label">
                  {{ item.label || 'Sin estado' }}
                </div>

                <div class="bar-track">
                  <div
                    class="bar-fill azul"
                    :style="{ width: porcentaje(item.total, maxAnimales) + '%' }"
                  ></div>
                </div>

                <strong>{{ item.total }}</strong>
              </div>
            </div>
          </div>
        </div>

      </div>

      <div class="row g-4 mb-4">

        <div class="col-lg-6">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Donaciones últimos meses</h3>
                <p>Importe mensual recaudado.</p>
              </div>
              <i class="bi bi-cash-stack"></i>
            </div>

            <div
              v-if="data.donacionesPorMes.length === 0"
              class="empty"
            >
              Sin donaciones recientes.
            </div>

            <div v-else class="vertical-chart">
              <div
                v-for="item in data.donacionesPorMes"
                :key="item.label"
                class="vertical-item"
                :title="`${item.label}: ${euros(item.importe)} en ${item.totalDonaciones} donaciones`"
              >
                <div class="vertical-value">
                  {{ euros(item.importe) }}
                </div>

                <div class="vertical-bar-wrap">
                  <div
                    class="vertical-bar verde"
                    :style="{ height: porcentaje(item.importe, maxDonacionesImporte) + '%' }"
                  ></div>
                </div>

                <div class="vertical-label">
                  {{ item.label }}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="col-lg-6">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Pedidos últimos meses</h3>
                <p>Ventas mensuales de la tienda solidaria.</p>
              </div>
              <i class="bi bi-cart-check-fill"></i>
            </div>

            <div
              v-if="data.pedidosPorMes.length === 0"
              class="empty"
            >
              Sin pedidos recientes.
            </div>

            <div v-else class="vertical-chart">
              <div
                v-for="item in data.pedidosPorMes"
                :key="item.label"
                class="vertical-item"
                :title="`${item.label}: ${euros(item.importe)} en ${item.totalPedidos} pedidos`"
              >
                <div class="vertical-value">
                  {{ euros(item.importe) }}
                </div>

                <div class="vertical-bar-wrap">
                  <div
                    class="vertical-bar azul"
                    :style="{ height: porcentaje(item.importe, maxPedidosImporte) + '%' }"
                  ></div>
                </div>

                <div class="vertical-label">
                  {{ item.label }}
                </div>
              </div>
            </div>
          </div>
        </div>

      </div>


      <!-- NUEVAS ESTADÍSTICAS IMPRESCINDIBLES -->

      <div class="row g-4 mb-4">
        <div class="col-lg-4">
          <div class="panel-card stats-section-card">
            <div class="panel-title">
              <div>
                <h3>Usuarios por rol</h3>
                <p>Clientes, administradores y especialistas.</p>
              </div>
              <i class="bi bi-person-badge-fill"></i>
            </div>

            <div v-if="data.usuariosPorRol.length === 0" class="empty">
              Sin datos por rol.
            </div>

            <div v-else class="bar-list compacta">
              <div v-for="item in data.usuariosPorRol" :key="item.label" class="bar-row">
                <div class="bar-label">{{ item.label }}</div>
                <div class="bar-track">
                  <div class="bar-fill verde" :style="{ width: porcentaje(item.total, maxUsuariosRol) + '%' }"></div>
                </div>
                <strong>{{ item.total }}</strong>
              </div>
            </div>
          </div>
        </div>

        <div class="col-lg-4">
          <div class="panel-card stats-section-card">
            <div class="panel-title">
              <div>
                <h3>Comunidad</h3>
                <p>Actividad visible y moderación.</p>
              </div>
              <i class="bi bi-chat-heart-fill"></i>
            </div>

            <div class="mini-metrics">
              <div><span>General</span><strong>{{ numero(data.resumenComunidad.mensajesGenerales) }}</strong></div>
              <div><span>Privados</span><strong>{{ numero(data.resumenComunidad.mensajesPrivados) }}</strong></div>
              <div><span>Soporte</span><strong>{{ numero(data.resumenComunidad.mensajesSoporte) }}</strong></div>
              <div><span>Reportados</span><strong>{{ numero(data.resumenComunidad.reportados) }}</strong></div>
              <div><span>Editados</span><strong>{{ numero(data.resumenComunidad.editados) }}</strong></div>
              <div><span>Visitantes activos</span><strong>{{ numero(data.resumenComunidad.visitantesActivos) }}</strong></div>
            </div>
          </div>
        </div>

        <div class="col-lg-4">
          <div class="panel-card stats-section-card">
            <div class="panel-title">
              <div>
                <h3>Citas profesionales</h3>
                <p>Especialistas, bloqueos y reservas.</p>
              </div>
              <i class="bi bi-calendar2-heart-fill"></i>
            </div>

            <div class="mini-metrics">
              <div><span>Especialistas activos</span><strong>{{ numero(data.resumenCitas.especialistasActivos) }}</strong></div>
              <div><span>Visibles</span><strong>{{ numero(data.resumenCitas.especialistasVisibles) }}</strong></div>
              <div><span>Bloqueos activos</span><strong>{{ numero(data.resumenCitas.bloqueosActivos) }}</strong></div>
              <div><span>Programadas</span><strong>{{ numero(data.resumenCitas.citasProgramadas) }}</strong></div>
              <div><span>Canceladas 24h</span><strong>{{ numero(data.resumenCitas.citasCanceladas24h) }}</strong></div>
            </div>
          </div>
        </div>
      </div>

      <div class="row g-4 mb-4">
        <div class="col-lg-5">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Citas por estado</h3>
                <p>Distribución de solicitudes profesionales.</p>
              </div>
              <i class="bi bi-activity"></i>
            </div>

            <div v-if="data.citasPorEstado.length === 0" class="empty">
              Sin citas profesionales registradas.
            </div>

            <div v-else class="bar-list compacta">
              <div v-for="item in data.citasPorEstado" :key="item.label" class="bar-row">
                <div class="bar-label">{{ item.label || 'Sin estado' }}</div>
                <div class="bar-track">
                  <div class="bar-fill azul" :style="{ width: porcentaje(item.total, maxCitasEstado) + '%' }"></div>
                </div>
                <strong>{{ item.total }}</strong>
              </div>
            </div>
          </div>
        </div>

        <div class="col-lg-7">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Últimas citas profesionales</h3>
                <p>Reservas, cambios y cancelaciones recientes.</p>
              </div>
              <i class="bi bi-clock-fill"></i>
            </div>

            <div class="table-responsive tabla-scroll">
              <table class="table align-middle table-hover">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Cliente</th>
                    <th>Especialista</th>
                    <th>Estado</th>
                    <th>Fecha</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="c in data.ultimasCitas" :key="c.idCita" :title="c.motivoCancelacion || c.motivo || 'Cita profesional'">
                    <td>#{{ c.idCita }}</td>
                    <td><strong>{{ c.cliente }}</strong><div class="small text-muted">{{ c.mascota || c.email }}</div></td>
                    <td>{{ c.especialista }}</td>
                    <td><span :class="estadoClase(c.estado)">{{ c.estado }}</span></td>
                    <td>{{ fecha(c.fecha) }}</td>
                  </tr>
                  <tr v-if="data.ultimasCitas.length === 0">
                    <td colspan="5" class="text-center text-muted">No hay citas recientes.</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>

      <div class="row g-4 mb-4">
        <div class="col-lg-4">
          <div class="panel-card stats-section-card">
            <div class="panel-title">
              <div>
                <h3>Opiniones tienda</h3>
                <p>Comentarios, respuestas y valoración media.</p>
              </div>
              <i class="bi bi-star-half"></i>
            </div>

            <div class="mini-metrics">
              <div><span>Comentarios</span><strong>{{ numero(data.resumenOpiniones.comentarios) }}</strong></div>
              <div><span>Respuestas admin</span><strong>{{ numero(data.resumenOpiniones.respuestasAdmin) }}</strong></div>
              <div><span>Reacciones</span><strong>{{ numero(data.resumenOpiniones.reacciones) }}</strong></div>
              <div><span>Valoraciones</span><strong>{{ numero(data.resumenOpiniones.valoraciones) }}</strong></div>
              <div><span>Media estrellas</span><strong>{{ Number(data.resumenOpiniones.mediaEstrellas || 0).toFixed(1) }} ★</strong></div>
            </div>
          </div>
        </div>

        <div class="col-lg-8">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Comentarios recientes de productos</h3>
                <p>Últimas opiniones publicadas y respuestas admin.</p>
              </div>
              <i class="bi bi-chat-square-quote-fill"></i>
            </div>

            <div class="comentarios-recientes">
              <article v-for="comentario in data.comentariosRecientes" :key="comentario.idComentario" class="comentario-stat-card">
                <div>
                  <strong>{{ comentario.producto }}</strong>
                  <span>{{ fecha(comentario.fecha) }}</span>
                </div>
                <p><b>{{ comentario.autor }}:</b> {{ comentario.comentario }}</p>
                <small v-if="comentario.respuestaAdmin">Respuesta admin: {{ comentario.respuestaAdmin }}</small>
              </article>
              <div v-if="data.comentariosRecientes.length === 0" class="empty">
                Sin comentarios recientes.
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- TABLAS -->

      <div class="row g-4">

        <div class="col-lg-4">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Stock crítico</h3>
                <p>Productos con pocas unidades.</p>
              </div>
              <i class="bi bi-box-seam"></i>
            </div>

            <div
              v-if="data.productosBajoStock.length === 0"
              class="empty"
            >
              No hay productos con bajo stock.
            </div>

            <div v-else class="stock-list">
              <div
                v-for="p in data.productosBajoStock"
                :key="p.idProducto"
                class="stock-item"
                :title="`${p.nombre}: quedan ${p.stock} unidades. Precio: ${euros(p.precio)}`"
              >
                <div>
                  <strong>{{ p.nombre }}</strong>
                  <small>{{ euros(p.precio) }}</small>
                </div>

                <span :class="stockClase(p.stock)">
                  {{ p.stock }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <div class="col-lg-8">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Últimas solicitudes</h3>
                <p>Actividad reciente de adopciones.</p>
              </div>
              <i class="bi bi-clock-history"></i>
            </div>

            <div class="table-responsive">
              <table class="table align-middle table-hover">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Usuario</th>
                    <th>Animal</th>
                    <th>Estado</th>
                    <th>Fecha</th>
                  </tr>
                </thead>

                <tbody>
                  <tr
                    v-for="s in data.ultimasSolicitudes"
                    :key="s.idSolicitud"
                    :title="`${s.usuario} (${s.email}) solicitó adoptar a ${s.animal}`"
                  >
                    <td>#{{ s.idSolicitud }}</td>
                    <td>
                      <strong>{{ s.usuario }}</strong>
                      <div class="small text-muted">{{ s.email }}</div>
                    </td>
                    <td>{{ s.animal }}</td>
                    <td>
                      <span :class="estadoClase(s.estado)">
                        {{ s.estado }}
                      </span>
                    </td>
                    <td>{{ fecha(s.fecha) }}</td>
                  </tr>

                  <tr v-if="data.ultimasSolicitudes.length === 0">
                    <td colspan="5" class="text-center text-muted">
                      No hay solicitudes recientes.
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

      </div>

      <div class="row g-4 mt-1">

        <div class="col-12">
          <div class="panel-card">
            <div class="panel-title">
              <div>
                <h3>Últimas donaciones</h3>
                <p>Seguimiento reciente de aportaciones solidarias.</p>
              </div>
              <i class="bi bi-heart-pulse-fill"></i>
            </div>

            <div class="table-responsive">
              <table class="table align-middle table-hover">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Usuario</th>
                    <th>Cantidad</th>
                    <th>Método</th>
                    <th>Estado</th>
                    <th>Fecha</th>
                  </tr>
                </thead>

                <tbody>
                  <tr
                    v-for="d in data.ultimasDonaciones"
                    :key="d.idDonacion"
                    :title="`${d.usuario} donó ${euros(d.cantidad)} mediante ${d.metodoPago || 'método no especificado'}`"
                  >
                    <td>#{{ d.idDonacion }}</td>
                    <td>
                      <strong>{{ d.usuario }}</strong>
                      <div class="small text-muted">{{ d.email }}</div>
                    </td>
                    <td class="fw-bold text-success">
                      {{ euros(d.cantidad) }}
                    </td>
                    <td>{{ d.metodoPago || 'No especificado' }}</td>
                    <td>
                      <span class="badge bg-success">
                        {{ d.estado || 'COMPLETADA' }}
                      </span>
                    </td>
                    <td>{{ fecha(d.fecha) }}</td>
                  </tr>

                  <tr v-if="data.ultimasDonaciones.length === 0">
                    <td colspan="6" class="text-center text-muted">
                      No hay donaciones recientes.
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>

      </div>

    </template>

  </div>
</template>

<style scoped>
.estadisticas-header {
  background: linear-gradient(135deg, #198754, #43b581);
  color: white;
  border-radius: 22px;
  padding: 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
}

.estadisticas-header h1 {
  font-size: 2.2rem;
}

.btn-actualizar {
  border-radius: 999px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.grid-kpis {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.kpi-card {
  background: white;
  border-radius: 20px;
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 16px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.08);
  border: 1px solid #eef2f7;
  transition: 0.2s ease;
  cursor: help;
}

.kpi-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.13);
}

.kpi-icon {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 1.45rem;
}

.kpi-card span {
  display: block;
  color: #64748b;
  font-size: 0.88rem;
  font-weight: 700;
}

.kpi-card strong {
  display: block;
  color: #0f172a;
  font-size: 1.45rem;
  line-height: 1.2;
}

.bg-verde {
  background: #198754;
}

.bg-azul {
  background: #2563eb;
}

.bg-cian {
  background: #0891b2;
}

.bg-morado {
  background: #7c3aed;
}

.bg-amarillo {
  background: #f59e0b;
}

.bg-rojo {
  background: #dc2626;
}

.bg-negro {
  background: #111827;
}

.bg-naranja {
  background: #ea580c;
}

.panel-card {
  background: white;
  border-radius: 22px;
  padding: 24px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.08);
  border: 1px solid #eef2f7;
  height: 100%;
}

.panel-title {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  margin-bottom: 20px;
}

.panel-title h3 {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 900;
  color: #0f172a;
}

.panel-title p {
  margin: 4px 0 0;
  color: #64748b;
  font-size: 0.9rem;
}

.panel-title i {
  font-size: 1.6rem;
  color: #198754;
}

.empty {
  padding: 24px;
  background: #f8fafc;
  border-radius: 16px;
  color: #64748b;
  text-align: center;
}

.bar-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.bar-row {
  display: grid;
  grid-template-columns: 130px 1fr 45px;
  gap: 12px;
  align-items: center;
  cursor: help;
}

.bar-label {
  font-weight: 700;
  color: #334155;
  font-size: 0.9rem;
  overflow: hidden;
  text-overflow: ellipsis;
}

.bar-track {
  height: 13px;
  border-radius: 999px;
  background: #e2e8f0;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.4s ease;
}

.bar-fill.verde {
  background: linear-gradient(90deg, #198754, #4ade80);
}

.bar-fill.azul {
  background: linear-gradient(90deg, #2563eb, #38bdf8);
}

.vertical-chart {
  height: 270px;
  display: flex;
  align-items: end;
  gap: 14px;
  padding-top: 20px;
}

.vertical-item {
  flex: 1;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: help;
  min-width: 0;
}

.vertical-value {
  font-size: 0.78rem;
  font-weight: 800;
  color: #334155;
  margin-bottom: 8px;
  text-align: center;
  min-height: 34px;
}

.vertical-bar-wrap {
  flex: 1;
  width: 100%;
  max-width: 42px;
  background: #e2e8f0;
  border-radius: 999px 999px 8px 8px;
  display: flex;
  align-items: end;
  overflow: hidden;
}

.vertical-bar {
  width: 100%;
  min-height: 6px;
  border-radius: 999px 999px 8px 8px;
  transition: height 0.4s ease;
}

.vertical-bar.verde {
  background: linear-gradient(180deg, #4ade80, #198754);
}

.vertical-bar.azul {
  background: linear-gradient(180deg, #38bdf8, #2563eb);
}

.vertical-label {
  margin-top: 8px;
  font-size: 0.78rem;
  color: #64748b;
  font-weight: 700;
  text-align: center;
}

.stock-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.stock-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #f8fafc;
  padding: 13px;
  border-radius: 15px;
  cursor: help;
  transition: 0.2s ease;
}

.stock-item:hover {
  background: #eefcf3;
  transform: translateX(3px);
}

.stock-item strong {
  display: block;
  color: #0f172a;
}

.stock-item small {
  display: block;
  color: #64748b;
}

.stock-ok,
.stock-warning,
.stock-danger {
  min-width: 36px;
  height: 36px;
  border-radius: 999px;
  display: flex;
  justify-content: center;
  align-items: center;
  font-weight: 900;
}

.stock-ok {
  background: #dcfce7;
  color: #15803d;
}

.stock-warning {
  background: #fef3c7;
  color: #b45309;
}

.stock-danger {
  background: #fee2e2;
  color: #b91c1c;
}

.table {
  margin-bottom: 0;
}

.table thead th {
  color: #64748b;
  font-size: 0.85rem;
  text-transform: uppercase;
}

.table tbody tr {
  cursor: help;
}

.table tbody tr:hover {
  background: #f8fafc;
}


.stats-section-card {
  min-height: 100%;
}

.mini-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.mini-metrics > div {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 14px;
}

.mini-metrics span {
  display: block;
  color: #64748b;
  font-size: 0.78rem;
  font-weight: 800;
  text-transform: uppercase;
}

.mini-metrics strong {
  display: block;
  color: #0f172a;
  font-size: 1.25rem;
  margin-top: 4px;
}

.bar-list.compacta .bar-row {
  grid-template-columns: 120px 1fr 42px;
}

.tabla-scroll {
  max-height: 360px;
  overflow: auto;
}

.comentarios-recientes {
  display: grid;
  gap: 12px;
  max-height: 390px;
  overflow: auto;
  padding-right: 4px;
}

.comentario-stat-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 14px;
}

.comentario-stat-card > div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: #0f172a;
}

.comentario-stat-card > div span {
  color: #64748b;
  font-size: 0.82rem;
  white-space: nowrap;
}

.comentario-stat-card p {
  margin: 8px 0 0;
  color: #334155;
}

.comentario-stat-card small {
  display: block;
  margin-top: 8px;
  color: #198754;
  font-weight: 700;
}

@media (max-width: 1200px) {
  .grid-kpis {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .estadisticas-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .grid-kpis {
    grid-template-columns: 1fr;
  }

  .bar-row {
    grid-template-columns: 100px 1fr 35px;
  }

  .vertical-chart {
    overflow-x: auto;
  }

  .vertical-item {
    min-width: 70px;
  }
}
</style>
