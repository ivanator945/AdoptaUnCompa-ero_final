<script setup>
import { ref, onMounted, computed } from 'vue'
import { solicitudService } from '@/services/solicitudService'

const solicitudes = ref([])
const cargando = ref(false)
const error = ref('')
const subiendoPdf = ref(null)
const cuestionarioModal = ref(null)
const respuestasCuestionario = ref({})
const enviandoCuestionario = ref(false)
const errorCuestionario = ref('')
const mostrarHistorial = ref(false)

const ESTADOS_HISTORIAL = ['FINAL', 'RECHAZ', 'CANCEL']
const MS_24H = 24 * 60 * 60 * 1000

const cargarSolicitudes = async () => {
  try {
    cargando.value = true
    error.value = ''

    const response = await solicitudService.listarMisSolicitudes()

    solicitudes.value = Array.isArray(response.data)
      ? response.data
      : []

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value = 'No se pudieron cargar tus solicitudes'
  } finally {
    cargando.value = false
  }
}

const descargarPdf = async (idSolicitud) => {
  try {
    const response = await solicitudService.descargarPdf(idSolicitud)

    const blob = new Blob([response.data], {
      type: 'application/pdf'
    })

    const url = window.URL.createObjectURL(blob)

    const a = document.createElement('a')
    a.href = url
    a.download = `solicitud_${idSolicitud}.pdf`
    document.body.appendChild(a)
    a.click()
    a.remove()

    window.URL.revokeObjectURL(url)

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    alert('No se pudo descargar el PDF de la solicitud')
  }
}


const descargarPdfFirmado = async (idSolicitud) => {
  try {
    const response = await solicitudService.descargarPdfFirmado(idSolicitud)
    const blob = new Blob([response.data], { type: 'application/pdf' })
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `solicitud_${idSolicitud}_firmada.pdf`
    document.body.appendChild(a)
    a.click()
    a.remove()
    window.URL.revokeObjectURL(url)
  } catch (e) {
    alert(e.response?.data?.mensaje || 'No se pudo descargar el PDF firmado')
  }
}

const subirPdfFirmado = async (idSolicitud, event) => {
  const archivo = event.target.files?.[0]

  if (!archivo) {
    return
  }

  if (archivo.type !== 'application/pdf' && !archivo.name.toLowerCase().endsWith('.pdf')) {
    alert('Solo puedes subir archivos PDF')
    event.target.value = ''
    return
  }

  if (!confirm('¿Quieres subir este PDF firmado?')) {
    event.target.value = ''
    return
  }

  try {
    subiendoPdf.value = idSolicitud

    await solicitudService.subirPdfFirmado(
      idSolicitud,
      archivo
    )

    alert('PDF firmado subido correctamente')

    event.target.value = ''

    await cargarSolicitudes()

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    alert(
      e.response?.data?.mensaje ||
      'No se pudo subir el PDF firmado'
    )

  } finally {
    subiendoPdf.value = null
  }
}

const cancelarSolicitud = async (idSolicitud) => {
  if (!confirm('¿Seguro que quieres cancelar esta solicitud?')) {
    return
  }

  try {
    await solicitudService.cancelar(idSolicitud)
    await cargarSolicitudes()

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    const mensaje =
      e.response?.data?.mensaje ||
      'No se pudo cancelar la solicitud'

    alert(mensaje)
  }
}

const formatearFecha = (fecha) => {
  if (!fecha) {
    return 'Sin fecha'
  }

  return new Date(fecha).toLocaleString('es-ES')
}

const estadoSolicitud = (solicitud) => solicitud.estado || solicitud.nombreEstado || solicitud.estadoSolicitud || 'En revisión'


const esEstadoHistorial = (solicitud) => {
  const estado = String(estadoSolicitud(solicitud) || '').toUpperCase()
  return ESTADOS_HISTORIAL.some((clave) => estado.includes(clave))
}

const fechaReferenciaHistorial = (solicitud) => {
  return solicitud.fechaUltimoCambio || solicitud.fecha_ultimo_cambio || solicitud.fechaSubidaPdfFirmado || solicitud.fechaEnvioPdf || solicitud.fechaRespuestaCuestionario || solicitud.fechaSolicitud || solicitud.fecha || null
}

const pasoMasDe24Horas = (solicitud) => {
  const fecha = fechaReferenciaHistorial(solicitud)
  if (!fecha) return false
  const time = new Date(fecha).getTime()
  if (Number.isNaN(time)) return false
  return Date.now() - time > MS_24H
}

const solicitudesPrincipales = computed(() => solicitudes.value.filter((solicitud) => {
  if (!esEstadoHistorial(solicitud)) return true
  return !pasoMasDe24Horas(solicitud)
}))

