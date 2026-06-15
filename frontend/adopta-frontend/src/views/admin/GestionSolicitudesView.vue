<script setup>
import { computed, onMounted, ref } from 'vue'
import { solicitudService } from '@/services/solicitudService'

const solicitudes = ref([])
const documentosEnviados = ref([])
const documentosRecibidos = ref([])

const cargando = ref(false)
const error = ref('')
const mensaje = ref('')
const aviso = ref('')
const pestaña = ref('todas')

const ESTADOS_HISTORIAL = ['FINAL', 'RECHAZ', 'CANCEL']
const MS_24H = 24 * 60 * 60 * 1000

const enviandoPdf = ref(null)
const descargandoPdf = ref(null)
const descargandoFirmado = ref(null)
const cambiandoEstado = ref(false)
const enviandoCuestionario = ref(null)
const resultadoCuestionario = ref(null)
const cargandoResultadoCuestionario = ref(false)

const mostrarModalEstado = ref(false)
const solicitudSeleccionada = ref(null)
const nuevoEstado = ref(1)
const comentarioAdmin = ref('')

const estados = [
  { id: 1, nombre: 'EN_REVISION', label: 'En revisión' },
  { id: 2, nombre: 'APROBADA', label: 'Aprobada' },
  { id: 3, nombre: 'RECHAZADA', label: 'Rechazada' },
  { id: 4, nombre: 'EN_PROCESO', label: 'En proceso' },
  { id: 5, nombre: 'FINALIZADA', label: 'Finalizada' },
  { id: 6, nombre: 'CANCELADA', label: 'Cancelada' }
]

const obtenerMensajeError = (e, fallback) => {
  const data = e?.response?.data

  if (data instanceof Blob) {
    return fallback
  }

  return (
    data?.mensaje ||
    data?.error ||
    data?.message ||
    e?.message ||
    fallback
  )
}

const normalizarSolicitud = (s) => {
  return {
    idSolicitud: s.idSolicitud || s.id_solicitud || s.id || null,
    fechaSolicitud: s.fechaSolicitud || s.fecha || s.fecha_solicitud || null,
    comentarios: s.comentarios || '',
    idUsuario: s.idUsuario || s.id_usuario || null,
    nombreUsuario:
      s.nombreUsuario ||
      s.usuario ||
      s.nombre ||
      s.nombreCliente ||
      'Usuario',
    emailUsuario:
      s.emailUsuario ||
      s.email ||
      s.emailCliente ||
      '',
    idAnimal: s.idAnimal || s.id_animal || null,
    nombreAnimal:
      s.nombreAnimal ||
      s.animal ||
      s.nombreMascota ||
      'Animal',
    idEstado: s.idEstado || s.id_estado || 1,
    estado:
      s.estado ||
      s.nombreEstado ||
      'EN_REVISION',
    comentarioAdmin: s.comentarioAdmin || '',
    pdfEnviado: s.pdfEnviado === true || s.pdf_enviado === true,
    fechaEnvioPdf: s.fechaEnvioPdf || s.fecha_envio_pdf || null,
    rutaPdfFirmado: s.rutaPdfFirmado || s.ruta_pdf_firmado || '',
    fechaSubidaPdfFirmado: s.fechaSubidaPdfFirmado || s.fecha_subida_pdf_firmado || null,
    cuestionarioHabilitado: s.cuestionarioHabilitado === true || s.cuestionario_habilitado === true,
    cuestionarioCompletado: s.cuestionarioCompletado === true || s.cuestionario_completado === true,
    fechaEnvioCuestionario: s.fechaEnvioCuestionario || s.fecha_envio_cuestionario || null,
    fechaRespuestaCuestionario: s.fechaRespuestaCuestionario || s.fecha_respuesta_cuestionario || null,
    fechaUltimoCambio: s.fechaUltimoCambio || s.fecha_ultimo_cambio || s.fecha_ultimo_estado || null
  }
}

