<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { citaService } from '@/services/citaService'

const citas = ref([])
const bloqueos = ref([])
const agenda = ref([])
const cargando = ref(false)
const error = ref('')
const mensaje = ref('')
const diaSeleccionado = ref(null)
const slotSeleccionado = ref(null)
const semanaActiva = ref(0)
const filtroCitas = ref('')
const filtroEstado = ref('')
const nuevoBloqueo = ref({ inicio: '', fin: '', motivo: '' })
const cancelandoCita = ref(null)
const motivoCancelacion = ref('')
let refrescoTimer = null

const horasBase = ['09:00','10:00','11:00','12:00','16:00','17:00','18:00']

const construirAgendaLocal = () => {
  const hoy = new Date()
  return Array.from({ length: 14 }, (_, i) => {
    const d = new Date(hoy)
    d.setDate(hoy.getDate() + i)
    const fecha = d.toISOString().slice(0, 10)
    return {
      fecha,
      titulo: d.toLocaleDateString('es-ES', { weekday: 'short', day: '2-digit', month: '2-digit' }),
      disponibles: horasBase.length,
      slots: horasBase.map((hora) => ({
        inicio: `${fecha}T${hora}`,
        fin: `${fecha}T${String(Number(hora.slice(0, 2)) + 1).padStart(2, '0')}:00`,
        hora,
        estado: 'LIBRE',
        disponible: true
      }))
    }
  })
}

const cargar = async (silencioso = false) => {
  try {
    if (!silencioso) cargando.value = true
    error.value = ''
    const [citasResp, bloqResp] = await Promise.all([
      citaService.listarMisCitasEspecialista(),
      citaService.listarBloqueosEspecialista().catch(() => ({ data: [] }))
    ])
    citas.value = Array.isArray(citasResp.data) ? citasResp.data : []
    bloqueos.value = Array.isArray(bloqResp.data) ? bloqResp.data : []

    const especialistaId = citas.value.find((c) => c.idEspecialista)?.idEspecialista || bloqueos.value.find((b) => b.idEspecialista)?.idEspecialista
    if (especialistaId) {
      const agendaResp = await citaService.disponibilidadEspecialista(especialistaId)
      agenda.value = Array.isArray(agendaResp.data) ? agendaResp.data : []
    } else {
      agenda.value = construirAgendaLocal()
    }

    if (!diaSeleccionado.value && agenda.value.length) seleccionarDia(agenda.value[0])
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudieron cargar tus citas.'
  } finally {
    cargando.value = false
  }
}

const semanaVisible = computed(() => {
  const inicio = semanaActiva.value * 7
  return agenda.value.slice(inicio, inicio + 7)
})

const tituloSemana = computed(() => {
  if (!semanaVisible.value.length) return 'Semana'
  const primero = semanaVisible.value[0]
  const ultimo = semanaVisible.value[semanaVisible.value.length - 1]
  return `Semana ${semanaActiva.value + 1}: ${primero.titulo} - ${ultimo.titulo}`
})

const pendientes = computed(() => citas.value.filter(c => ['SOLICITADA','PENDIENTE'].includes(String(c.estado || '').toUpperCase())))
const proximas = computed(() => citas.value.filter(c => String(c.estado || '').toUpperCase() !== 'CANCELADA'))
const canceladas = computed(() => citas.value.filter(c => String(c.estado || '').toUpperCase() === 'CANCELADA'))

const citasFiltradas = computed(() => {
  const q = filtroCitas.value.trim().toLowerCase()
  const estado = filtroEstado.value
  return proximas.value.filter((c) => {
    const texto = [c.nombreUsuario, c.emailUsuario, c.nombreMascota, c.especieMascota, c.motivoConsulta, c.sintomas, c.estado]
      .filter(Boolean)
      .join(' ')
      .toLowerCase()
    const coincideTexto = !q || texto.includes(q)
    const coincideEstado = !estado || String(c.estado || '').toUpperCase() === estado
    return coincideTexto && coincideEstado
  })
})


