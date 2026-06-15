<script setup>
import { computed, onMounted, ref } from 'vue'
import { citaService } from '@/services/citaService'
import { solicitudService } from '@/services/solicitudService'

const citas = ref([])
const solicitudes = ref([])
const especialistas = ref([])

const cargando = ref(false)
const guardando = ref(false)
const eliminando = ref(null)

const mensaje = ref(null)
const busqueda = ref('')
const filtroEstado = ref('TODAS')
const filtroTipo = ref('TODAS')

const editando = ref(false)
const detalle = ref(null)

const form = ref(formVacio())

function formVacio() {
  return {
    idCita: null,
    idSolicitud: '',
    idEspecialista: '',
    fechaCita: '',
    horaCita: '',
    lugar: '',
    observaciones: '',
    estado: 'PROGRAMADA',
    tipoCita: 'ADOPCION',
    nombreMascota: '',
    especieMascota: '',
    edadMascota: '',
    sexoMascota: '',
    pesoMascota: '',
    motivoConsulta: '',
    sintomas: '',
    historialMedico: '',
    preferenciaHoraria: ''
  }
}

const estadosCita = [
  'PENDIENTE',
  'PROGRAMADA',
  'COMPLETADA',
  'CANCELADA',
  'NO_ASISTE'
]

const obtenerMensajeError = (e, fallback) => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const mostrarOk = (texto) => {
  mensaje.value = { tipo: 'ok', texto }
}

const mostrarError = (texto) => {
  mensaje.value = { tipo: 'error', texto }
}

const limpiarMensaje = () => {
  mensaje.value = null
}

const normalizarCita = (c) => {
  return {
    idCita: c.idCita || c.id_cita || c.id || null,
    idSolicitud: c.idSolicitud || c.id_solicitud || null,
    fechaCita: c.fechaCita || c.fecha_cita || c.fecha || '',
    lugar: c.lugar || c.ubicacion || '',
    observaciones: c.observaciones || c.comentarios || '',
    estado: c.estado || 'PROGRAMADA',
    tipoCita: c.tipoCita || c.tipo_cita || 'ADOPCION',
    idEspecialista: c.idEspecialista || c.id_especialista || '',
    nombreEspecialista: c.nombreEspecialista || c.nombre_especialista || 'Sin especialista',
    especialidad: c.especialidad || '',
    tipoEspecialista: c.tipoEspecialista || c.tipo_especialista || '',
    emailEspecialista: c.emailEspecialista || c.email_especialista || '',
    telefonoEspecialista: c.telefonoEspecialista || c.telefono_especialista || '',
    nombreUsuario: c.nombreUsuario || c.usuario || c.nombreCliente || 'Usuario',
    emailUsuario: c.emailUsuario || c.email || '',
    telefonoUsuario: c.telefonoUsuario || c.telefono || '',
    idUsuario: c.idUsuario || c.id_usuario || '',
    nombreAnimal: c.nombreAnimal || c.animal || 'Animal',
    nombreMascota: c.nombreMascota || c.nombre_mascota || c.nombreAnimal || 'Mascota',
    especieMascota: c.especieMascota || c.especie_mascota || '',
    edadMascota: c.edadMascota || c.edad_mascota || '',
    sexoMascota: c.sexoMascota || c.sexo_mascota || '',
    pesoMascota: c.pesoMascota || c.peso_mascota || '',
    motivoConsulta: c.motivoConsulta || c.motivo_consulta || '',
    sintomas: c.sintomas || '',
    historialMedico: c.historialMedico || c.historial_medico || '',
    preferenciaHoraria: c.preferenciaHoraria || c.preferencia_horaria || '',
    estadoSolicitud: c.estadoSolicitud || c.estado_solicitud || ''
  }
}