const normalizarDocumento = (d) => {
  return {
    idSolicitud: d.idSolicitud || d.id_solicitud || d.id || null,
    nombreUsuario: d.nombreUsuario || d.usuario || d.nombre || 'Usuario',
    emailUsuario: d.emailUsuario || d.email || '',
    nombreAnimal: d.nombreAnimal || d.animal || 'Animal',
    estado: d.estado || '',
    pdfEnviado: d.pdfEnviado === true || d.pdf_enviado === true,
    fechaEnvioPdf: d.fechaEnvioPdf || d.fecha_envio_pdf || null,
    rutaPdfFirmado: d.rutaPdfFirmado || d.ruta_pdf_firmado || '',
    fechaSubidaPdfFirmado:
      d.fechaSubidaPdfFirmado ||
      d.fecha_subida_pdf_firmado ||
      null,
    cuestionarioHabilitado: d.cuestionarioHabilitado === true || d.cuestionario_habilitado === true,
    cuestionarioCompletado: d.cuestionarioCompletado === true || d.cuestionario_completado === true
  }
}

const limpiarMensajes = () => {
  error.value = ''
  mensaje.value = ''
  aviso.value = ''
}

const cargar = async () => {
  cargando.value = true
  limpiarMensajes()

  try {
    const respSolicitudes = await solicitudService.listarAdmin()

    solicitudes.value = Array.isArray(respSolicitudes.data)
      ? respSolicitudes.data.map(normalizarSolicitud)
      : []

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    error.value = obtenerMensajeError(
      e,
      'No se pudieron cargar las solicitudes de adopción.'
    )

    solicitudes.value = []
  }

  try {
    const respEnviados = await solicitudService.documentosEnviados()

    documentosEnviados.value = Array.isArray(respEnviados.data)
      ? respEnviados.data.map(normalizarDocumento)
      : []

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    documentosEnviados.value = []
  }

  try {
    const respRecibidos = await solicitudService.documentosRecibidos()

    documentosRecibidos.value = Array.isArray(respRecibidos.data)
      ? respRecibidos.data.map(normalizarDocumento)
      : []

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    documentosRecibidos.value = []
  }

  cargando.value = false
}

onMounted(cargar)

const totalPendientes = computed(() => {
  return solicitudes.value.filter((s) => {
    const estado = String(s.estado || '').toUpperCase()
    return estado.includes('REVISION') || estado.includes('PROCESO')
  }).length
})

const totalAprobadas = computed(() => {
  return solicitudes.value.filter((s) =>
    String(s.estado || '').toUpperCase().includes('APROB')
  ).length
})

const totalFinalizadas = computed(() => {
  return solicitudes.value.filter((s) =>
    String(s.estado || '').toUpperCase().includes('FINAL')
  ).length
})

const estadoClase = (estado) => {
  const e = String(estado || '').toUpperCase()

  if (e.includes('APROB')) return 'badge-ok'
  if (e.includes('RECHAZ')) return 'badge-danger'
  if (e.includes('CANCEL')) return 'badge-muted'
  if (e.includes('FINAL')) return 'badge-info'
  if (e.includes('PROCESO')) return 'badge-primary'

  return 'badge-warning'
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'

  try {
    return new Date(fecha).toLocaleString('es-ES')
  } catch {
    return 'Sin fecha'
  }
}


const esEstadoHistorial = (solicitud) => {
  const estado = String(solicitud?.estado || '').toUpperCase()
  return ESTADOS_HISTORIAL.some((clave) => estado.includes(clave))
}