const fechaMs = (valor) => {
  if (!valor) return NaN
  return new Date(String(valor).replace(' ', 'T')).getTime()
}

const bloqueoSeleccionado = computed(() => {
  if (!slotSeleccionado.value?.inicio || !slotSeleccionado.value?.fin) return null
  if (slotSeleccionado.value.idBloqueo) {
    return bloqueos.value.find((b) => Number(b.idBloqueo) === Number(slotSeleccionado.value.idBloqueo)) || {
      idBloqueo: slotSeleccionado.value.idBloqueo,
      inicio: slotSeleccionado.value.inicio,
      fin: slotSeleccionado.value.fin,
      motivo: slotSeleccionado.value.motivo || 'No disponible'
    }
  }
  const slotInicio = fechaMs(slotSeleccionado.value.inicio)
  const slotFin = fechaMs(slotSeleccionado.value.fin)
  return bloqueos.value.find((b) => {
    const inicio = fechaMs(b.inicio)
    const fin = fechaMs(b.fin)
    return inicio < slotFin && fin > slotInicio
  }) || null
})

const seleccionarDia = (dia) => {
  diaSeleccionado.value = dia
  const libre = dia.slots?.find((slot) => slot.disponible) || dia.slots?.[0]
  seleccionarSlot(libre, dia)
}

const seleccionarSlot = (slot, dia = diaSeleccionado.value) => {
  if (!slot) return
  diaSeleccionado.value = dia
  slotSeleccionado.value = slot
  nuevoBloqueo.value = {
    inicio: slot.inicio,
    fin: slot.fin,
    motivo: slot.estado === 'BLOQUEADA' ? 'No disponible' : 'No disponible'
  }
}

const cambiarSemana = (direccion) => {
  semanaActiva.value = Math.min(1, Math.max(0, semanaActiva.value + direccion))
  const primerDia = semanaVisible.value[0]
  if (primerDia) seleccionarDia(primerDia)
}

const slotTooltip = (slot) => {
  if (!slot) return ''
  if (slot.estado === 'RESERVADA') {
    return `Reservada ${slot.hora}. Cliente: ${slot.cliente || 'Cliente'}. Mascota: ${slot.mascota || 'Mascota'}. Motivo: ${slot.motivo || 'Sin motivo'}`
  }
  if (slot.estado === 'BLOQUEADA') {
    return `Bloqueada ${slot.hora}. No disponible para clientes.`
  }
  return `Libre ${slot.hora}. Puedes bloquear esta franja o dejarla disponible para reservas.`
}

const actualizarEstado = async (cita, estado) => {
  if (estado === 'CANCELADA') {
    abrirCancelacion(cita)
    return
  }
  try {
    mensaje.value = ''
    await citaService.cambiarEstadoEspecialista(cita.idCita, estado)
    mensaje.value = 'Cita actualizada correctamente.'
    await cargar(true)
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo actualizar la cita.'
  }
}

const abrirCancelacion = (cita) => {
  cancelandoCita.value = cita
  motivoCancelacion.value = ''
}

const cerrarCancelacion = () => {
  cancelandoCita.value = null
  motivoCancelacion.value = ''
}

const confirmarCancelacionEspecialista = async () => {
  if (!cancelandoCita.value) return
  if (motivoCancelacion.value.trim().length < 8) {
    error.value = 'Escribe un motivo de cancelación para avisar al cliente.'
    return
  }
  try {
    error.value = ''
    mensaje.value = ''
    await citaService.cambiarEstadoEspecialista(cancelandoCita.value.idCita, 'CANCELADA', motivoCancelacion.value.trim(), { motivoCancelacion: motivoCancelacion.value.trim() })
    mensaje.value = 'Cita cancelada. La hora queda libre y el cliente queda notificado.'
    cerrarCancelacion()
    await cargar(true)
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo cancelar la cita.'
  }
}