const solicitudesHistorial = computed(() => solicitudes.value.filter((solicitud) => esEstadoHistorial(solicitud)))

const estadoClase = (estado) => {
  const texto = String(estado || '').toLowerCase()

  if (texto.includes('aprob')) {
    return 'bg-success'
  }

  if (texto.includes('rechaz')) {
    return 'bg-danger'
  }

  if (texto.includes('cancel')) {
    return 'bg-secondary'
  }

  if (texto.includes('final')) {
    return 'bg-primary'
  }

  if (texto.includes('proceso')) {
    return 'bg-info text-dark'
  }

  return 'bg-warning text-dark'
}

const contarPalabras = (valor) => String(valor || '').trim().split(/\s+/).filter(Boolean).length

const cuestionarioHabilitado = (solicitud) => solicitud.cuestionarioHabilitado === true
const cuestionarioCompletado = (solicitud) => solicitud.cuestionarioCompletado === true

const estadoAceptado = (solicitud) => {
  const estado = String(solicitud.estado || solicitud.nombreEstado || '').toLowerCase()
  return estado.includes('aprob') || estado.includes('acept')
}

const puedeSubirFirmado = (solicitud) => {
  return estadoAceptado(solicitud) && (!cuestionarioHabilitado(solicitud) || cuestionarioCompletado(solicitud))
}

const motivoPdfBloqueado = (solicitud) => {
  if (!estadoAceptado(solicitud)) {
    return 'El PDF firmado se desbloquea cuando el admin acepte la solicitud.'
  }
  if (cuestionarioHabilitado(solicitud) && !cuestionarioCompletado(solicitud)) {
    return 'Completa primero el cuestionario de adopción.'
  }
  return ''
}

const abrirCuestionario = async (solicitud) => {
  try {
    errorCuestionario.value = ''
    const resp = await solicitudService.obtenerCuestionario(solicitud.idSolicitud)
    const data = resp.data || {}
    cuestionarioModal.value = { solicitud, ...data }
    respuestasCuestionario.value = {}
    for (const p of data.preguntas || []) {
      respuestasCuestionario.value[p.id] = data.respuestas?.[p.id] || ''
    }
  } catch (e) {
    alert(e.response?.data?.mensaje || 'No se pudo abrir el cuestionario')
  }
}

const cerrarCuestionario = () => {
  if (enviandoCuestionario.value) return
  cuestionarioModal.value = null
  respuestasCuestionario.value = {}
  errorCuestionario.value = ''
}

const terminarCuestionario = async () => {
  if (!cuestionarioModal.value?.idSolicitud) return
  const preguntas = cuestionarioModal.value.preguntas || []
  for (const p of preguntas) {
    if (contarPalabras(respuestasCuestionario.value[p.id]) < 8) {
      errorCuestionario.value = 'Cada respuesta debe tener mínimo 8 palabras antes de enviar.'
      return
    }
  }
  try {
    enviandoCuestionario.value = true
    errorCuestionario.value = ''
    await solicitudService.responderCuestionario(cuestionarioModal.value.idSolicitud, respuestasCuestionario.value)
    cuestionarioModal.value = null
    respuestasCuestionario.value = {}
    errorCuestionario.value = ''
    await cargarSolicitudes()
    alert('Cuestionario enviado correctamente. La solicitud sigue en revisión hasta que el administrador la apruebe manualmente.')
  } catch (e) {
    errorCuestionario.value = e.response?.data?.mensaje || 'No se pudo enviar el cuestionario.'
  } finally {
    enviandoCuestionario.value = false
  }
}

onMounted(cargarSolicitudes)
</script>

