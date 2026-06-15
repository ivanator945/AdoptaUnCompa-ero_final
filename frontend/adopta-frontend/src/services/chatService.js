import api, { getTokenSesion } from './api'

let stompClient = null
let conectado = false

function normalizarUrl(url = '') {
  const u = String(url || '')
  if (!u) return ''
  if (u.startsWith('http')) return u
  if (u.startsWith('/uploads')) return `${api.defaults.baseURL || ''}${u}`
  return u
}

export const chatService = {
  async conectar({ onGeneral, onPrivado, onNotificacion, onEscribiendo } = {}) {
    try {
      if (typeof globalThis.global === 'undefined') {
        globalThis.global = globalThis
      }

      const SockJSImport = await import('sockjs-client')
      const StompImport = await import('stompjs')

      const SockJS = SockJSImport.default || SockJSImport
      const Stomp = StompImport.default || StompImport

      const socket = new SockJS(`${api.defaults.baseURL || ''}/chat`)
      stompClient = Stomp.over(socket)

      if (stompClient.debug) {
        stompClient.debug = () => {}
      }

      stompClient.connect(
        {},
        () => {
          conectado = true

          stompClient.subscribe('/topic/foro/general', (msg) => {
            const body = JSON.parse(msg.body)
            if (body?.tipoEvento) {
              onGeneral?.(body.mensaje, { reemplazar: body.tipoEvento !== 'MENSAJE_ELIMINADO', tipoEvento: body.tipoEvento })
            } else {
              onGeneral?.(body)
            }
          })

          stompClient.subscribe('/topic/foro/escribiendo', (msg) => {
            onEscribiendo?.(JSON.parse(msg.body))
          })

          this.me().then((resp) => {
            const id = resp.data?.idUsuario

            if (id) {
              stompClient.subscribe(`/topic/foro/privado/${id}`, (msg) => {
                onPrivado?.(JSON.parse(msg.body))
              })

              stompClient.subscribe(`/topic/foro/notificacion/${id}`, (msg) => {
                onNotificacion?.(JSON.parse(msg.body))
              })

              stompClient.subscribe(`/topic/foro/escribiendo/${id}`, (msg) => {
                onEscribiendo?.(JSON.parse(msg.body))
              })

              stompClient.subscribe(`/topic/foro/soporte/U:${id}`, (msg) => {
                onPrivado?.(JSON.parse(msg.body))
              })

              stompClient.subscribe('/topic/foro/admin/soporte', (msg) => {
                onNotificacion?.({
                  tipo: 'SOPORTE_ADMIN',
                  deNombre: 'Comunidad',
                  mensaje: 'Nueva consulta de soporte',
                  data: JSON.parse(msg.body)
                })
              })
            }
          }).catch(() => {})
        },
        () => {
          conectado = false
        }
      )
    } catch {
      conectado = false
    }
  },

  desconectar() {
    try {
      if (stompClient && conectado) {
        stompClient.disconnect(() => {})
      }
    } catch {
      // silencio
    } finally {
      conectado = false
      stompClient = null
    }
  },

  estaConectado() {
    return conectado
  },

  escribiendo(nombre, idDestinatario = null) {
    try {
      if (!stompClient || !conectado) return

      stompClient.send('/app/foro/escribiendo', {}, JSON.stringify({
        nombre,
        sala: idDestinatario ? 'PRIVADO' : 'GENERAL',
        idDestinatario
      }))
    } catch {
      // silencio
    }
  },

  me() {
    return api.get('/api/foro/me')
  },

  listarGeneral() {
    return api.get('/api/foro/general')
  },


  validarAlias(alias, visitanteKey, visitanteAvatar = '') {
    return api.post('/api/foro/visitantes/validar', {
      alias,
      visitanteKey,
      visitanteAvatar
    })
  },

  enviarGeneral(data) {
    return api.post('/api/foro/general', data)
  },

  reportar(idMensaje) {
    return api.put(`/api/foro/mensajes/${Number(idMensaje)}/reportar`)
  },

  votar(idMensaje, opcion) {
    return api.post(`/api/foro/mensajes/${Number(idMensaje)}/votar`, {
      opcion: Number(opcion)
    })
  },

  reaccionar(idMensaje, reaccion, alias = '', visitanteKey = '') {
    return api.post(`/api/foro/mensajes/${Number(idMensaje)}/reaccion`, {
      reaccion,
      alias,
      visitanteKey
    })
  },

  editarMensaje(idMensaje, mensaje, alias = '', visitanteKey = '') {
    return api.put(`/api/foro/mensajes/${Number(idMensaje)}`, {
      mensaje,
      alias,
      visitanteKey
    })
  },

  eliminarMensaje(idMensaje, alias = '', visitanteKey = '') {
    return api.delete(`/api/foro/mensajes/${Number(idMensaje)}`, {
      data: { alias, visitanteKey }
    })
  },


  async previsualizarArchivo(url) {
    const destino = normalizarUrl(url)
    if (!destino) throw new Error('Archivo no disponible')

    const headers = {}
    const token = getTokenSesion()
    if (token) headers.Authorization = `Bearer ${token}`

    const response = await fetch(destino, {
      method: 'GET',
      headers,
      cache: 'no-store',
      credentials: 'omit'
    })

    if (!response.ok) {
      throw new Error(response.status === 401 ? 'No tienes permiso para previsualizar este PDF.' : 'No se pudo cargar el PDF.')
    }

    const blob = await response.blob()
    const tipo = blob.type || 'application/pdf'
    return URL.createObjectURL(tipo === 'application/pdf' ? blob : new Blob([blob], { type: 'application/pdf' }))
  },

  subirArchivo(archivo, sala = '') {
    const formData = new FormData()
    formData.append('archivo', archivo)
    const params = sala ? { sala } : undefined
    return api.post('/api/foro/upload', formData, { params })
  },

  adminLimpiarGeneral() {
    return api.delete('/api/foro/admin/general/limpiar')
  },


  actualizarPerfil(data) {
    return api.put('/api/foro/perfil', data)
  },

  bloqueados() {
    return api.get('/api/foro/privado/bloqueados')
  },

  bloquearUsuario(idUsuario) {
    return api.post(`/api/foro/privado/bloquear/${Number(idUsuario)}`)
  },

  desbloquearUsuario(idUsuario) {
    return api.delete(`/api/foro/privado/bloquear/${Number(idUsuario)}`)
  },

  eliminarConversacion(idUsuario) {
    return api.delete(`/api/foro/privado/conversacion/${Number(idUsuario)}`)
  },

  usuarios() {
    return api.get('/api/foro/usuarios')
  },

  conversaciones() {
    return api.get('/api/foro/privado/conversaciones')
  },

  listarPrivado(idUsuario) {
    return api.get(`/api/foro/privado/${Number(idUsuario)}`)
  },

  enviarPrivado(idUsuario, data) {
    return api.post(`/api/foro/privado/${Number(idUsuario)}`, data)
  },

  listarSoporte(alias = '', visitanteKey = '') {
    const params = {}
    if (alias) params.alias = alias
    if (visitanteKey) params.visitanteKey = visitanteKey
    return api.get('/api/foro/soporte', { params })
  },

  enviarSoporte(data) {
    return api.post('/api/foro/soporte', data)
  },

  solicitudesPrivado() {
    return api.get('/api/foro/privado/solicitudes')
  },

  solicitarPrivado(idUsuario) {
    return api.post(`/api/foro/privado/solicitudes/${Number(idUsuario)}`)
  },

  aceptarSolicitudPrivado(idSolicitud) {
    return api.put(`/api/foro/privado/solicitudes/${Number(idSolicitud)}/aceptar`)
  },

  rechazarSolicitudPrivado(idSolicitud) {
    return api.put(`/api/foro/privado/solicitudes/${Number(idSolicitud)}/rechazar`)
  },

  adminMensajes(params = {}) {
    return api.get('/api/foro/admin/mensajes', {
      params
    })
  },

  adminStats() {
    return api.get('/api/foro/admin/stats')
  },

  adminOcultar(idMensaje, oculto) {
    return api.put(`/api/foro/admin/mensajes/${Number(idMensaje)}/oculto`, {
      oculto: Boolean(oculto)
    })
  },

  adminEliminar(idMensaje) {
    return api.delete(`/api/foro/admin/mensajes/${Number(idMensaje)}`)
  },

  adminSoporteConversaciones() {
    return api.get('/api/foro/admin/soporte/conversaciones')
  },

  adminSoporteMensajes(key) {
    return api.get(`/api/foro/admin/soporte/${encodeURIComponent(key)}`)
  },

  adminResponderSoporte(key, data) {
    return api.post(`/api/foro/admin/soporte/${encodeURIComponent(key)}/responder`, data)
  },

  adminCambiarEstadoSoporte(key, estado) {
    return api.put(`/api/foro/admin/soporte/${encodeURIComponent(key)}/estado`, { estado })
  },

  adminEliminarTicketSoporte(key) {
    return api.delete(`/api/foro/admin/soporte/${encodeURIComponent(key)}`)
  },

  normalizarUrl
}

export default chatService
