<script setup>
import { computed, onMounted, ref } from 'vue'
import { chatService } from '@/services/chatService'


const textoEditado = (m = {}) => {
  const editor = String(m?.editadoPor || '').trim()
  if (!editor) return 'Editado'
  return editor.toLowerCase().includes('admin') ? 'Editado por administrador' : `Editado por ${editor}`
}

const mensajes = ref([])
const stats = ref({
  total: 0,
  general: 0,
  privados: 0,
  soporte: 0,
  reportados: 0,
  ocultos: 0
})

const cargando = ref(false)
const error = ref('')
const mensajeOk = ref('')
const soporteConversaciones = ref([])
const soporteMensajes = ref([])
const soporteSeleccionado = ref(null)
const respuestaSoporte = ref('')
const soporteRespuestaA = ref(null)
const soporteEditandoId = ref(null)
const soporteEditandoTexto = ref('')

const filtros = ref({
  sala: '',
  q: '',
  ocultos: '',
  reportados: false
})

const cargarStats = async () => {
  try {
    const resp = await chatService.adminStats()
    stats.value = resp.data || stats.value
  } catch {
    // silencio
  }
}

const cargarMensajes = async () => {
  try {
    cargando.value = true
    error.value = ''

    const params = {}

    if (filtros.value.sala) params.sala = filtros.value.sala
    if (filtros.value.q) params.q = filtros.value.q
    if (filtros.value.ocultos !== '') params.ocultos = filtros.value.ocultos === 'true'
    if (filtros.value.reportados) params.reportados = true

    const resp = await chatService.adminMensajes(params)
    mensajes.value = Array.isArray(resp.data) ? resp.data : []

    await cargarStats()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo cargar la comunidad.'
  } finally {
    cargando.value = false
  }
}

const cargarSoporteAdmin = async () => {
  try {
    const resp = await chatService.adminSoporteConversaciones()
    soporteConversaciones.value = Array.isArray(resp.data) ? resp.data : []
    if (!soporteSeleccionado.value && soporteConversaciones.value.length) {
      soporteSeleccionado.value = soporteConversaciones.value[0]
      await cargarMensajesSoporte(soporteSeleccionado.value)
    }
  } catch {
    soporteConversaciones.value = []
  }
}

const cargarMensajesSoporte = async (conv) => {
  if (!conv?.soporteKey) return
  soporteSeleccionado.value = conv
  const resp = await chatService.adminSoporteMensajes(conv.soporteKey)
  soporteMensajes.value = Array.isArray(resp.data) ? resp.data : []
}

const responderSoporte = async () => {
  if (!soporteSeleccionado.value?.soporteKey || !respuestaSoporte.value.trim()) return
  try {
    await chatService.adminResponderSoporte(soporteSeleccionado.value.soporteKey, {
      mensaje: respuestaSoporte.value.trim(),
      tipo: 'TEXTO',
      respondeAId: soporteRespuestaA.value?.idMensaje || null
    })
    respuestaSoporte.value = ''
    soporteRespuestaA.value = null
    await cargarMensajesSoporte(soporteSeleccionado.value)
    await cargarSoporteAdmin()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo responder soporte.'
  }
}


const resumenSoporte = (m) => String(m?.mensaje || m?.adjuntoNombre || m?.tipo || 'Mensaje').slice(0, 180)

const responderMensajeSoporte = (m) => {
  soporteRespuestaA.value = {
    idMensaje: m.idMensaje,
    autor: m.autor || m.aliasVisitante || 'Usuario',
    texto: resumenSoporte(m)
  }
}

const cancelarRespuestaSoporte = () => {
  soporteRespuestaA.value = null
}

const reportarMensajeSoporte = async (m) => {
  try {
    await chatService.reportar(m.idMensaje)
    mensajeOk.value = 'Mensaje reportado para revisión.'
    await cargarMensajesSoporte(soporteSeleccionado.value)
    await cargarStats()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo reportar el mensaje.'
  }
}

const editarMensajeSoporte = (m) => {
  soporteEditandoId.value = m.idMensaje
  soporteEditandoTexto.value = m.mensaje || ''
}

const cancelarEdicionSoporte = () => {
  soporteEditandoId.value = null
  soporteEditandoTexto.value = ''
}