const fechaReferenciaHistorial = (solicitud) => {
  return solicitud?.fechaUltimoCambio || solicitud?.fecha_ultimo_cambio || solicitud?.fechaSubidaPdfFirmado || solicitud?.fechaEnvioPdf || solicitud?.fechaRespuestaCuestionario || solicitud?.fechaSolicitud || null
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

const abrirCambioEstado = (solicitud) => {
  solicitudSeleccionada.value = solicitud
  nuevoEstado.value = solicitud.idEstado || 1
  comentarioAdmin.value = solicitud.comentarioAdmin || ''
  mostrarModalEstado.value = true
}

const cerrarCambioEstado = () => {
  mostrarModalEstado.value = false
  solicitudSeleccionada.value = null
  nuevoEstado.value = 1
  comentarioAdmin.value = ''
}

const confirmarCambioEstado = async () => {
  if (!solicitudSeleccionada.value?.idSolicitud) {
    return
  }

  try {
    cambiandoEstado.value = true
    limpiarMensajes()

    await solicitudService.cambiarEstado(
      solicitudSeleccionada.value.idSolicitud,
      nuevoEstado.value,
      comentarioAdmin.value
    )

    mensaje.value = 'Estado actualizado correctamente.'
    cerrarCambioEstado()

    await cargar()

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    alert(
      obtenerMensajeError(
        e,
        'No se pudo cambiar el estado de la solicitud.'
      )
    )

  } finally {
    cambiandoEstado.value = false
  }
}

const descargarBlobComoPdf = (data, nombreArchivo) => {
  const blob = new Blob([data], {
    type: 'application/pdf'
  })

  const url = window.URL.createObjectURL(blob)

  const a = document.createElement('a')
  a.href = url
  a.download = nombreArchivo
  document.body.appendChild(a)
  a.click()
  a.remove()

  window.URL.revokeObjectURL(url)
}

const descargarPdf = async (idSolicitud) => {
  if (!idSolicitud) {
    alert('ID de solicitud no válido.')
    return
  }

  try {
    descargandoPdf.value = idSolicitud
    limpiarMensajes()

    const response = await solicitudService.descargarPdf(idSolicitud)

    descargarBlobComoPdf(
      response.data,
      `solicitud_${idSolicitud}.pdf`
    )

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    alert(
      obtenerMensajeError(
        e,
        'No se pudo descargar el PDF de la solicitud.'
      )
    )

  } finally {
    descargandoPdf.value = null
  }
}

const enviarPdf = async (idSolicitud) => {
  if (!idSolicitud) {
    alert('ID de solicitud no válido.')
    return
  }

  const solicitud = solicitudes.value.find((item) => item.idSolicitud === idSolicitud)
  if (solicitud && !puedeEnviarPdf(solicitud)) {
    alert('Primero el cliente debe completar el cuestionario y el administrador debe aprobar manualmente la solicitud. Después podrás enviar el PDF para firma.')
    return
  }

  if (!confirm('¿Enviar/generar el PDF de adopción para el usuario?')) {
    return
  }

  try {
    enviandoPdf.value = idSolicitud
    limpiarMensajes()

    const resp = await solicitudService.enviarPdf(idSolicitud)
    const data = resp.data || {}

    if (data.emailEnviado === false) {
      aviso.value =
        data.mensaje ||
        'El PDF se generó correctamente, pero Gmail no pudo enviarlo. El cliente puede descargarlo desde Mis Solicitudes.'

      alert(aviso.value)
    } else {
      mensaje.value =
        data.mensaje ||
        'PDF enviado correctamente al usuario.'
    }

    await cargar()

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    alert(
      obtenerMensajeError(
        e,
        'No se pudo generar o enviar el PDF.'
      )
    )

  } finally {
    enviandoPdf.value = null
  }
}


const enviarCuestionario = async (solicitud) => {
  if (!solicitud?.idSolicitud) {
    alert('ID de solicitud no válido.')
    return
  }

  if (!confirm('¿Habilitar el cuestionario para este cliente?')) {
    return
  }

  try {
    enviandoCuestionario.value = solicitud.idSolicitud
    limpiarMensajes()
    const resp = await solicitudService.enviarCuestionario(solicitud.idSolicitud)
    mensaje.value = resp.data?.mensaje || 'Cuestionario habilitado para el cliente.'
    await cargar()
  } catch (e) {
    alert(obtenerMensajeError(e, 'No se pudo enviar el cuestionario.'))
  } finally {
    enviandoCuestionario.value = null
  }
}

const verResultadoCuestionario = async (solicitud) => {
  if (!solicitud?.idSolicitud) return
  try {
    cargandoResultadoCuestionario.value = true
    const resp = await solicitudService.obtenerResultadoCuestionario(solicitud.idSolicitud)
    resultadoCuestionario.value = resp.data || null
  } catch (e) {
    alert(obtenerMensajeError(e, 'No se pudo abrir el resultado del cuestionario.'))
  } finally {
    cargandoResultadoCuestionario.value = false
  }
}

const cerrarResultadoCuestionario = () => {
  resultadoCuestionario.value = null
}

const solicitudAceptada = (solicitud) => {
  const estado = String(solicitud?.estado || solicitud?.nombreEstado || solicitud?.estadoSolicitud || '').toLowerCase()
  return estado.includes('aprob') || estado.includes('acept')
}

const puedeEnviarPdf = (solicitud) => {
  return solicitudAceptada(solicitud) && solicitud.cuestionarioCompletado === true
}

const textoBotonCuestionario = (solicitud) => {
  if (solicitud.cuestionarioCompletado) return 'Ver resultado encuesta'
  if (solicitud.cuestionarioHabilitado) return 'Cuestionario pendiente'
  return 'Enviar cuestionario'
}

const descargarPdfFirmado = async (idSolicitud) => {
  if (!idSolicitud) {
    alert('ID de solicitud no válido.')
    return
  }

  try {
    descargandoFirmado.value = idSolicitud
    limpiarMensajes()

    const response = await solicitudService.descargarPdfFirmado(idSolicitud)

    descargarBlobComoPdf(
      response.data,
      `solicitud_${idSolicitud}_firmada.pdf`
    )

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    alert(
      obtenerMensajeError(
        e,
        'No se pudo descargar el PDF firmado.'
      )
    )

  } finally {
    descargandoFirmado.value = null
  }
}
</script>

<template>
  <div class="admin-solicitudes">

    <div class="page-header">
      <div>
        <h1>
          Gestión de solicitudes
        </h1>

        <p>
          Controla las adopciones, genera documentos, intenta enviar Gmail y revisa PDFs firmados.
        </p>
      </div>

      <button
        class="btn-outline"
        type="button"
        @click="cargar"
      >
        Actualizar
      </button>
    </div>

    <div
      v-if="mensaje"
      class="alert-ok"
    >
      {{ mensaje }}
    </div>

    <div
      v-if="aviso"
      class="alert-warning"
    >
      {{ aviso }}
    </div>

    <div
      v-if="error"
      class="alert-error"
    >
      {{ error }}
    </div>

    <div class="stats-grid">
      <div class="stat-card">
        <span>Total</span>
        <strong>{{ solicitudes.length }}</strong>
      </div>

      <div class="stat-card">
        <span>Pendientes</span>
        <strong>{{ totalPendientes }}</strong>
      </div>

      <div class="stat-card">
        <span>Aprobadas</span>
        <strong>{{ totalAprobadas }}</strong>
      </div>

      <div class="stat-card">
        <span>Finalizadas</span>
        <strong>{{ totalFinalizadas }}</strong>
      </div>
    </div>

    <div class="tabs">
      <button
        type="button"
        :class="{ active: pestaña === 'todas' }"
        @click="pestaña = 'todas'"
      >
        Solicitudes
        <span>{{ solicitudesPrincipales.length }}</span>
      </button>

      <button
        type="button"
        :class="{ active: pestaña === 'historial' }"
        @click="pestaña = 'historial'"
      >
        Historial
        <span>{{ solicitudesHistorial.length }}</span>
      </button>

      <button
        type="button"
        :class="{ active: pestaña === 'enviados' }"
        @click="pestaña = 'enviados'"
      >
        PDFs enviados
        <span>{{ documentosEnviados.length }}</span>
      </button>

      <button
        type="button"
        :class="{ active: pestaña === 'recibidos' }"
        @click="pestaña = 'recibidos'"
      >
        Firmados recibidos
        <span>{{ documentosRecibidos.length }}</span>
      </button>
    </div>

    <div
      v-if="cargando"
      class="loading"
    >
      Cargando solicitudes...
    </div>

    <div v-else>

      <!-- TODAS LAS SOLICITUDES -->

      <section v-if="pestaña === 'todas'">
        <div
          v-if="solicitudesPrincipales.length === 0"
          class="empty"
        >
          No hay solicitudes registradas.
        </div>

        <div
          v-for="s in solicitudesPrincipales"
          :key="s.idSolicitud"
          class="request-card"
        >
          <div class="request-main">
            <div>
              <h3>
                Solicitud #{{ s.idSolicitud }}
              </h3>

              <p class="date">
                {{ formatearFecha(s.fechaSolicitud) }}
              </p>
            </div>

            <span
              class="estado-badge"
              :class="estadoClase(s.estado)"
            >
              {{ s.estado }}
            </span>
          </div>

          <div class="request-info">
            <div>
              <span>Usuario</span>
              <strong>{{ s.nombreUsuario }}</strong>
              <small>{{ s.emailUsuario || 'Sin email' }}</small>
            </div>

            <div>
              <span>Animal</span>
              <strong>{{ s.nombreAnimal }}</strong>
              <small>ID animal: {{ s.idAnimal || '—' }}</small>
            </div>

            <div>
              <span>Comentarios</span>
              <strong>{{ s.comentarios || 'Sin comentarios' }}</strong>
            </div>
          </div>

          <div class="flujo-adopcion">
            <span :class="{ ok: s.cuestionarioHabilitado }">1. Cuestionario solicitado</span>
            <span :class="{ ok: s.cuestionarioCompletado }">2. Cliente lo completa</span>
            <span :class="{ ok: String(s.estado || '').toUpperCase().includes('APROB') }">3. Admin acepta</span>
            <span :class="{ ok: s.pdfEnviado }">4. PDF para firma</span>
          </div>

          <div class="actions">
            <button
              type="button"
              class="btn-primary"
              @click="abrirCambioEstado(s)"
            >
              Cambiar estado
            </button>

            <button
              type="button"
              class="btn-danger"
              :disabled="descargandoPdf === s.idSolicitud"
              @click="descargarPdf(s.idSolicitud)"
            >
              {{
                descargandoPdf === s.idSolicitud
                  ? 'Descargando...'
                  : 'Descargar PDF'
              }}
            </button>

            <button
              type="button"
              class="btn-cuestionario"
              :disabled="enviandoCuestionario === s.idSolicitud || (s.cuestionarioHabilitado && !s.cuestionarioCompletado)"
              @click="s.cuestionarioCompletado ? verResultadoCuestionario(s) : enviarCuestionario(s)"
            >
              {{
                enviandoCuestionario === s.idSolicitud
                  ? 'Enviando...'
                  : textoBotonCuestionario(s)
              }}
            </button>

            <button
              type="button"
              class="btn-success"
              :disabled="enviandoPdf === s.idSolicitud || !puedeEnviarPdf(s)"
              :title="!puedeEnviarPdf(s) ? 'Primero debe completarse el cuestionario y aprobarse la solicitud' : ''"
              @click="enviarPdf(s.idSolicitud)"
            >
              {{
                enviandoPdf === s.idSolicitud
                  ? 'Procesando...'
                  : 'Enviar PDF'
              }}
            </button>
          </div>
        </div>
      </section>

      <!-- HISTORIAL -->

      <section v-if="pestaña === 'historial'">
        <div class="historial-banner mb-3">
          <div>
            <strong>Historial de solicitudes</strong>
            <p>Las solicitudes finalizadas, rechazadas o canceladas desaparecen del panel principal pasadas 24 horas. Desde aquí puedes consultarlas y descargar sus PDFs.</p>
          </div>
        </div>

        <div
          v-if="solicitudesHistorial.length === 0"
          class="empty"
        >
          Todavía no hay solicitudes en historial.
        </div>

        <div
          v-for="s in solicitudesHistorial"
          :key="s.idSolicitud"
          class="request-card history-card"
        >
          <div class="request-main">
            <div>
              <h3>Solicitud #{{ s.idSolicitud }}</h3>
              <p class="date">{{ formatearFecha(s.fechaSolicitud) }}</p>
            </div>
            <span class="estado-badge" :class="estadoClase(s.estado)">{{ s.estado }}</span>
          </div>

          <div class="request-info">
            <div>
              <span>Usuario</span>
              <strong>{{ s.nombreUsuario }}</strong>
              <small>{{ s.emailUsuario || 'Sin email' }}</small>
            </div>
            <div>
              <span>Animal</span>
              <strong>{{ s.nombreAnimal }}</strong>
              <small>ID animal: {{ s.idAnimal || '—' }}</small>
            </div>
            <div>
              <span>Última actividad</span>
              <strong>{{ formatearFecha(fechaReferenciaHistorial(s)) }}</strong>
              <small>Se mantiene disponible en historial.</small>
            </div>
          </div>

          <div class="actions">
            <button type="button" class="btn-danger" :disabled="descargandoPdf === s.idSolicitud" @click="descargarPdf(s.idSolicitud)">
              {{ descargandoPdf === s.idSolicitud ? 'Descargando...' : 'Descargar PDF' }}
            </button>
            <button v-if="s.rutaPdfFirmado" type="button" class="btn-primary" :disabled="descargandoFirmado === s.idSolicitud" @click="descargarPdfFirmado(s.idSolicitud)">
              {{ descargandoFirmado === s.idSolicitud ? 'Descargando...' : 'Descargar firmado' }}
            </button>
            <button v-if="s.cuestionarioCompletado" type="button" class="btn-cuestionario" @click="verResultadoCuestionario(s)">
              Ver resultado encuesta
            </button>
          </div>
        </div>
      </section>

      <!-- PDFS ENVIADOS -->

      <section v-if="pestaña === 'enviados'">
        <div
          v-if="documentosEnviados.length === 0"
          class="empty"
        >
          Todavía no hay PDFs enviados.
        </div>

        <div
          v-for="doc in documentosEnviados"
          :key="doc.idSolicitud"
          class="doc-card enviado"
        >
          <div>
            <h3>
              Solicitud #{{ doc.idSolicitud }}
            </h3>

            <p>
              <strong>{{ doc.nombreUsuario }}</strong>
              —
              {{ doc.emailUsuario || 'Sin email' }}
            </p>

            <p>
              Animal:
              <strong>{{ doc.nombreAnimal }}</strong>
            </p>

            <small>
              Enviado/generado:
              {{ formatearFecha(doc.fechaEnvioPdf) }}
            </small>
          </div>

          <div class="flujo-adopcion">
            <span :class="{ ok: doc.cuestionarioHabilitado }">1. Cuestionario solicitado</span>
            <span :class="{ ok: doc.cuestionarioCompletado }">2. Cliente lo completa</span>
            <span :class="{ ok: String(doc.estado || '').toUpperCase().includes('APROB') }">3. Admin acepta</span>
            <span :class="{ ok: doc.pdfEnviado }">4. PDF para firma</span>
          </div>

          <div class="actions">
            <button
              type="button"
              class="btn-danger"
              :disabled="descargandoPdf === doc.idSolicitud"
              @click="descargarPdf(doc.idSolicitud)"
            >
              {{
                descargandoPdf === doc.idSolicitud
                  ? 'Descargando...'
                  : 'Descargar PDF'
              }}
            </button>

            <button
              type="button"
              class="btn-success"
              :disabled="enviandoPdf === doc.idSolicitud"
              @click="enviarPdf(doc.idSolicitud)"
            >
              {{
                enviandoPdf === doc.idSolicitud
                  ? 'Procesando...'
                  : 'Reenviar'
              }}
            </button>
          </div>
        </div>
      </section>

      <!-- PDFS RECIBIDOS -->

      <section v-if="pestaña === 'recibidos'">
        <div
          v-if="documentosRecibidos.length === 0"
          class="empty"
        >
          Todavía no hay PDFs firmados recibidos.
        </div>

        <div
          v-for="doc in documentosRecibidos"
          :key="doc.idSolicitud"
          class="doc-card recibido"
        >
          <div>
            <h3>
              Solicitud #{{ doc.idSolicitud }}
            </h3>

            <p>
              <strong>{{ doc.nombreUsuario }}</strong>
              —
              {{ doc.emailUsuario || 'Sin email' }}
            </p>

            <p>
              Animal:
              <strong>{{ doc.nombreAnimal }}</strong>
            </p>

            <small>
              Recibido:
              {{ formatearFecha(doc.fechaSubidaPdfFirmado) }}
            </small>
          </div>

          <div class="flujo-adopcion">
            <span :class="{ ok: doc.cuestionarioHabilitado }">1. Cuestionario solicitado</span>
            <span :class="{ ok: doc.cuestionarioCompletado }">2. Cliente lo completa</span>
            <span :class="{ ok: String(doc.estado || '').toUpperCase().includes('APROB') }">3. Admin acepta</span>
            <span :class="{ ok: doc.pdfEnviado }">4. PDF para firma</span>
          </div>

          <div class="actions">
            <button
              type="button"
              class="btn-primary"
              :disabled="descargandoFirmado === doc.idSolicitud"
              @click="descargarPdfFirmado(doc.idSolicitud)"
            >
              {{
                descargandoFirmado === doc.idSolicitud
                  ? 'Descargando...'
                  : 'Descargar firmado'
              }}
            </button>
          </div>
        </div>
      </section>

    </div>

    <!-- MODAL CAMBIAR ESTADO -->

    <div
      v-if="mostrarModalEstado"
      class="modal-overlay"
      @click.self="cerrarCambioEstado"
    >
      <div class="modal-card">
        <h2>
          Cambiar estado
        </h2>

        <p>
          Solicitud #{{ solicitudSeleccionada?.idSolicitud }}
          —
          {{ solicitudSeleccionada?.nombreAnimal }}
        </p>

        <label>
          Nuevo estado
        </label>

        <select v-model="nuevoEstado">
          <option
            v-for="e in estados"
            :key="e.id"
            :value="e.id"
          >
            {{ e.label }}
          </option>
        </select>

        <label>
          Comentario para el usuario
        </label>

        <textarea
          v-model="comentarioAdmin"
          rows="4"
          placeholder="Ejemplo: Tu solicitud ha sido aprobada. Pronto contactaremos contigo."
        ></textarea>

        <div class="modal-actions">
          <button
            type="button"
            class="btn-outline"
            @click="cerrarCambioEstado"
          >
            Cancelar
          </button>

          <button
            type="button"
            class="btn-success"
            :disabled="cambiandoEstado"
            @click="confirmarCambioEstado"
          >
            {{
              cambiandoEstado
                ? 'Guardando...'
                : 'Guardar estado'
            }}
          </button>
        </div>
      </div>
    </div>


    <div
      v-if="resultadoCuestionario"
      class="modal-overlay modal-resultado-cuestionario"
      @click.self="cerrarResultadoCuestionario"
    >
      <div class="modal-card resultado-card">
        <h2>Resultado del cuestionario</h2>
        <p>
          Solicitud #{{ resultadoCuestionario.idSolicitud }} ·
          {{ resultadoCuestionario.cliente }} ·
          {{ resultadoCuestionario.animal }}
        </p>

        <div class="resultado-meta">
          <span>Enviado: {{ formatearFecha(resultadoCuestionario.fechaEnvioCuestionario) }}</span>
          <span>Respondido: {{ formatearFecha(resultadoCuestionario.fechaRespuestaCuestionario) }}</span>
        </div>

        <div
          v-for="pregunta in resultadoCuestionario.preguntas"
          :key="pregunta.id"
          class="respuesta-card"
        >
          <strong>{{ pregunta.texto }}</strong>
          <p>{{ resultadoCuestionario.respuestas?.[pregunta.id] || 'Sin respuesta' }}</p>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-outline" @click="cerrarResultadoCuestionario">
            Cerrar
          </button>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.admin-solicitudes {
  max-width: 1180px;
  margin: 0 auto;
  padding: 32px 18px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 20px;
  margin-bottom: 22px;
}

.page-header h1 {
  color: #198754;
  font-weight: 900;
  margin: 0;
}

.page-header p {
  color: #667085;
  margin: 6px 0 0;
}


.historial-banner {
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

.history-card {
  border-color: #cbd5e1;
  background: #fbfdff;
}

.alert-ok,
.alert-error,
.alert-warning {
  padding: 14px 16px;
  border-radius: 12px;
  font-weight: 700;
  margin-bottom: 16px;
}

.alert-ok {
  background: #e7f7ed;
  color: #137346;
  border: 1px solid #b8e8c9;
}

.alert-error {
  background: #fdeaea;
  color: #b42318;
  border: 1px solid #f5b5b5;
}

.alert-warning {
  background: #fff7df;
  color: #946200;
  border: 1px solid #ffd978;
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
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.05);
  border-radius: 18px;
  padding: 20px;
}

.stat-card span {
  display: block;
  color: #667085;
  font-weight: 700;
  margin-bottom: 6px;
}

.stat-card strong {
  font-size: 2rem;
  color: #198754;
}

.tabs {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.tabs button {
  border: 1px solid #d7e8dc;
  background: white;
  color: #198754;
  font-weight: 800;
  padding: 11px 16px;
  border-radius: 999px;
  cursor: pointer;
}

.tabs button span {
  background: #eaf7ef;
  color: #198754;
  padding: 3px 8px;
  border-radius: 999px;
  margin-left: 6px;
}

.tabs button.active {
  background: #198754;
  color: white;
}

.tabs button.active span {
  background: white;
  color: #198754;
}

.loading,
.empty {
  background: white;
  border: 1px dashed #cfd8d3;
  color: #667085;
  padding: 28px;
  text-align: center;
  border-radius: 18px;
  font-weight: 700;
}

.request-card,
.doc-card {
  background: white;
  border: 1px solid #e4e7ec;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.05);
  border-radius: 18px;
  padding: 20px;
  margin-bottom: 16px;
}

.doc-card.enviado {
  border-left: 6px solid #198754;
}

.doc-card.recibido {
  border-left: 6px solid #0d6efd;
}

.request-main {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
  margin-bottom: 16px;
}

.request-main h3,
.doc-card h3 {
  margin: 0;
  font-weight: 900;
}

.date {
  color: #667085;
  margin: 4px 0 0;
}

.request-info {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-bottom: 18px;
}

.request-info div {
  background: #f8faf9;
  border-radius: 14px;
  padding: 14px;
}

.request-info span {
  display: block;
  color: #667085;
  font-size: 0.85rem;
  font-weight: 800;
  margin-bottom: 4px;
}

.request-info strong {
  display: block;
  color: #1f2937;
}

.request-info small {
  color: #667085;
}

.estado-badge {
  padding: 7px 12px;
  border-radius: 999px;
  font-weight: 900;
  font-size: 0.85rem;
}

.badge-ok {
  background: #dcfce7;
  color: #166534;
}

.badge-danger {
  background: #fee2e2;
  color: #991b1b;
}

.badge-warning {
  background: #fef3c7;
  color: #92400e;
}

.badge-muted {
  background: #e5e7eb;
  color: #374151;
}

.badge-info {
  background: #dbeafe;
  color: #1e40af;
}

.badge-primary {
  background: #e0f2fe;
  color: #075985;
}

.actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

button {
  transition: 0.2s;
}

button:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.btn-primary,
.btn-success,
.btn-danger,
.btn-outline {
  border: none;
  border-radius: 10px;
  padding: 10px 14px;
  font-weight: 800;
  cursor: pointer;
}

.btn-primary {
  background: #0d6efd;
  color: white;
}

.btn-success {
  background: #198754;
  color: white;
}

.btn-danger {
  background: #dc3545;
  color: white;
}

.btn-outline {
  background: white;
  border: 1px solid #198754;
  color: #198754;
}

.btn-primary:hover,
.btn-success:hover,
.btn-danger:hover,
.btn-outline:hover {
  transform: translateY(-1px);
  opacity: 0.92;
}

.modal-overlay {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  padding: 18px;
}

.modal-card {
  background: white;
  width: min(560px, 100%);
  border-radius: 20px;
  padding: 26px;
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.28);
}

.modal-card h2 {
  margin: 0 0 8px;
  color: #198754;
  font-weight: 900;
}

.modal-card label {
  display: block;
  margin: 14px 0 6px;
  font-weight: 800;
}

.modal-card select,
.modal-card textarea {
  width: 100%;
  border: 1px solid #d0d5dd;
  border-radius: 12px;
  padding: 11px;
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

@media (max-width: 900px) {
  .stats-grid,
  .request-info {
    grid-template-columns: 1fr;
  }

  .page-header,
  .request-main {
    flex-direction: column;
  }
}

.flujo-adopcion {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.flujo-adopcion span {
  background: #f1f5f9;
  color: #64748b;
  border: 1px solid #e2e8f0;
  border-radius: 999px;
  padding: 7px 10px;
  font-weight: 800;
  font-size: 0.82rem;
}

.flujo-adopcion span.ok {
  background: #dcfce7;
  color: #166534;
  border-color: #86efac;
}

.btn-cuestionario {
  border: 0;
  background: #7c3aed;
  color: white;
  font-weight: 900;
  border-radius: 12px;
  padding: 10px 14px;
  cursor: pointer;
}

.btn-cuestionario:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.resultado-card {
  width: min(860px, 96vw);
  max-height: 88vh;
  overflow: auto;
}

.resultado-meta {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin: 12px 0;
}

.resultado-meta span {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 999px;
  padding: 7px 10px;
  color: #475569;
  font-weight: 800;
}

.respuesta-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 14px;
  margin-bottom: 12px;
}

.respuesta-card strong {
  color: #1f2937;
}

.respuesta-card p {
  margin: 8px 0 0;
  color: #475569;
  white-space: pre-wrap;
}
</style>