const normalizarSolicitud = (s) => {
  return {
    idSolicitud: s.idSolicitud || s.id_solicitud || s.id,
    nombreUsuario: s.nombreUsuario || s.usuario || s.nombre || 'Usuario',
    emailUsuario: s.emailUsuario || s.email || '',
    nombreAnimal: s.nombreAnimal || s.animal || 'Animal',
    estado: s.estado || s.nombreEstado || 'EN_REVISION'
  }
}

const cargarCitas = async () => {
  cargando.value = true
  limpiarMensaje()

  try {
    const resp = await citaService.listar()
    citas.value = Array.isArray(resp.data) ? resp.data.map(normalizarCita) : []
  } catch (e) {
    citas.value = []
    mostrarError('Error cargando citas: ' + obtenerMensajeError(e, 'No se pudieron cargar las citas.'))
  } finally {
    cargando.value = false
  }
}

const cargarSolicitudes = async () => {
  try {
    const resp = await solicitudService.listarAdmin()
    solicitudes.value = Array.isArray(resp.data) ? resp.data.map(normalizarSolicitud) : []
  } catch {
    solicitudes.value = []
  }
}

const cargarEspecialistas = async () => {
  try {
    const resp = await citaService.listarEspecialistas()
    especialistas.value = Array.isArray(resp.data) ? resp.data : []
  } catch {
    especialistas.value = []
  }
}

onMounted(async () => {
  await Promise.all([
    cargarCitas(),
    cargarSolicitudes(),
    cargarEspecialistas()
  ])
})

const citasFiltradas = computed(() => {
  const q = busqueda.value.toLowerCase().trim()

  return citas.value.filter((c) => {
    const coincideTexto =
      !q ||
      [
        c.idCita,
        c.idSolicitud,
        c.tipoCita,
        c.nombreUsuario,
        c.emailUsuario,
        c.telefonoUsuario,
        c.nombreAnimal,
        c.nombreMascota,
        c.especieMascota,
        c.motivoConsulta,
        c.nombreEspecialista,
        c.especialidad,
        c.lugar,
        c.observaciones,
        c.estado
      ]
        .join(' ')
        .toLowerCase()
        .includes(q)

    const coincideEstado = filtroEstado.value === 'TODAS' || c.estado === filtroEstado.value
    const coincideTipo = filtroTipo.value === 'TODAS' || c.tipoCita === filtroTipo.value

    return coincideTexto && coincideEstado && coincideTipo
  })
})

const totalPendientes = computed(() => citas.value.filter((c) => c.estado === 'PENDIENTE').length)
const totalProgramadas = computed(() => citas.value.filter((c) => c.estado === 'PROGRAMADA').length)
const totalVeterinarias = computed(() => citas.value.filter((c) => c.tipoCita === 'VETERINARIA').length)
const totalAdopcion = computed(() => citas.value.filter((c) => c.tipoCita === 'ADOPCION').length)

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'
  try {
    return new Date(fecha).toLocaleString('es-ES')
  } catch {
    return fecha
  }
}

const combinarFechaHora = () => {
  if (!form.value.fechaCita) return null
  return `${form.value.fechaCita}T${form.value.horaCita || '10:00'}:00`
}

const separarFechaHora = (fechaCompleta) => {
  if (!fechaCompleta) return { fecha: '', hora: '' }
  const fecha = String(fechaCompleta)
  if (fecha.includes('T')) {
    const [f, h] = fecha.split('T')
    return { fecha: f, hora: h?.slice(0, 5) || '' }
  }
  return { fecha: fecha.slice(0, 10), hora: '' }
}