const guardarBloqueo = async () => {
  try {
    error.value = ''
    mensaje.value = ''
    await citaService.crearBloqueoEspecialista(nuevoBloqueo.value)
    mensaje.value = 'Franja bloqueada correctamente.'
    await cargar(true)
    const dia = agenda.value.find((d) => d.fecha === diaSeleccionado.value?.fecha)
    if (dia) seleccionarDia(dia)
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo guardar la disponibilidad.'
  }
}

const eliminarBloqueo = async (bloqueo) => {
  try {
    await citaService.eliminarBloqueoEspecialista(bloqueo.idBloqueo)
    mensaje.value = 'Bloqueo eliminado correctamente.'
    await cargar(true)
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo eliminar el bloqueo.'
  }
}


const eliminarBloqueoSeleccionado = async () => {
  if (!slotSeleccionado.value) return
  if (slotSeleccionado.value.estado === 'RESERVADA') {
    error.value = 'Una reserva no se desbloquea desde disponibilidad. Cancela la cita escribiendo un motivo para liberar la hora.'
    return
  }
  try {
    error.value = ''
    mensaje.value = ''
    if (bloqueoSeleccionado.value?.idBloqueo) {
      await citaService.eliminarBloqueoEspecialista(bloqueoSeleccionado.value.idBloqueo)
    } else {
      await citaService.desbloquearFranjaEspecialista({ inicio: slotSeleccionado.value.inicio, fin: slotSeleccionado.value.fin })
    }
    mensaje.value = 'Franja desbloqueada correctamente.'
    await cargar(true)
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo desbloquear la franja.'
  }
}

const formatearFecha = (f) => f ? new Date(f).toLocaleString('es-ES') : 'Sin fecha'
const formatearHora = (f) => f ? new Date(f).toLocaleTimeString('es-ES', { hour: '2-digit', minute: '2-digit' }) : ''
const formatearDia = (f) => f ? new Date(f).toLocaleDateString('es-ES', { weekday: 'long', day: '2-digit', month: 'long' }) : ''

const claseSlot = (slot) => ({
  libre: slot.estado === 'LIBRE',
  reservado: slot.estado === 'RESERVADA',
  bloqueado: slot.estado === 'BLOQUEADA',
  seleccionado: slotSeleccionado.value?.inicio === slot.inicio
})

onMounted(() => {
  cargar()
  refrescoTimer = window.setInterval(() => cargar(true), 15000)
})

onUnmounted(() => {
  if (refrescoTimer) window.clearInterval(refrescoTimer)
})
</script>