const guardarEdicionSoporte = async (m) => {
  if (!soporteEditandoTexto.value.trim()) return
  try {
    await chatService.editarMensaje(m.idMensaje, soporteEditandoTexto.value.trim())
    cancelarEdicionSoporte()
    mensajeOk.value = 'Mensaje editado correctamente.'
    await cargarMensajesSoporte(soporteSeleccionado.value)
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo editar el mensaje.'
  }
}

const eliminarMensajeSoporte = async (m) => {
  if (!confirm('¿Eliminar este mensaje de soporte?')) return
  try {
    await chatService.eliminarMensaje(m.idMensaje)
    mensajeOk.value = 'Mensaje eliminado.'
    await cargarMensajesSoporte(soporteSeleccionado.value)
    await cargarSoporteAdmin()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo eliminar el mensaje.'
  }
}


const cambiarEstadoSoporte = async (estado) => {
  if (!soporteSeleccionado.value?.soporteKey) return
  try {
    await chatService.adminCambiarEstadoSoporte(soporteSeleccionado.value.soporteKey, estado)
    mensajeOk.value = estado === 'CONCLUIDO' ? 'Ticket marcado como concluido.' : 'Ticket reabierto.'
    await cargarSoporteAdmin()
    if (soporteSeleccionado.value?.soporteKey) await cargarMensajesSoporte(soporteSeleccionado.value)
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo cambiar el estado del ticket.'
  }
}

const eliminarTicket = async () => {
  if (!soporteSeleccionado.value?.soporteKey) return
  if (!confirm('¿Eliminar definitivamente este ticket de soporte?')) return
  try {
    await chatService.adminEliminarTicketSoporte(soporteSeleccionado.value.soporteKey)
    mensajeOk.value = 'Ticket eliminado correctamente.'
    soporteSeleccionado.value = null
    soporteMensajes.value = []
    await cargarSoporteAdmin()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo eliminar el ticket.'
  }
}

onMounted(async () => {
  await cargarMensajes()
  await cargarSoporteAdmin()
})

const mensajesFiltrados = computed(() => mensajes.value)

const cambiarOculto = async (m) => {
  try {
    await chatService.adminOcultar(m.idMensaje, !m.oculto)
    mensajeOk.value = !m.oculto ? 'Mensaje ocultado.' : 'Mensaje restaurado.'
    await cargarMensajes()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo cambiar el estado.'
  }
}

const eliminar = async (m) => {
  const ok = confirm('¿Eliminar definitivamente este mensaje?')

  if (!ok) return

  try {
    await chatService.adminEliminar(m.idMensaje)
    mensajeOk.value = 'Mensaje eliminado.'
    await cargarMensajes()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo eliminar.'
  }
}

const limpiarFiltros = () => {
  filtros.value = {
    sala: '',
    q: '',
    ocultos: '',
    reportados: false
  }

  cargarMensajes()
}

const esImagen = (m) => ['IMAGEN', 'GIF'].includes(String(m.tipo || '').toUpperCase()) && m.adjuntoUrl
const esArchivo = (m) => String(m.tipo || '').toUpperCase() === 'ARCHIVO' && m.adjuntoUrl
const urlAdjunto = (url) => chatService.normalizarUrl(url)

const avataresComunidad = ['🐶','🐱','🐰','🐦','🐹','🐾','🦊','🐼','🐨','🦁','🐯','🐸']

const esEmojiAvatar = (valor) => {
  const v = String(valor || '').trim()
  return avataresComunidad.includes(v) || /^[\p{Emoji_Presentation}\p{Extended_Pictographic}](?:\uFE0F)?$/u.test(v)
}

const avatarEmojiLegacy = (valor) => {
  const v = String(valor || '').toLowerCase()
  if (!v) return ''
  if (v.includes('perro')) return '🐶'
  if (v.includes('gato')) return '🐱'
  if (v.includes('conejo')) return '🐰'
  if (v.includes('ave') || v.includes('pajaro') || v.includes('pájaro')) return '🐦'
  if (v.includes('hamster') || v.includes('hámster')) return '🐹'
  return ''
}

const avatarUrl = (valor) => {
  const v = String(valor || '').trim()
  if (!v || esEmojiAvatar(v) || v.startsWith('/img/avatars/')) return ''
  if (v.startsWith('/uploads')) return `http://localhost:8080${v}`
  if (v.startsWith('uploads/')) return `http://localhost:8080/${v}`
  return v.startsWith('http') || v.startsWith('data:image') ? v : ''
}