const editar = (cita) => {
  limpiarMensaje()
  editando.value = true
  detalle.value = cita

  const partes = separarFechaHora(cita.fechaCita)

  form.value = {
    idCita: cita.idCita,
    idSolicitud: cita.idSolicitud || '',
    idEspecialista: cita.idEspecialista || '',
    fechaCita: partes.fecha,
    horaCita: partes.hora,
    lugar: cita.lugar || '',
    observaciones: cita.observaciones || '',
    estado: cita.estado || 'PROGRAMADA',
    tipoCita: cita.tipoCita || 'ADOPCION',
    nombreMascota: cita.nombreMascota || '',
    especieMascota: cita.especieMascota || '',
    edadMascota: cita.edadMascota || '',
    sexoMascota: cita.sexoMascota || '',
    pesoMascota: cita.pesoMascota || '',
    motivoConsulta: cita.motivoConsulta || '',
    sintomas: cita.sintomas || '',
    historialMedico: cita.historialMedico || '',
    preferenciaHoraria: cita.preferenciaHoraria || ''
  }

  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const verDetalle = (cita) => {
  detalle.value = cita
}

const limpiar = () => {
  editando.value = false
  detalle.value = null
  form.value = formVacio()
}

const guardar = async () => {
  if (guardando.value) return

  if (!form.value.fechaCita) {
    mostrarError('La fecha de la cita es obligatoria.')
    return
  }

  if (form.value.tipoCita === 'ADOPCION' && !form.value.idSolicitud) {
    mostrarError('Selecciona una solicitud para crear la cita de adopción.')
    return
  }

  try {
    guardando.value = true
    limpiarMensaje()

    const payload = {
      idSolicitud: form.value.idSolicitud ? Number(form.value.idSolicitud) : null,
      idEspecialista: form.value.idEspecialista ? Number(form.value.idEspecialista) : null,
      fechaCita: combinarFechaHora(),
      lugar: form.value.lugar,
      observaciones: form.value.observaciones,
      estado: form.value.estado,
      nombreMascota: form.value.nombreMascota,
      especieMascota: form.value.especieMascota,
      edadMascota: form.value.edadMascota,
      sexoMascota: form.value.sexoMascota,
      pesoMascota: form.value.pesoMascota,
      motivoConsulta: form.value.motivoConsulta,
      sintomas: form.value.sintomas,
      historialMedico: form.value.historialMedico,
      preferenciaHoraria: form.value.preferenciaHoraria
    }

    if (editando.value) {
      await citaService.actualizar(form.value.idCita, payload)
      mostrarOk('Cita actualizada correctamente.')
    } else {
      await citaService.crear(payload)
      mostrarOk('Cita creada correctamente.')
    }

    limpiar()
    await cargarCitas()
  } catch (e) {
    mostrarError('Error al guardar cita: ' + obtenerMensajeError(e, 'No se pudo guardar la cita.'))
  } finally {
    guardando.value = false
  }
}

const borrar = async (cita) => {
  if (!cita.idCita) {
    mostrarError('No se pudo identificar la cita.')
    return
  }

  if (!confirm(`¿Eliminar la cita #${cita.idCita}?`)) return

  try {
    eliminando.value = cita.idCita
    limpiarMensaje()
    await citaService.eliminar(cita.idCita)
    mostrarOk('Cita eliminada correctamente.')
    if (form.value.idCita === cita.idCita) limpiar()
    await cargarCitas()
  } catch (e) {
    mostrarError('Error al eliminar cita: ' + obtenerMensajeError(e, 'No se pudo eliminar la cita.'))
  } finally {
    eliminando.value = null
  }
}

const cambiarEstadoRapido = async (cita, estado) => {
  try {
    limpiarMensaje()
    await citaService.actualizar(cita.idCita, {
      idSolicitud: cita.idSolicitud,
      idEspecialista: cita.idEspecialista,
      fechaCita: cita.fechaCita,
      lugar: cita.lugar,
      observaciones: cita.observaciones,
      estado,
      nombreMascota: cita.nombreMascota,
      especieMascota: cita.especieMascota,
      edadMascota: cita.edadMascota,
      sexoMascota: cita.sexoMascota,
      pesoMascota: cita.pesoMascota,
      motivoConsulta: cita.motivoConsulta,
      sintomas: cita.sintomas,
      historialMedico: cita.historialMedico,
      preferenciaHoraria: cita.preferenciaHoraria
    })
    mostrarOk(`Cita marcada como ${estado}.`)
    await cargarCitas()
  } catch (e) {
    mostrarError('Error cambiando estado: ' + obtenerMensajeError(e, 'No se pudo cambiar el estado.'))
  }
}

const limpiarFiltros = () => {
  busqueda.value = ''
  filtroEstado.value = 'TODAS'
  filtroTipo.value = 'TODAS'
}

const claseEstado = (estado) => {
  if (estado === 'PENDIENTE') return 'estado-pendiente'
  if (estado === 'PROGRAMADA') return 'estado-programada'
  if (estado === 'COMPLETADA') return 'estado-completada'
  if (estado === 'CANCELADA') return 'estado-cancelada'
  if (estado === 'NO_ASISTE') return 'estado-no-asiste'
  return 'estado-default'
}
</script>

<template>
  <div class="gestion-citas">
    <div class="page-header">
      <div>
        <span>Panel profesional</span>
        <h1>Gestión de citas</h1>
        <p>
          Revisa solicitudes veterinarias, citas con especialistas y citas del proceso de adopción.
        </p>
      </div>

      <button type="button" class="btn-outline" @click="cargarCitas">
        Actualizar
      </button>
    </div>

    <div v-if="mensaje" :class="mensaje.tipo === 'ok' ? 'alert-ok' : 'alert-error'">
      {{ mensaje.texto }}
    </div>

    <div class="stats-grid">
      <div class="stat-card"><span>Pendientes</span><strong>{{ totalPendientes }}</strong></div>
      <div class="stat-card"><span>Programadas</span><strong>{{ totalProgramadas }}</strong></div>
      <div class="stat-card"><span>Veterinarias</span><strong>{{ totalVeterinarias }}</strong></div>
      <div class="stat-card"><span>Adopción</span><strong>{{ totalAdopcion }}</strong></div>
    </div>

    <section class="form-card">
      <div class="form-header">
        <div>
          <h2>{{ editando ? 'Editar cita' : 'Nueva cita de adopción' }}</h2>
          <p>
            Las citas veterinarias se solicitan desde el área personal del cliente. Aquí puedes revisarlas y gestionarlas.
          </p>
        </div>

        <button v-if="editando" type="button" class="btn-outline" @click="limpiar">
          Cancelar edición
        </button>
      </div>

      <form class="cita-form" @submit.prevent="guardar">
        <label>
          Tipo
          <input :value="form.tipoCita" class="form-control" disabled />
        </label>

        <label v-if="form.tipoCita === 'ADOPCION'">
          Solicitud
          <select v-model="form.idSolicitud" class="form-select">
            <option value="">Selecciona solicitud</option>
            <option v-for="s in solicitudes" :key="s.idSolicitud" :value="s.idSolicitud">
              #{{ s.idSolicitud }} · {{ s.nombreUsuario }} · {{ s.nombreAnimal }}
            </option>
          </select>
        </label>

        <label>
          Especialista
          <select v-model="form.idEspecialista" class="form-select">
            <option value="">Sin especialista asignado</option>
            <option v-for="e in especialistas" :key="e.idEspecialista" :value="e.idEspecialista">
              {{ e.nombre }} · {{ e.especialidad }}
            </option>
          </select>
        </label>

        <label>
          Fecha
          <input v-model="form.fechaCita" type="date" class="form-control" />
        </label>

        <label>
          Hora
          <input v-model="form.horaCita" type="time" class="form-control" />
        </label>

        <label>
          Estado
          <select v-model="form.estado" class="form-select">
            <option v-for="estado in estadosCita" :key="estado" :value="estado">
              {{ estado }}
            </option>
          </select>
        </label>

        <label>
          Lugar
          <input v-model.trim="form.lugar" type="text" class="form-control" placeholder="Centro, refugio, videollamada..." />
        </label>

        <template v-if="form.tipoCita === 'VETERINARIA'">
          <label>
            Mascota
            <input v-model.trim="form.nombreMascota" type="text" class="form-control" />
          </label>

          <label>
            Especie
            <input v-model.trim="form.especieMascota" type="text" class="form-control" />
          </label>

          <label>
            Motivo
            <input v-model.trim="form.motivoConsulta" type="text" class="form-control" />
          </label>
        </template>

        <label class="field-full">
          Observaciones internas / respuesta al cliente
          <textarea v-model.trim="form.observaciones" class="form-control" rows="3"></textarea>
        </label>

        <div class="form-actions">
          <button type="submit" class="btn-primary" :disabled="guardando">
            {{ guardando ? 'Guardando...' : editando ? 'Actualizar cita' : 'Crear cita' }}
          </button>

          <button type="button" class="btn-outline" @click="limpiar">
            Limpiar
          </button>
        </div>
      </form>
    </section>

    <section class="toolbar">
      <input v-model="busqueda" type="search" placeholder="Buscar por cliente, mascota, especialista, email, motivo..." />

      <select v-model="filtroTipo">
        <option value="TODAS">Todos los tipos</option>
        <option value="VETERINARIA">Veterinarias</option>
        <option value="ADOPCION">Adopción</option>
      </select>

      <select v-model="filtroEstado">
        <option value="TODAS">Todos los estados</option>
        <option v-for="estado in estadosCita" :key="estado" :value="estado">
          {{ estado }}
        </option>
      </select>

      <button type="button" class="btn-outline" @click="limpiarFiltros">
        Limpiar filtros
      </button>
    </section>

    <div v-if="cargando" class="empty-state">
      Cargando citas...
    </div>

    <div v-else-if="citasFiltradas.length === 0" class="empty-state">
      No hay citas que coincidan con los filtros.
    </div>

    <section v-else class="citas-grid">
      <article v-for="cita in citasFiltradas" :key="cita.idCita" class="cita-card">
        <div class="cita-top">
          <div>
            <span class="tipo-pill">{{ cita.tipoCita }}</span>
            <h3>#{{ cita.idCita }} · {{ cita.tipoCita === 'VETERINARIA' ? cita.nombreMascota : cita.nombreAnimal }}</h3>
            <p>{{ cita.nombreUsuario }} · {{ cita.emailUsuario }}</p>
          </div>

          <span :class="['estado', claseEstado(cita.estado)]">
            {{ cita.estado }}
          </span>
        </div>

        <div class="cita-info">
          <div><span>Fecha</span><strong>{{ formatearFecha(cita.fechaCita) }}</strong></div>
          <div><span>Especialista</span><strong>{{ cita.nombreEspecialista }}</strong></div>
          <div><span>Motivo</span><strong>{{ cita.motivoConsulta || cita.estadoSolicitud || 'Cita de adopción' }}</strong></div>
          <div><span>Contacto</span><strong>{{ cita.telefonoUsuario || 'Sin teléfono' }}</strong></div>
        </div>

        <div v-if="cita.tipoCita === 'VETERINARIA'" class="pet-box">
          <strong>Datos de mascota</strong>
          <p>
            {{ cita.especieMascota || 'Especie no indicada' }} ·
            {{ cita.edadMascota || 'Edad no indicada' }} ·
            {{ cita.pesoMascota || 'Peso no indicado' }}
          </p>
          <p v-if="cita.sintomas"><b>Síntomas:</b> {{ cita.sintomas }}</p>
          <p v-if="cita.historialMedico"><b>Historial:</b> {{ cita.historialMedico }}</p>
        </div>

        <p v-if="cita.observaciones" class="observaciones">{{ cita.observaciones }}</p>

        <div class="quick-actions">
          <button class="btn-mini warning" @click="cambiarEstadoRapido(cita, 'PROGRAMADA')">Programar</button>
          <button class="btn-mini success" @click="cambiarEstadoRapido(cita, 'COMPLETADA')">Completar</button>
          <button class="btn-mini danger" @click="cambiarEstadoRapido(cita, 'CANCELADA')">Cancelar</button>
        </div>

        <div class="cita-actions">
          <button type="button" class="btn-outline" @click="verDetalle(cita)">Ver detalle</button>
          <button type="button" class="btn-outline" @click="editar(cita)">Editar</button>
          <button type="button" class="btn-danger" :disabled="eliminando === cita.idCita" @click="borrar(cita)">
            {{ eliminando === cita.idCita ? 'Eliminando...' : 'Eliminar' }}
          </button>
        </div>
      </article>
    </section>

    <div v-if="detalle" class="detail-panel">
      <div class="detail-card">
        <div class="detail-head">
          <div>
            <span>Detalle de petición</span>
            <h2>Cita #{{ detalle.idCita }}</h2>
          </div>
          <button class="btn-outline" @click="detalle = null">Cerrar</button>
        </div>

        <div class="detail-grid">
          <div><span>Tipo</span><strong>{{ detalle.tipoCita }}</strong></div>
          <div><span>Estado</span><strong>{{ detalle.estado }}</strong></div>
          <div><span>Cliente</span><strong>{{ detalle.nombreUsuario }}</strong></div>
          <div><span>Email</span><strong>{{ detalle.emailUsuario }}</strong></div>
          <div><span>Teléfono</span><strong>{{ detalle.telefonoUsuario || 'No indicado' }}</strong></div>
          <div><span>Especialista</span><strong>{{ detalle.nombreEspecialista }} · {{ detalle.especialidad }}</strong></div>
          <div><span>Fecha</span><strong>{{ formatearFecha(detalle.fechaCita) }}</strong></div>
          <div><span>Lugar</span><strong>{{ detalle.lugar || 'No indicado' }}</strong></div>
          <div><span>Mascota</span><strong>{{ detalle.nombreMascota }}</strong></div>
          <div><span>Características</span><strong>{{ detalle.especieMascota }} · {{ detalle.edadMascota }} · {{ detalle.sexoMascota }} · {{ detalle.pesoMascota }}</strong></div>
          <div class="wide"><span>Motivo</span><strong>{{ detalle.motivoConsulta || 'No indicado' }}</strong></div>
          <div class="wide"><span>Síntomas</span><strong>{{ detalle.sintomas || 'No indicado' }}</strong></div>
          <div class="wide"><span>Historial médico</span><strong>{{ detalle.historialMedico || 'No indicado' }}</strong></div>
          <div class="wide"><span>Observaciones</span><strong>{{ detalle.observaciones || 'Sin observaciones' }}</strong></div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gestion-citas {
  min-height: 100vh;
  background: #f6f8f7;
  padding: 24px;
}

.page-header,
.form-card,
.toolbar,
.cita-card,
.stat-card,
.detail-card {
  background: white;
  border-radius: 24px;
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.08);
}