<template>
  <div class="container py-5">

    <div class="header-page mb-4">
      <div>
        <h1 class="fw-bold text-success mb-1">
          Mis Solicitudes
        </h1>

        <p class="text-muted mb-0">
          Consulta tus solicitudes, completa cuestionarios y sube el PDF firmado cuando esté desbloqueado.
        </p>
      </div>

      <div class="header-actions">
        <button
          class="btn btn-outline-secondary"
          type="button"
          @click="mostrarHistorial = !mostrarHistorial"
        >
          {{ mostrarHistorial ? 'Ver activas' : 'Historial' }}
          <span v-if="!mostrarHistorial && solicitudesHistorial.length" class="badge bg-secondary ms-1">{{ solicitudesHistorial.length }}</span>
        </button>

        <button
          class="btn btn-outline-success"
          @click="cargarSolicitudes"
        >
          Actualizar
        </button>
      </div>
    </div>

    <div
      v-if="error"
      class="alert alert-danger"
    >
      {{ error }}
    </div>

    <div
      v-if="cargando"
      class="alert alert-info"
    >
      Cargando solicitudes...
    </div>

    <div
      v-else-if="solicitudesPrincipales.length === 0 && !mostrarHistorial"
      class="alert alert-warning"
    >
      No tienes solicitudes activas de adopción ahora mismo.
    </div>

    <div v-if="mostrarHistorial" class="historial-banner mb-3">
      <div>
        <strong>Historial de solicitudes</strong>
        <p>Las solicitudes finalizadas, canceladas o rechazadas desaparecen de la vista principal pasadas 24 horas, pero quedan aquí para consulta y descarga de documentos.</p>
      </div>
    </div>

    <div
      v-if="mostrarHistorial && solicitudesHistorial.length === 0"
      class="alert alert-warning"
    >
      Todavía no hay solicitudes en el historial.
    </div>

    <div
      v-for="solicitud in (mostrarHistorial ? solicitudesHistorial : solicitudesPrincipales)"
      :key="solicitud.idSolicitud"
      class="card solicitud-card mb-4 shadow-sm border-0"
    >
      <div class="card-body">

        <div class="d-flex justify-content-between align-items-start mb-3">

          <div>
            <h5 class="fw-bold mb-1">
              Solicitud #{{ solicitud.idSolicitud }}
            </h5>

            <div class="text-muted">
              {{ formatearFecha(solicitud.fechaSolicitud || solicitud.fecha) }}
            </div>
          </div>

          <span
            class="badge fs-6"
            :class="estadoClase(estadoSolicitud(solicitud))"
          >
            {{ estadoSolicitud(solicitud) }}
          </span>

        </div>

        <div class="row">

          <div class="col-md-8">

            <p class="mb-1">
              <strong>Animal:</strong>
              {{ solicitud.nombreAnimal || solicitud.animal || 'No disponible' }}
            </p>

            <p class="mb-1">
              <strong>Comentarios:</strong>
              {{ solicitud.comentarios || 'Sin comentarios' }}
            </p>

            <p
              v-if="solicitud.comentarioAdmin"
              class="mb-1"
            >
              <strong>Respuesta del administrador:</strong>
              {{ solicitud.comentarioAdmin }}
            </p>

            <div
              v-if="cuestionarioHabilitado(solicitud)"
              class="cuestionario-info mt-3"
              :class="{ completado: cuestionarioCompletado(solicitud) }"
            >
              <div>
                <strong>Cuestionario de adopción</strong>
                <p>
                  {{
                    cuestionarioCompletado(solicitud)
                      ? 'Completado y enviado al administrador. El botón queda bloqueado.'
                      : 'El administrador necesita que respondas este cuestionario antes de seguir con la firma.'
                  }}
                </p>
              </div>
              <button
                type="button"
                class="btn btn-outline-success"
                :disabled="cuestionarioCompletado(solicitud)"
                @click="abrirCuestionario(solicitud)"
              >
                {{ cuestionarioCompletado(solicitud) ? 'Cuestionario completado' : 'Responder cuestionario' }}
              </button>
            </div>

            <div class="documento-info mt-3">

              <div class="documento-linea">
                <i class="bi bi-file-earmark-pdf text-danger"></i>

                <span>
                  Cuando el admin acepte la solicitud, descarga el PDF, fírmalo y súbelo desde aquí.
                </span>
              </div>

            </div>

          </div>

          <div class="col-md-4 text-md-end mt-3 mt-md-0">

            <button
              class="btn btn-outline-primary me-2 mb-2"
              @click="descargarPdf(solicitud.idSolicitud)"
            >
              <i class="bi bi-download"></i>
              Descargar PDF
            </button>

            <button
              v-if="solicitud.rutaPdfFirmado"
              class="btn btn-outline-dark me-2 mb-2"
              @click="descargarPdfFirmado(solicitud.idSolicitud)"
            >
              <i class="bi bi-file-earmark-check"></i>
              Descargar firmado
            </button>

            <label
              v-if="puedeSubirFirmado(solicitud)"
              class="btn btn-outline-success mb-2"
              :class="{ disabled: subiendoPdf === solicitud.idSolicitud }"
            >
              <i class="bi bi-upload"></i>

              {{
                subiendoPdf === solicitud.idSolicitud
                  ? 'Subiendo...'
                  : 'Subir firmado'
              }}

              <input
                type="file"
                accept="application/pdf"
                hidden
                :disabled="subiendoPdf === solicitud.idSolicitud"
                @change="subirPdfFirmado(solicitud.idSolicitud, $event)"
              />
            </label>

            <div
              v-else
              class="pdf-bloqueado mb-2"
            >
              <i class="bi bi-lock"></i>
              {{ motivoPdfBloqueado(solicitud) }}
            </div>

            <button
              v-if="!String(estadoSolicitud(solicitud) || '').toLowerCase().includes('cancel')"
              class="btn btn-outline-danger mb-2 ms-md-2"
              @click="cancelarSolicitud(solicitud.idSolicitud)"
            >
              <i class="bi bi-x-circle"></i>
              Cancelar
            </button>

          </div>

        </div>

      </div>
    </div>


    <div
      v-if="cuestionarioModal"
      class="modal-cuestionario"
      @click.self="cerrarCuestionario"
    >
      <div class="modal-cuestionario-card">
        <div class="modal-header-cuestionario">
          <div>
            <h2>Cuestionario de adopción</h2>
            <p>Solicitud #{{ cuestionarioModal.idSolicitud }} · {{ cuestionarioModal.animal }}</p>
          </div>
          <button type="button" class="btn-close" @click="cerrarCuestionario"></button>
        </div>

        <div class="cuestionario-preguntas">
          <label
            v-for="pregunta in cuestionarioModal.preguntas"
            :key="pregunta.id"
            class="pregunta-card"
          >
            <span>{{ pregunta.texto }}</span>
            <textarea
              v-model="respuestasCuestionario[pregunta.id]"
              rows="4"
              :disabled="cuestionarioModal.cuestionarioCompletado"
              placeholder="Escribe tu respuesta con detalle..."
            ></textarea>
          </label>
        </div>

        <div v-if="errorCuestionario" class="alert alert-danger cuestionario-error-envio">
          {{ errorCuestionario }}
        </div>

        <div class="modal-actions-cuestionario">
          <button type="button" class="btn btn-outline-secondary" @click="cerrarCuestionario">
            Cerrar
          </button>
          <button
            type="button"
            class="btn btn-success"
            :disabled="enviandoCuestionario || cuestionarioModal.cuestionarioCompletado"
            @click="terminarCuestionario"
          >
            {{ enviandoCuestionario ? 'Enviando...' : 'Aceptar y terminar cuestionario' }}
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.header-page {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
}