<template>
  <div class="especialista-page">
    <div class="container-fluid px-3 px-xl-4 py-4">
      <section class="hero-panel mb-4">
        <div>
          <span>Panel profesional</span>
          <h1>Calendario interactivo de citas</h1>
          <p>Gestiona dos semanas, bloquea rangos no disponibles y consulta reservas en tiempo real sin pulsar actualizar.</p>
        </div>
        <div class="live-pill"><i class="bi bi-broadcast"></i> Autoactualización activa</div>
      </section>

      <div v-if="error" class="alert alert-danger">{{ error }}</div>
      <div v-if="mensaje" class="alert alert-success">{{ mensaje }}</div>

      <section class="agenda-layout">
        <article class="card-panel calendar-main">
          <div class="calendar-toolbar">
            <div>
              <h2>Calendario</h2>
              <p>{{ tituloSemana }}</p>
            </div>
            <div class="week-actions">
              <button class="btn btn-outline-success btn-sm" :disabled="semanaActiva === 0" @click="cambiarSemana(-1)">
                <i class="bi bi-chevron-left"></i> Semana 1
              </button>
              <button class="btn btn-outline-success btn-sm" :disabled="semanaActiva === 1" @click="cambiarSemana(1)">
                Semana 2 <i class="bi bi-chevron-right"></i>
              </button>
            </div>
          </div>

          <div class="legend mb-3"><b class="dot libre"></b> Libre <b class="dot ocupada"></b> Reservada <b class="dot bloqueada"></b> Bloqueada</div>

          <div v-if="cargando" class="text-muted">Cargando agenda...</div>
          <div v-else class="week-grid">
            <section v-for="dia in semanaVisible" :key="dia.fecha" class="day-column" :class="{ activo: diaSeleccionado?.fecha === dia.fecha }">
              <button type="button" class="day-title" @click="seleccionarDia(dia)">
                <strong>{{ dia.titulo }}</strong>
                <span>{{ dia.disponibles }} libres</span>
              </button>

              <div class="slots-list">
                <button
                  v-for="slot in dia.slots"
                  :key="slot.inicio"
                  type="button"
                  class="slot"
                  :class="claseSlot(slot)"
                  :title="slotTooltip(slot)"
                  :data-tooltip="slotTooltip(slot)"
                  @click="seleccionarSlot(slot, dia)"
                >
                  <span>{{ slot.hora }}</span>
                  <small v-if="slot.estado === 'RESERVADA'">{{ slot.cliente || 'Cliente' }}</small>
                  <small v-else-if="slot.estado === 'BLOQUEADA'">Bloqueada</small>
                  <small v-else>Libre</small>
                </button>
              </div>
            </section>
          </div>
        </article>

        <aside class="side-stack">
          <article class="card-panel block-panel">
            <h2>Bloquear disponibilidad</h2>
            <p v-if="diaSeleccionado" class="text-muted">{{ formatearDia(diaSeleccionado.fecha) }} · selecciona una hora del calendario.</p>
            <p v-else class="text-muted">Selecciona un día y una hora para preparar el bloqueo.</p>

            <div v-if="slotSeleccionado" class="selected-summary" :class="String(slotSeleccionado.estado).toLowerCase()">
              <strong>{{ slotSeleccionado.hora }}</strong>
              <span>{{ slotTooltip(slotSeleccionado) }}</span>
            </div>

            <form class="block-form" @submit.prevent="guardarBloqueo">
              <label>Desde</label>
              <input v-model="nuevoBloqueo.inicio" type="datetime-local" class="form-control form-control-sm" required />
              <label>Hasta</label>
              <input v-model="nuevoBloqueo.fin" type="datetime-local" class="form-control form-control-sm" required />
              <label>Motivo</label>
              <input v-model.trim="nuevoBloqueo.motivo" class="form-control form-control-sm" placeholder="Ej: descanso, consulta externa..." />
              <div class="block-actions-row">
                <button class="btn btn-success btn-sm" type="submit">Bloquear rango</button>
                <button
                  class="btn btn-outline-danger btn-sm"
                  type="button"
                  :disabled="!slotSeleccionado || slotSeleccionado.estado === 'RESERVADA' || (!bloqueoSeleccionado && slotSeleccionado.estado !== 'BLOQUEADA')"
                  @click="eliminarBloqueoSeleccionado"
                >
                  Desbloquear
                </button>
              </div>
            </form>

            <div class="bloqueos-list">
              <h3>Bloqueos activos</h3>
              <div v-if="bloqueos.length === 0" class="empty-box">No hay bloqueos registrados.</div>
              <div v-for="b in bloqueos" :key="b.idBloqueo" class="bloqueo">
                <div class="bloqueo-icon"><i class="bi bi-lock-fill"></i></div>
                <div class="bloqueo-body">
                  <strong>{{ formatearDia(b.inicio) }}</strong>
                  <span>{{ formatearHora(b.inicio) }} - {{ formatearHora(b.fin) }}</span>
                  <small>{{ b.motivo || 'No disponible' }}</small>
                </div>
                <button class="btn btn-sm btn-outline-danger" @click="eliminarBloqueo(b)">Desbloquear</button>
              </div>
            </div>
          </article>
        </aside>

        <article class="card-panel citas-panel">
            <div class="citas-head">
              <div>
                <h2>Citas solicitadas</h2>
                <p>{{ proximas.length }} activas · {{ pendientes.length }} pendientes</p>
              </div>
              <span class="badge bg-success">{{ citasFiltradas.length }}</span>
            </div>

            <div class="filters-grid">
              <input v-model.trim="filtroCitas" class="form-control form-control-sm" placeholder="Buscar cliente, mascota, email, motivo..." />
              <select v-model="filtroEstado" class="form-select form-select-sm">
                <option value="">Todos los estados</option>
                <option value="PROGRAMADA">Programada</option>
                <option value="SOLICITADA">Solicitada</option>
                <option value="PENDIENTE">Pendiente</option>
                <option value="COMPLETADA">Completada</option>
              </select>
            </div>

            <div v-if="cargando" class="text-muted mt-3">Cargando...</div>
            <div v-else-if="citasFiltradas.length === 0" class="empty-box mt-3">No hay citas con esos filtros.</div>
            <div v-else class="citas-scroll">
              <article v-for="c in citasFiltradas" :key="c.idCita" class="cita-card">
                <div>
                  <span class="badge bg-success">{{ c.estado || 'PROGRAMADA' }}</span>
                  <h3>{{ c.nombreMascota || 'Mascota' }} · {{ c.especieMascota || 'Sin especie' }}</h3>
                  <p><strong>Cliente:</strong> {{ c.nombreUsuario }} · {{ c.emailUsuario }}</p>
                  <p><strong>Fecha:</strong> {{ formatearFecha(c.fechaCita) }}</p>
                  <p><strong>Motivo:</strong> {{ c.motivoConsulta || c.observaciones || 'Sin motivo' }}</p>
                  <p v-if="c.sintomas"><strong>Síntomas:</strong> {{ c.sintomas }}</p>
                </div>
                <div class="actions">
                  <button class="btn btn-sm btn-success" @click="actualizarEstado(c, 'PROGRAMADA')">Aceptar</button>
                  <button class="btn btn-sm btn-outline-primary" @click="actualizarEstado(c, 'COMPLETADA')">Completar</button>
                  <button class="btn btn-sm btn-outline-danger" @click="actualizarEstado(c, 'CANCELADA')">Cancelar</button>
                </div>
              </article>
            </div>
          </article>

          <article class="card-panel canceladas-panel">
            <div class="citas-head">
              <div>
                <h2>Citas canceladas</h2>
                <p>Se conservan 24 horas con el motivo para seguimiento.</p>
              </div>
              <span class="badge bg-danger">{{ canceladas.length }}</span>
            </div>

            <div v-if="canceladas.length === 0" class="empty-box mt-3">No hay citas canceladas recientes.</div>
            <div v-else class="citas-scroll canceladas-scroll">
              <article v-for="c in canceladas" :key="c.idCita" class="cita-card cita-cancelada-card">
                <div>
                  <span class="badge bg-danger">Cancelada por {{ c.canceladaPor || 'sistema' }}</span>
                  <h3>{{ c.nombreMascota || 'Mascota' }} · {{ c.especieMascota || 'Sin especie' }}</h3>
                  <p><strong>Cliente:</strong> {{ c.nombreUsuario }} · {{ c.emailUsuario }}</p>
                  <p><strong>Fecha original:</strong> {{ formatearFecha(c.fechaCita) }}</p>
                  <p><strong>Motivo cancelación:</strong> {{ c.motivoCancelacion || c.observaciones || 'Sin motivo registrado' }}</p>
                </div>
              </article>
            </div>
          </article>
      </section>

      <div v-if="cancelandoCita" class="modal-cancelacion" @click.self="cerrarCancelacion">
        <div class="modal-cancelacion-card">
          <h2>Cancelar cita</h2>
          <p>Escribe el motivo. Se enviará una notificación y correo al cliente, y la hora quedará libre para otras reservas.</p>
          <div class="cancel-resumen">
            <strong>{{ cancelandoCita.nombreMascota || 'Mascota' }}</strong>
            <span>{{ formatearFecha(cancelandoCita.fechaCita) }}</span>
          </div>
          <textarea v-model.trim="motivoCancelacion" class="form-control" rows="4" placeholder="Motivo de la cancelación..."></textarea>
          <div class="modal-actions">
            <button class="btn btn-outline-secondary" type="button" @click="cerrarCancelacion">Volver</button>
            <button class="btn btn-danger" type="button" @click="confirmarCancelacionEspecialista">Cancelar cita y avisar</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.especialista-page{min-height:100vh;background:#f6f8f7}.hero-panel{background:linear-gradient(135deg,#198754,#20c997);color:white;border-radius:28px;padding:28px 32px;display:flex;justify-content:space-between;gap:20px;align-items:center;box-shadow:0 18px 50px rgba(25,135,84,.18)}.hero-panel span{font-weight:900;opacity:.9}.hero-panel h1{font-weight:950;margin:6px 0}.hero-panel p{margin:0;max-width:850px}.live-pill{background:rgba(255,255,255,.18);border:1px solid rgba(255,255,255,.32);border-radius:999px;padding:10px 14px;font-weight:900;white-space:nowrap}.card-panel{background:white;border-radius:24px;padding:22px;box-shadow:0 16px 40px rgba(15,23,42,.08);border:1px solid rgba(16,24,40,.05)}.card-panel h2{font-weight:950;color:#198754;margin:0}.card-panel h3{font-size:1rem;font-weight:950;color:#14532d}.agenda-layout{display:grid;grid-template-columns:minmax(0,1.45fr) minmax(360px,.55fr);grid-template-areas:"calendar side" "citas canceladas";gap:22px;align-items:start}.calendar-main{grid-area:calendar;min-height:720px}.side-stack{grid-area:side;display:grid;gap:22px;position:sticky;top:86px}.citas-panel{grid-area:citas;min-height:420px;max-height:none;overflow:hidden;display:flex;flex-direction:column}.calendar-toolbar{display:flex;justify-content:space-between;gap:16px;align-items:flex-start;margin-bottom:12px}.calendar-toolbar p,.citas-head p{margin:.2rem 0 0;color:#667085}.week-actions{display:flex;gap:8px;flex-wrap:wrap;justify-content:flex-end}.legend{color:#667085;font-weight:800}.dot{display:inline-block;width:10px;height:10px;border-radius:50%;margin-left:8px}.dot.libre{background:#d1fae5}.dot.ocupada{background:#fecaca}.dot.bloqueada{background:#fde68a}.week-grid{display:grid;grid-template-columns:repeat(7,minmax(116px,1fr));gap:10px;overflow-x:auto;padding:4px 2px 10px}.day-column{background:#f8faf9;border:1px solid #e4e7ec;border-radius:18px;padding:10px;display:grid;gap:8px;align-content:start;min-width:116px;transition:.18s ease}.day-column.activo{border-color:#198754;box-shadow:0 10px 24px rgba(25,135,84,.12)}.day-title{border:0;background:white;border-radius:14px;padding:10px;text-align:left;display:grid;gap:4px;box-shadow:0 6px 14px rgba(15,23,42,.04)}.day-title strong{text-transform:capitalize;color:#198754;font-size:.92rem}.day-title span{font-size:.75rem;color:#667085;font-weight:900}.slots-list{display:grid;gap:7px}.slot{position:relative;border:1px solid #cfe9d8;background:#ecfdf3;color:#14532d;border-radius:12px;padding:8px;text-align:left;display:grid;min-height:54px;transition:.15s ease}.slot span{font-weight:950}.slot small{font-size:.72rem;color:#667085;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.slot.reservado{background:#fee2e2;border-color:#fecaca;color:#991b1b}.slot.bloqueado{background:#fffbeb;border-color:#fde68a;color:#92400e}.slot.seleccionado{outline:3px solid rgba(25,135,84,.2);box-shadow:0 8px 20px rgba(15,23,42,.12)}.slot:hover{transform:translateY(-1px);z-index:2}.slot:hover::after{content:attr(data-tooltip);position:absolute;left:50%;bottom:calc(100% + 8px);transform:translateX(-50%);background:#111827;color:white;border-radius:12px;padding:9px 10px;font-size:.76rem;line-height:1.25;width:240px;max-width:70vw;box-shadow:0 12px 28px rgba(0,0,0,.2);pointer-events:none;white-space:normal}.block-panel{max-height:720px;overflow:hidden;display:flex;flex-direction:column}.selected-summary{border-radius:16px;padding:12px;margin:10px 0;background:#ecfdf3;border:1px solid #bbf7d0;display:grid;gap:4px}.selected-summary.reservada{background:#fee2e2;border-color:#fecaca;color:#991b1b}.selected-summary.bloqueada{background:#fffbeb;border-color:#fde68a;color:#92400e}.selected-summary span{font-size:.86rem;color:#667085}.block-form{display:grid;gap:8px}.block-form label{font-size:.78rem;font-weight:900;color:#198754}.block-actions-row{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:4px}.bloqueos-list{margin-top:14px;overflow:auto;padding-right:4px}.bloqueo,.empty-box{background:#f8faf9;border-radius:16px;padding:12px;margin-top:10px}.bloqueo{display:grid;grid-template-columns:auto 1fr auto;align-items:center;gap:10px;border:1px solid #e6f4ea}.bloqueo-icon{width:36px;height:36px;border-radius:12px;background:#fffbeb;color:#92400e;display:grid;place-items:center}.bloqueo-body{display:grid;gap:2px;min-width:0}.bloqueo-body strong{color:#14532d;text-transform:capitalize}.bloqueo span,.bloqueo small{color:#667085}.citas-head{display:flex;justify-content:space-between;gap:12px;align-items:flex-start}.filters-grid{display:grid;grid-template-columns:minmax(260px,1.4fr) minmax(180px,.45fr);gap:10px;margin-top:14px}.citas-scroll{overflow:auto;margin-top:12px;padding-right:4px;max-height:520px;display:grid;grid-template-columns:repeat(auto-fill,minmax(320px,1fr));gap:12px}.cita-card{border:1px solid #e4e7ec;border-radius:18px;padding:15px;display:grid;gap:10px;background:#fff;margin:0}.cita-card h3{font-weight:900;margin:.5rem 0}.cita-card p{margin:.25rem 0;color:#475467}.actions{display:flex;flex-wrap:wrap;gap:8px}.canceladas-panel{grid-area:canceladas;min-height:420px;overflow:hidden;display:flex;flex-direction:column}.cita-cancelada-card{background:#fff7f7;border-color:#fecaca}.canceladas-scroll{max-height:520px}.modal-cancelacion{position:fixed;inset:0;background:rgba(15,23,42,.48);z-index:2000;display:grid;place-items:center;padding:20px}.modal-cancelacion-card{background:white;border-radius:24px;padding:24px;width:min(560px,96vw);box-shadow:0 24px 70px rgba(0,0,0,.28)}.modal-cancelacion-card h2{font-weight:950;color:#dc3545}.cancel-resumen{background:#f8faf9;border-radius:16px;padding:12px;margin:12px 0;display:grid}.modal-actions{display:flex;justify-content:flex-end;gap:10px;margin-top:14px;flex-wrap:wrap}@media(max-width:1200px){.agenda-layout{grid-template-columns:1fr;grid-template-areas:"calendar" "side" "citas" "canceladas"}.side-stack{position:static}.calendar-main{min-height:auto}.block-panel{max-height:620px}}@media(max-width:992px){.hero-panel{flex-direction:column;align-items:flex-start}.week-grid{grid-template-columns:repeat(7,minmax(130px,1fr))}.calendar-toolbar{flex-direction:column}.week-actions{justify-content:flex-start}.citas-scroll{grid-template-columns:1fr}}@media(max-width:768px){.card-panel{padding:18px}.hero-panel{padding:24px}.filters-grid{grid-template-columns:1fr}.week-grid{grid-template-columns:repeat(7,minmax(124px,1fr))}.live-pill{white-space:normal}.block-actions-row{grid-template-columns:1fr}.bloqueo{grid-template-columns:1fr}.bloqueo-icon{display:none}}
</style>