.page-header {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  padding: 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
}

.page-header span {
  font-weight: 900;
  opacity: 0.9;
}

.page-header h1 {
  font-weight: 950;
  margin: 6px 0;
}

.page-header p {
  margin: 0;
  opacity: 0.95;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin: 22px 0;
}

.stat-card {
  padding: 20px;
}

.stat-card span {
  display: block;
  color: #667085;
  font-weight: 800;
}

.stat-card strong {
  display: block;
  color: #198754;
  font-size: 2rem;
  font-weight: 950;
}

.form-card {
  padding: 24px;
  margin-bottom: 22px;
}

.form-header,
.toolbar,
.detail-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.form-header h2,
.detail-head h2 {
  font-weight: 950;
  color: #111827;
}

.form-header p {
  color: #667085;
  margin: 0;
}

.cita-form {
  margin-top: 18px;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.cita-form label {
  color: #344054;
  font-weight: 800;
}

.field-full,
.form-actions {
  grid-column: span 3;
}

.form-actions {
  display: flex;
  gap: 10px;
}

.toolbar {
  padding: 18px;
  margin-bottom: 22px;
}

.toolbar input,
.toolbar select {
  border: 1px solid #d0d5dd;
  border-radius: 12px;
  padding: 10px 12px;
}

.toolbar input {
  flex: 1;
}

.citas-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.cita-card {
  padding: 20px;
}

.cita-top {
  display: flex;
  justify-content: space-between;
  gap: 14px;
}

.tipo-pill {
  display: inline-block;
  background: #eaf7ef;
  color: #198754;
  border-radius: 999px;
  padding: 5px 10px;
  font-weight: 900;
  font-size: 0.75rem;
}

.cita-top h3 {
  color: #111827;
  font-weight: 950;
  margin: 8px 0 2px;
}

.cita-top p {
  color: #667085;
  margin: 0;
}

.estado {
  height: fit-content;
  border-radius: 999px;
  padding: 7px 11px;
  font-weight: 900;
  font-size: 0.78rem;
  white-space: nowrap;
}

.estado-pendiente { background: #fef3c7; color: #92400e; }
.estado-programada { background: #dbeafe; color: #1d4ed8; }
.estado-completada { background: #dcfce7; color: #166534; }
.estado-cancelada { background: #fee2e2; color: #991b1b; }
.estado-no-asiste { background: #f1f5f9; color: #475569; }
.estado-default { background: #f1f5f9; color: #475569; }

.cita-info,
.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-top: 16px;
}

.cita-info div,
.detail-grid div {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 14px;
  padding: 12px;
}

.cita-info span,
.detail-grid span {
  display: block;
  color: #667085;
  font-size: 0.8rem;
  font-weight: 800;
  margin-bottom: 4px;
}

.cita-info strong,
.detail-grid strong {
  color: #111827;
}

.pet-box {
  background: #fff7e6;
  border-left: 4px solid #f59f00;
  border-radius: 14px;
  padding: 12px;
  margin-top: 14px;
  color: #6b4e16;
}

.pet-box p,
.observaciones {
  margin: 8px 0 0;
}

.observaciones {
  color: #667085;
}

.quick-actions,
.cita-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 14px;
}

.btn-primary,
.btn-outline,
.btn-danger,
.btn-mini {
  border: none;
  border-radius: 999px;
  padding: 9px 14px;
  font-weight: 900;
  cursor: pointer;
}

.btn-primary { background: #198754; color: white; }
.btn-outline { background: white; color: #198754; border: 1px solid #198754; }
.btn-danger { background: #dc3545; color: white; }
.btn-mini { font-size: 0.82rem; }
.btn-mini.success { background: #dcfce7; color: #166534; }
.btn-mini.warning { background: #fef3c7; color: #92400e; }
.btn-mini.danger { background: #fee2e2; color: #991b1b; }

.alert-ok,
.alert-error,
.empty-state {
  padding: 14px 16px;
  border-radius: 16px;
  margin: 18px 0;
}

.alert-ok { background: #d1e7dd; color: #0f5132; border: 1px solid #badbcc; }
.alert-error { background: #f8d7da; color: #842029; border: 1px solid #f5c2c7; }
.empty-state { background: white; color: #667085; text-align: center; box-shadow: 0 14px 34px rgba(15, 23, 42, 0.08); }

.detail-panel {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.55);
  display: grid;
  place-items: center;
  padding: 20px;
  z-index: 2000;
}

.detail-card {
  width: min(980px, 100%);
  max-height: 90vh;
  overflow-y: auto;
  padding: 24px;
}

.detail-head span {
  color: #198754;
  font-weight: 900;
}

.wide {
  grid-column: span 2;
}

@media (max-width: 950px) {
  .stats-grid,
  .citas-grid,
  .cita-form {
    grid-template-columns: 1fr;
  }

  .field-full,
  .form-actions,
  .wide {
    grid-column: span 1;
  }

  .page-header,
  .form-header,
  .toolbar,
  .detail-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .toolbar input,
  .toolbar select {
    width: 100%;
  }

  .cita-info,
  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