.header-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.historial-banner {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  background: #f8fafc;
  border: 1px solid #cbd5e1;
  border-radius: 18px;
  padding: 16px;
  color: #334155;
}

.historial-banner p {
  margin: 4px 0 0;
  color: #64748b;
}

.solicitud-card {
  border-radius: 18px;
}

.documento-info {
  background: #f8fafc;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 12px;
}

.documento-linea {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #475569;
  font-size: 0.92rem;
}

.btn.disabled,
.btn:disabled {
  opacity: 0.65;
  pointer-events: none;
}

@media (max-width: 768px) {
  .header-page {
    flex-direction: column;
    align-items: stretch;
  }
}

.cuestionario-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  border-radius: 16px;
  padding: 14px;
}

.cuestionario-info.completado {
  background: #f8fafc;
  border-color: #cbd5e1;
}

.cuestionario-info p {
  margin: 4px 0 0;
  color: #475569;
  font-size: 0.9rem;
}

.pdf-bloqueado {
  background: #fff7ed;
  border: 1px solid #fed7aa;
  color: #9a3412;
  border-radius: 12px;
  padding: 10px;
  font-weight: 700;
  font-size: 0.86rem;
}

.modal-cuestionario {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.55);
  z-index: 2200;
  display: grid;
  place-items: center;
  padding: 20px;
}

.modal-cuestionario-card {
  width: min(820px, 96vw);
  max-height: 90vh;
  overflow: auto;
  background: white;
  border-radius: 24px;
  padding: 24px;
  box-shadow: 0 28px 80px rgba(0,0,0,.28);
}

.modal-header-cuestionario {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.modal-header-cuestionario h2 {
  color: #198754;
  font-weight: 900;
  margin: 0;
}

.modal-header-cuestionario p {
  color: #64748b;
  margin: 4px 0 0;
}

.pregunta-card {
  display: block;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 18px;
  padding: 14px;
  margin-bottom: 12px;
}

.pregunta-card span {
  display: block;
  font-weight: 900;
  color: #1f2937;
  margin-bottom: 8px;
}

.pregunta-card textarea {
  width: 100%;
  border: 1px solid #cbd5e1;
  border-radius: 14px;
  padding: 12px;
  resize: vertical;
}

.cuestionario-error-envio {
  margin: 14px 0 0;
  border-radius: 14px;
  font-weight: 700;
}

.modal-actions-cuestionario {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 14px;
}

@media (max-width: 768px) {
  .cuestionario-info {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