const avatarMarca = (item, fallback = '🐾') => {
  const foto = item?.fotoPerfil || item?.autorAvatar || item?.avatar || ''
  if (esEmojiAvatar(foto)) return foto
  const legacy = avatarEmojiLegacy(foto)
  if (legacy) return legacy
  const nombre = String(item?.autor || item?.aliasVisitante || item?.nombre || '').trim()
  return nombre ? nombre.charAt(0).toUpperCase() : fallback
}


const fecha = (valor) => {
  if (!valor) return 'Sin fecha'
  return new Date(valor).toLocaleString('es-ES')
}
</script>

<template>
  <div class="gestion-comunidad-page">
    <div class="container py-4">

      <section class="admin-hero mb-4">
        <div>
          <span>Moderación</span>

          <h1>
            Gestión de Comunidad Patitas
          </h1>

          <p>
            Revisa mensajes generales y privados, reportes, contenido multimedia,
            encuestas y conversaciones que necesiten moderación.
          </p>
        </div>

        <button
          type="button"
          class="btn btn-light fw-bold"
          @click="cargarMensajes"
        >
          Actualizar
        </button>
      </section>

      <div v-if="error" class="alert alert-danger">
        {{ error }}
      </div>

      <div v-if="mensajeOk" class="alert alert-success">
        {{ mensajeOk }}
      </div>

      <div class="row g-3 mb-4">
        <div class="col-md-2">
          <div class="stat-card">
            <span>Total</span>
            <strong>{{ stats.total }}</strong>
          </div>
        </div>

        <div class="col-md-2">
          <div class="stat-card">
            <span>General</span>
            <strong>{{ stats.general }}</strong>
          </div>
        </div>

        <div class="col-md-2">
          <div class="stat-card muted">
            <span>Privados</span>
            <strong>Privados</strong>
          </div>
        </div>

        <div class="col-md-2">
          <div class="stat-card">
            <span>Soporte</span>
            <strong>{{ stats.soporte || 0 }}</strong>
          </div>
        </div>

        <div class="col-md-2">
          <div class="stat-card danger">
            <span>Reportados</span>
            <strong>{{ stats.reportados }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card muted">
            <span>Ocultos</span>
            <strong>{{ stats.ocultos }}</strong>
          </div>
        </div>
      </div>

      <section class="comunidad-admin-board">
        <div class="board-column general-column">
          <div class="section-title-row">
            <div>
              <h2>Chat general</h2>
              <p>Modera mensajes públicos, reportes, encuestas e imágenes. Los privados no se muestran por privacidad.</p>
            </div>
            <button type="button" class="btn btn-outline-success" @click="cargarMensajes">Actualizar</button>
          </div>

          <section class="filters-card compact mb-3">
            <input v-model.trim="filtros.q" type="text" class="form-control" placeholder="Buscar en general..." @keyup.enter="cargarMensajes" />
            <select v-model="filtros.ocultos" class="form-select">
              <option value="">Visibles y ocultos</option>
              <option value="false">Solo visibles</option>
              <option value="true">Solo ocultos</option>
            </select>
            <label class="check-filter"><input v-model="filtros.reportados" type="checkbox" /> Reportados</label>
            <button type="button" class="btn btn-success" @click="filtros.sala='GENERAL'; cargarMensajes()">Filtrar</button>
          </section>

          <div v-if="cargando" class="alert alert-info">Cargando mensajes...</div>
          <div v-else-if="mensajesFiltrados.length === 0" class="empty-card">No hay mensajes generales.</div>
          <div v-else class="moderation-list board-list">
            <article v-for="m in mensajesFiltrados.filter(x => x.sala === 'GENERAL')" :key="m.idMensaje" class="mod-card" :class="{ oculto: m.oculto, reportado: m.reportado }">
              <div class="mod-head"><div><span class="badge bg-success">General</span><span v-if="m.reportado" class="badge bg-danger ms-1">Reportado · {{ m.reportes || 0 }}</span><span v-if="m.oculto" class="badge bg-secondary ms-1">Oculto</span><span v-if="m.editado" class="badge bg-info text-dark ms-1">{{ textoEditado(m) }}</span></div><small>{{ fecha(m.fecha) }}</small></div>
              <div class="mod-grid single"><div class="mod-author-cell"><span class="mod-avatar"><img v-if="avatarUrl(m.fotoPerfil)" :src="avatarUrl(m.fotoPerfil)" alt="Avatar" /><span v-else>{{ avatarMarca(m, '🐾') }}</span></span><div><h2>{{ m.autor || m.aliasVisitante || 'Visitante' }}</h2><p class="text-muted mb-1">{{ m.tipoAutor }}</p></div></div><div><p v-if="m.mensaje" class="mensaje-preview">{{ m.mensaje }}</p><img v-if="esImagen(m)" :src="urlAdjunto(m.adjuntoUrl)" class="mod-img" alt="Adjunto" /><div v-if="m.encuesta" class="poll-admin"><strong>{{ m.encuesta.pregunta }}</strong><div v-for="(op, index) in m.encuesta.opciones" :key="index">{{ op.texto }} · {{ op.votos || 0 }} votos</div></div></div></div>
              <div class="actions"><button type="button" class="btn btn-sm" :class="m.oculto ? 'btn-outline-success' : 'btn-outline-warning'" @click="cambiarOculto(m)">{{ m.oculto ? 'Restaurar' : 'Ocultar' }}</button><button type="button" class="btn btn-sm btn-outline-danger" @click="eliminar(m)">Eliminar</button></div>
            </article>
          </div>
        </div>

        <div id="soporte-patitas" class="board-column support-column">
          <div class="section-title-row">
            <div>
              <h2>Soporte Patitas</h2>
              <p>Gestiona tickets por usuario/visitante y etiquetas. Puedes concluir, reabrir o eliminar tickets.</p>
            </div>
            <button type="button" class="btn btn-outline-success" @click="cargarSoporteAdmin">Actualizar</button>
          </div>

          <div class="support-admin-grid pro">
            <aside class="support-conversations">
              <button v-for="c in soporteConversaciones" :key="c.soporteKey" type="button" :class="{ active: soporteSeleccionado?.soporteKey === c.soporteKey }" @click="cargarMensajesSoporte(c)">
                <strong>{{ c.nombre || 'Consulta' }}</strong>
                <small>{{ c.etiqueta || 'General' }} · {{ c.estado || 'ABIERTO' }}</small>
                <small>{{ c.total }} mensajes · {{ fecha(c.ultimaFecha) }}</small>
              </button>
            </aside>

            <div class="support-thread">
              <div v-if="!soporteSeleccionado" class="empty-card small-empty">Selecciona un ticket.</div>
              <template v-else>
                <div class="ticket-toolbar">
                  <strong>{{ soporteSeleccionado.nombre || 'Consulta' }}</strong>
                  <div>
                    <button class="btn btn-sm btn-outline-success" @click="cambiarEstadoSoporte('CONCLUIDO')">Concluir</button>
                    <button class="btn btn-sm btn-outline-secondary" @click="cambiarEstadoSoporte('ABIERTO')">Reabrir</button>
                    <button class="btn btn-sm btn-outline-danger" @click="eliminarTicket">Eliminar ticket</button>
                  </div>
                </div>
                <div class="support-messages">
                  <article v-for="m in soporteMensajes" :key="m.idMensaje" class="support-message" :class="{ reportado: m.reportado }">
                    <div class="support-message-head">
                      <span class="support-author"><span class="mod-avatar small"><img v-if="avatarUrl(m.fotoPerfil)" :src="avatarUrl(m.fotoPerfil)" alt="Avatar" /><span v-else>{{ avatarMarca(m, '🐾') }}</span></span><strong>{{ m.autor || m.aliasVisitante || 'Usuario' }}</strong></span>
                      <span class="edited-meta"><small>{{ fecha(m.fecha) }}</small><small v-if="m.editado" class="edited-badge">{{ textoEditado(m) }}</small></span>
                    </div>
                    <div v-if="m.respondeAId" class="reply-preview admin-reply-preview">
                      <strong>Responde a {{ m.respuestaAutor || 'un mensaje' }}</strong>
                      <span>{{ m.respuestaTexto || 'Mensaje anterior' }}</span>
                    </div>
                    <p v-if="m.mensaje">{{ m.mensaje }}</p>
                    <img v-if="esImagen(m)" :src="urlAdjunto(m.adjuntoUrl)" class="mod-img support-img" alt="Adjunto soporte" />
                    <div v-if="soporteEditandoId === m.idMensaje" class="support-edit-box">
                      <textarea v-model="soporteEditandoTexto" class="form-control" rows="2"></textarea>
                      <div class="actions inline-actions">
                        <button type="button" class="btn btn-sm btn-success" @click="guardarEdicionSoporte(m)">Guardar</button>
                        <button type="button" class="btn btn-sm btn-outline-secondary" @click="cancelarEdicionSoporte">Cancelar</button>
                      </div>
                    </div>
                    <div class="actions support-message-actions">
                      <button type="button" class="btn btn-sm btn-outline-danger" @click="reportarMensajeSoporte(m)">Reportar</button>
                      <button type="button" class="btn btn-sm btn-outline-success" @click="responderMensajeSoporte(m)">Responder</button>
                      <button type="button" class="btn btn-sm btn-outline-primary" @click="editarMensajeSoporte(m)">Editar</button>
                      <button type="button" class="btn btn-sm btn-outline-danger" @click="eliminarMensajeSoporte(m)">Eliminar</button>
                    </div>
                  </article>
                </div>
                <div class="support-reply">
                  <div v-if="soporteRespuestaA" class="reply-compose admin-support-compose">
                    <div><strong>Respondiendo a {{ soporteRespuestaA.autor }}</strong><span>{{ soporteRespuestaA.texto }}</span></div>
                    <button type="button" @click="cancelarRespuestaSoporte">✕</button>
                  </div>
                  <textarea v-model="respuestaSoporte" class="form-control" rows="2" placeholder="Responder como Soporte Patitas..."></textarea>
                  <button class="btn btn-success" @click="responderSoporte">Responder</button>
                </div>
              </template>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.gestion-comunidad-page {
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
  gap: 22px;
  align-items: center;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.admin-hero span {
  font-weight: 900;
  opacity: 0.9;
}

.admin-hero h1 {
  font-weight: 950;
}

.admin-hero p {
  max-width: 760px;
  margin: 0;
}

.stat-card,
.filters-card,
.empty-card,
.mod-card {
  background: white;
  border-radius: 22px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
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
  color: #198754;
  font-size: 2rem;
  font-weight: 950;
}

.stat-card.danger strong {
  color: #dc3545;
}

.stat-card.muted strong {
  color: #667085;
}

.filters-card {
  padding: 18px;
  display: grid;
  grid-template-columns: 1fr 170px 180px 130px auto auto;
  gap: 10px;
  align-items: center;
}

.check-filter {
  display: flex;
  gap: 8px;
  align-items: center;
  color: #667085;
  font-weight: 800;
}

.empty-card {
  text-align: center;
  padding: 36px;
  color: #667085;
}

.moderation-list {
  display: grid;
  gap: 14px;
}

.mod-card {
  padding: 20px;
  border: 1px solid transparent;
}

.mod-card.reportado {
  border-color: rgba(220, 53, 69, 0.35);
}

.mod-card.oculto {
  opacity: 0.72;
}

.mod-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid #edf0f2;
  padding-bottom: 12px;
  margin-bottom: 14px;
}

.mod-grid {
  display: grid;
  grid-template-columns: 260px 1fr;
  gap: 20px;
}

.mod-grid h2 {
  color: #198754;
  font-weight: 950;
  font-size: 1.15rem;
}

.mensaje-preview {
  white-space: pre-wrap;
  background: #f8faf9;
  border-radius: 16px;
  padding: 14px;
}

.mod-img {
  max-width: 280px;
  max-height: 180px;
  object-fit: contain;
  border-radius: 16px;
  background: #111827;
}

.archivo-link {
  display: inline-block;
  color: #198754;
  font-weight: 900;
}

.poll-admin {
  background: #f8faf9;
  border-radius: 16px;
  padding: 14px;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}


.mod-author-cell{display:flex;align-items:center;gap:12px}.mod-avatar{width:42px;height:42px;border-radius:999px;background:#eaf7ef;color:#198754;display:inline-grid;place-items:center;overflow:hidden;font-size:1.25rem;font-weight:950;flex:0 0 auto}.mod-avatar.small{width:32px;height:32px;font-size:1rem}.mod-avatar img{width:100%;height:100%;object-fit:cover}.support-author{display:inline-flex;align-items:center;gap:8px;min-width:0}.support-author strong{min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}

@media (max-width: 992px) {
  .admin-hero,
  .mod-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .filters-card,
  .mod-grid {
    grid-template-columns: 1fr;
  }
}
.support-admin-card{background:white;border-radius:24px;padding:22px;box-shadow:0 12px 30px rgba(15,23,42,.07)}.support-admin-head{display:flex;justify-content:space-between;gap:16px;align-items:center;margin-bottom:16px}.support-admin-head h2{color:#198754;font-weight:950}.support-admin-head p{margin:0;color:#667085}.support-admin-grid{display:grid;grid-template-columns:280px 1fr;gap:16px;min-height:760px}.support-conversations{display:grid;gap:8px;align-content:start;max-height:760px;overflow-y:auto;padding-right:4px}.support-conversations button{border:1px solid #e4e7ec;background:#f8faf9;border-radius:16px;padding:12px;text-align:left}.support-conversations button.active{background:#eaf7ef;border-color:#198754}.support-conversations strong,.support-conversations small{display:block}.support-thread{border:1px solid #e4e7ec;border-radius:18px;overflow:hidden;display:flex;flex-direction:column;min-height:760px}.support-messages{height:620px;max-height:620px;overflow-y:auto;padding:14px;background:#f8faf9;flex:1}.support-message{background:white;border:1px solid #e4e7ec;border-radius:14px;padding:10px;margin-bottom:8px}.support-message strong{color:#198754}.support-message p{margin:4px 0}.support-reply{display:grid;grid-template-columns:1fr auto;gap:8px;padding:12px;border-top:1px solid #e4e7ec}.support-reply .reply-compose{grid-column:1/-1}.support-message.reportado{border-color:rgba(220,53,69,.45)}.support-message-head{display:flex;justify-content:space-between;gap:10px;align-items:center}.support-message-actions{justify-content:flex-start;flex-wrap:wrap;margin-top:10px}.support-edit-box{display:grid;gap:8px;margin-top:10px}.inline-actions{justify-content:flex-start;margin-top:0}.support-img{max-width:220px}.admin-reply-preview{background:#eef7f1;border-left:4px solid #198754;border-radius:12px;padding:8px 10px;margin:8px 0;display:grid}.admin-support-compose{background:#eef7f1;border:1px solid #cfe9d8;border-radius:14px;padding:10px;display:flex;justify-content:space-between;gap:10px}.admin-support-compose div{display:grid}.admin-support-compose span{color:#667085;font-size:.88rem}.small-empty{box-shadow:none;border-radius:0}@media(max-width:992px){.support-admin-grid{grid-template-columns:1fr}.support-reply{grid-template-columns:1fr}}

.comunidad-admin-board{display:grid;grid-template-columns:1fr 1fr;gap:20px;align-items:start}.board-column{background:white;border-radius:24px;padding:18px;box-shadow:0 12px 30px rgba(15,23,42,.07)}.section-title-row{display:flex;justify-content:space-between;gap:14px;align-items:flex-start;margin-bottom:14px}.section-title-row h2{color:#198754;font-weight:950}.section-title-row p{color:#667085;margin:0}.filters-card.compact{grid-template-columns:1fr 160px 120px auto;box-shadow:none;border:1px solid #e4e7ec}.board-list{max-height:760px;overflow-y:auto;padding-right:4px}.mod-grid.single{grid-template-columns:180px 1fr}.support-admin-grid.pro{grid-template-columns:230px 1fr}.ticket-toolbar{display:flex;justify-content:space-between;gap:10px;align-items:center;padding:12px;border-bottom:1px solid #e4e7ec;background:#fff}.ticket-toolbar strong{color:#198754}@media(max-width:1200px){.comunidad-admin-board{grid-template-columns:1fr}.support-admin-grid.pro{grid-template-columns:1fr}.filters-card.compact{grid-template-columns:1fr}}


.edited-meta{display:inline-flex;gap:6px;align-items:center;flex-wrap:wrap}.edited-badge{background:#e0f2fe;color:#075985;border:1px solid #bae6fd;border-radius:999px;padding:2px 8px;font-weight:900;font-size:.72rem}.edited-badge::before{content:"✎ ";}
</style>
