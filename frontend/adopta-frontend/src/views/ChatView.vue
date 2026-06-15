<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { authStore } from '@/stores/auth'
import { chatService } from '@/services/chatService'
import PdfPreviewSeguro from '@/components/PdfPreviewSeguro.vue'
import { validarContenidoVisible } from '@/utils/contentSecurity'

const route = useRoute()
const router = useRouter()

const mensajes = ref([])
const usuarios = ref([])
const conversaciones = ref([])
const privadoMensajes = ref([])
const usuarioActual = ref({ autenticado: false })
const solicitudes = ref({ recibidas: [], enviadas: [], pendientes: 0 })

const texto = ref('')
const alias = ref(sessionStorage.getItem('comunidad-alias') || '')
const aliasBloqueado = ref(Boolean(sessionStorage.getItem('comunidad-alias-bloqueado') === '1' && alias.value.trim()))
const normalizarAvatarVisitanteInicial = (valor = '') => {
  const v = String(valor || '').trim().toLowerCase()
  if (!v) return '🐶'
  if (v.includes('perro')) return '🐶'
  if (v.includes('gato')) return '🐱'
  if (v.includes('conejo')) return '🐰'
  if (v.includes('pajaro') || v.includes('pájaro')) return '🐦'
  if (v.includes('hamster') || v.includes('hámster')) return '🐹'
  if (v.includes('huella')) return '🐾'
  return valor
}
const visitanteAvatar = ref(normalizarAvatarVisitanteInicial(sessionStorage.getItem('comunidad-visitante-avatar')))
const avataresVisitante = ['🐶','🐱','🐰','🐦','🐹','🐾','🦊','🐼','🐨','🦁','🐯','🐸']
const avataresComunidad = avataresVisitante
const archivo = ref(null)
const gifUrl = ref('')
const modoMensaje = ref('TEXTO')
const menuAbierto = ref('')

const privadoTexto = ref('')
const privadoArchivo = ref(null)
const usuarioPrivado = ref(null)
const solicitudPrivadoEstado = ref('')

const soporteMensajes = ref([])
const soporteTexto = ref('')
const soporteArchivo = ref(null)
const soporteConversaciones = ref([])
const soporteSeleccionado = ref(null)
const soporteRespuesta = ref('')
const soporteEtiqueta = ref('General')
const soporteFase = ref('inicio')
const soporteSugerencias = ref([])
const soporteBotEscribiendo = ref(false)
const soporteContactarHumano = ref(false)
const soporteBotMensajes = ref([])
const soportePreguntaRapida = ref('')
const soporteRespuestaA = ref(null)
const soporteAsistenteMinimizado = ref(false)
const avisoVista = ref('')
const perfilDetalle = ref(null)

const bloqueados = ref([])
const perfilComunidad = ref({ nombrePublico: '', fotoPerfil: '', biografia: '' })
const perfilArchivo = ref(null)

const visitanteKey = (() => {
  const existente = sessionStorage.getItem('comunidad-visitante-key')
  if (existente) return existente
  const nuevo = `v-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`
  sessionStorage.setItem('comunidad-visitante-key', nuevo)
  return nuevo
})()

const editandoId = ref(null)
const editandoTexto = ref('')
const respuestaGeneral = ref(null)
const respuestaPrivado = ref(null)
const reaccionCustom = ref('')
const reaccionesExtra = ref(JSON.parse(localStorage.getItem('comunidad-reacciones-extra') || '[]'))
const reaccionesUsuario = ref(JSON.parse(sessionStorage.getItem('comunidad-reacciones-usuario') || '{}'))

const cargando = ref(true)
const enviando = ref(false)
const error = ref('')
const tab = ref('general')

const escribiendo = ref('')
const escribiendoTimer = ref(null)
const notificacionesPrivadas = ref(0)
const notificacionesSoporte = ref(0)
const toastPrivado = ref(null)
const toastTimer = ref(null)

const gifBusqueda = ref('perros gatos')
const gifCargando = ref(false)
const gifs = ref([])
const stickers = ref([])

const encuesta = ref({ pregunta: '', opciones: ['', ''] })

const emojis = ['😀','😂','😊','😍','🥰','😮','😢','👏','🙏','✨','✅','🔥','💚','🐾','🐶','🐱','🦴','🏡','❤️','👍','👎']
const reaccionesRapidas = ['👍', '❤️', '😂', '😮', '😢', '👎', '🐾', '🔥', '🥰', '👏', '🙏', '✅', '💚', '🦴', '🎉', '🙌', '😆', '😡', '🤔', '⭐', '💯']
const stickersRapidos = [
  '🐶 Gracias por ayudar',
  '🐱 Necesito consejo',
  '🐾 Qué bonito',
  '🏡 Buscando hogar',
  '💚 Mucho ánimo',
  '🦴 Patitas felices'
]
const gifsFallback = [
  'https://media.giphy.com/media/MDJ9IbxxvDUQM/giphy.gif',
  'https://media.giphy.com/media/3oriO0OEd9QIDdllqo/giphy.gif',
  'https://media.giphy.com/media/13CoXDiaCcCoyk/giphy.gif',
  'https://media.giphy.com/media/JIX9t2j0ZTN9S/giphy.gif',
  'https://media.giphy.com/media/mlvseq9yvZhba/giphy.gif',
  'https://media.giphy.com/media/26xBI73gWquCBBCDe/giphy.gif'
]


const textoEditado = (m = {}) => {
  const editor = String(m?.editadoPor || '').trim()
  if (!editor) return 'Editado'
  return editor.toLowerCase().includes('admin') ? 'Editado por administrador' : `Editado por ${editor}`
}

const palabrasObscenas = ['puta','puto','mierda','gilipollas','imbecil','imbécil','idiota','subnormal','cabron','cabrón','zorra','maricon','maricón','retrasado','retrasada','tonto','tonta']
const escaparRegex = (valor = '') => String(valor).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
const censurarObscenidades = (valor = '') => {
  let textoLimpio = String(valor || '')
  palabrasObscenas.forEach((palabra) => {
    const patron = new RegExp(`(^|[^\\p{L}\\p{N}])${escaparRegex(palabra)}(?=$|[^\\p{L}\\p{N}])`, 'giu')
    textoLimpio = textoLimpio.replace(patron, (match, prefijo = '') => `${prefijo}****`)
  })
  return textoLimpio
}

const prepararTextoChat = (valor = '', campo = 'mensaje') => {
  const texto = String(valor || '').trim()
  if (!texto) return ''

  if (esProfesionalActual.value) {
    const error = validarContenidoVisible({ [campo]: texto })
    if (error) {
      mostrarAviso(error)
      return null
    }
    return texto
  }

  return censurarObscenidades(texto)
}

let intervaloGeneral = null
let intervaloPrivado = null
let intervaloSolicitudes = null

const autenticado = computed(() => Boolean(usuarioActual.value?.autenticado || authStore.state.autenticado))
const totalCampana = computed(() => Number(solicitudes.value?.pendientes || 0) + Number(notificacionesPrivadas.value || 0))
const todasReacciones = computed(() => [...new Set([...reaccionesRapidas, ...reaccionesExtra.value])])
const esAdminActual = computed(() => Boolean(usuarioActual.value?.esAdmin || (typeof authStore.esAdmin === 'function' && authStore.esAdmin())))

const nombrePublico = computed(() => {
  if (usuarioActual.value?.nombrePublico) return usuarioActual.value.nombrePublico
  if (usuarioActual.value?.nombre) return usuarioActual.value.nombre
  if (typeof authStore.esAdmin === 'function' && authStore.esAdmin()) return 'Admin'
  return alias.value || 'Visitante'
})

const normalizarIdentidad = (valor = '') => String(valor || '').trim().toLowerCase()
const esMensajePropio = (mensaje = {}) => {
  const idActual = Number(usuarioActual.value?.idUsuario)
  const ids = [mensaje.idUsuario, mensaje.deIdUsuario, mensaje.idAutor, mensaje.ultimoIdUsuario]
    .map((v) => Number(v))
    .filter((v) => Number.isFinite(v) && v > 0)
  if (idActual && ids.includes(idActual)) return true

  const emailActual = normalizarIdentidad(usuarioActual.value?.email || authStore.state.email)
  const emails = [mensaje.email, mensaje.usuarioEmail, mensaje.autorEmail, mensaje.deEmail]
    .map(normalizarIdentidad)
    .filter(Boolean)
  if (emailActual && emails.includes(emailActual)) return true

  const nombresActuales = [usuarioActual.value?.nombrePublico, usuarioActual.value?.nombre, authStore.state.nombre, nombrePublico.value]
    .map(normalizarIdentidad)
    .filter(Boolean)
  const nombresMensaje = [mensaje.autor, mensaje.usuarioNombre, mensaje.deNombre, mensaje.ultimoAutor]
    .map(normalizarIdentidad)
    .filter(Boolean)
  return nombresMensaje.some((nombre) => nombresActuales.includes(nombre))
}

const aliasValido = computed(() => validarNombreLocal(alias.value))
const visitanteGeneralFijado = computed(() => autenticado.value || (aliasBloqueado.value && aliasValido.value.ok && alias.value.trim()))
const puedeEnviarGeneral = computed(() => visitanteGeneralFijado.value)
const mensajesOrdenados = computed(() => [...mensajes.value].sort((a, b) => new Date(a.fecha || 0) - new Date(b.fecha || 0)))
const privadoOrdenado = computed(() => [...privadoMensajes.value].sort((a, b) => new Date(a.fecha || 0) - new Date(b.fecha || 0)))
const solicitudesPendientes = computed(() => (solicitudes.value.recibidas || []).filter((s) => s.estado === 'PENDIENTE'))
const fechaConversacionUsuario = (idUsuario) => {
  const conv = conversaciones.value.find((c) => Number(c.idUsuario) === Number(idUsuario))
  return conv?.ultimaFecha ? new Date(conv.ultimaFecha).getTime() || 0 : 0
}

const esUsuarioProfesional = (u = {}) => Boolean(u.esEspecialista || /especialista|veterinario/i.test(String(u.tipo || '')))
const esEspecialistaActual = computed(() => Boolean(usuarioActual.value?.esEspecialista || (typeof authStore.esEspecialista === 'function' && authStore.esEspecialista())))
const esProfesionalActual = computed(() => Boolean(esAdminActual.value || esEspecialistaActual.value || /especialista|veterinario/i.test(String(usuarioActual.value?.tipo || usuarioActual.value?.rol || ''))))

const usuariosClientes = computed(() => [...usuarios.value]
  .filter((u) => {
    if (u.meBloqueo) return false
    if (esAdminActual.value) return esUsuarioProfesional(u)
    if (esEspecialistaActual.value) return Boolean(u.esSoporte || u.esAdmin || /soporte/i.test(String(u.tipo || '')))
    return !u.esSoporte && !u.esAdmin && !esUsuarioProfesional(u)
  })
  .sort((a, b) => {
    const fechaDiff = fechaConversacionUsuario(b.idUsuario) - fechaConversacionUsuario(a.idUsuario)
    if (fechaDiff !== 0) return fechaDiff
    return String(a.nombre || '').localeCompare(String(b.nombre || ''), 'es')
  })
)


watch(() => route.fullPath, async () => {
  if (route.query.soporte === '1') { tab.value = 'soporte'; notificacionesSoporte.value = 0; await cargarSoporte().catch(() => {}) }
  if (route.query.tab) tab.value = String(route.query.tab)
  await abrirPrivadoDesdeRuta()
})

watch(() => route.hash, () => {
  enfocarNombreVisitanteDesdeHash()
})

watch(tab, async (valor) => {
  if (valor === 'soporte' && !esAdminActual.value && soporteBotMensajes.value.length === 0) {
    await nextTick()
    iniciarAyudaSoporte()
  }
})

watch(alias, (valor, anterior) => {
  if (aliasBloqueado.value) {
    const guardado = sessionStorage.getItem('comunidad-alias') || anterior || ''
    if (valor !== guardado) alias.value = guardado
    return
  }
  const limpio = limpiarNombreVisitante(valor).slice(0, 40)
  if (limpio !== valor) alias.value = limpio
})

watch(visitanteAvatar, (valor) => {
  sessionStorage.setItem('comunidad-visitante-avatar', valor || '🐾')
})

const enfocarNombreVisitanteDesdeHash = async () => {
  if (route.hash !== '#nombre-visitante') return
  tab.value = 'general'
  await nextTick()
  const el = document.getElementById('nombre-visitante')
  if (el) {
    el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    const input = el.querySelector('input')
    if (input && !input.disabled) input.focus()
  }
}

const abrirSoporte = async () => {
  tab.value = 'soporte'
  notificacionesSoporte.value = 0
  await cargarSoporte().catch(() => {})
}

const abrirPrivados = () => {
  tab.value = 'privado'
  notificacionesPrivadas.value = 0
}

const abrirToast = () => {
  const tipo = String(toastPrivado.value?.tipo || '')
  if (tipo.includes('SOPORTE')) {
    abrirSoporte()
  } else if (tipo.includes('SOLICITUD')) {
    tab.value = 'solicitudes'
  } else {
    const id = toastPrivado.value?.deIdUsuario || toastPrivado.value?.idUsuario
    if (id) {
      router.push(`/comunidad?tab=privado&user=${id}`)
    } else {
      abrirPrivados()
    }
  }
  toastPrivado.value = null
}

const cargarInicial = async () => {
  try {
    cargando.value = true
    error.value = ''

    const [meResp, genResp] = await Promise.all([
      chatService.me().catch(() => ({ data: { autenticado: false } })),
      chatService.listarGeneral().catch(() => ({ data: [] }))
    ])

    usuarioActual.value = meResp.data || { autenticado: false }
    mensajes.value = Array.isArray(genResp.data) ? genResp.data : []

    if (autenticado.value) {
      perfilComunidad.value = {
        nombrePublico: usuarioActual.value?.nombrePublico || usuarioActual.value?.nombre || '',
        fotoPerfil: usuarioActual.value?.fotoPerfil || '',
        biografia: usuarioActual.value?.biografia || ''
      }
      await Promise.all([cargarUsuarios(), cargarConversaciones(), cargarSolicitudes(), cargarBloqueados()])
    }

    gifs.value = gifsFallback
    stickers.value = gifsFallback
    if (tab.value === 'soporte') await cargarSoporte().catch(() => {})
    await nextTick()
    bajarScroll()
  } catch (e) {
    error.value = e?.mensajeSeguro || 'No se pudo cargar la comunidad.'
  } finally {
    cargando.value = false
  }
}

const conectarTiempoReal = async () => {
  await chatService.conectar({
    onGeneral: (mensaje, opciones = {}) => {
      if (opciones.tipoEvento === 'CHAT_GENERAL_LIMPIADO') {
        mensajes.value = []
        mostrarAviso('El chat general ha sido limpiado por administración.')
        return
      }
      if (opciones.reemplazar) reemplazarMensaje(mensaje)
      else agregarMensajeGeneral(mensaje)
    },
    onPrivado: (mensaje) => {
      const propio = esMensajePropio(mensaje)
      if (String(mensaje?.sala || '') === 'SOPORTE') {
        if (tab.value === 'soporte') cargarSoporte().catch(() => {})
        else if (!propio) {
          notificacionesSoporte.value += 1
          toastPrivado.value = { tipo: 'SOPORTE', deNombre: 'Soporte Patitas', mensaje: 'Tienes una respuesta nueva en soporte' }
          clearTimeout(toastTimer.value)
          toastTimer.value = setTimeout(() => { toastPrivado.value = null }, 6500)
        }
        return
      }
      if (usuarioPrivado.value && perteneceConversacion(mensaje, usuarioPrivado.value.idUsuario)) {
        const existe = privadoMensajes.value.some((m) => Number(m.idMensaje) === Number(mensaje.idMensaje))
        existe ? reemplazarMensajePrivado(mensaje) : agregarMensajePrivado(mensaje)
      } else if (!propio) {
        notificacionesPrivadas.value += 1
        toastPrivado.value = { tipo: 'PRIVADO', deIdUsuario: mensaje?.idUsuario, deNombre: mensaje?.autor || mensaje?.usuarioNombre || 'Usuario', mensaje: mensaje?.mensaje || 'Nuevo mensaje privado' }
        clearTimeout(toastTimer.value)
        toastTimer.value = setTimeout(() => { toastPrivado.value = null }, 7000)
      }
      cargarConversaciones()
    },
    onNotificacion: (notificacion) => {
      if (esMensajePropio(notificacion)) return
      const tipo = String(notificacion?.tipo || '')
      if (tipo.includes('SOLICITUD_PRIVADO')) {
        cargarSolicitudes()
      } else if (tipo.includes('SOPORTE')) {
        if (tab.value === 'soporte') cargarSoporte().catch(() => {})
        else notificacionesSoporte.value += 1
      } else {
        notificacionesPrivadas.value += 1
      }
      toastPrivado.value = notificacion
      clearTimeout(toastTimer.value)
      toastTimer.value = setTimeout(() => { toastPrivado.value = null }, 6500)
    },
    onEscribiendo: (evento) => {
      if (!evento?.nombre || evento.nombre === nombrePublico.value) return
      escribiendo.value = `${evento.nombre} está escribiendo...`
      clearTimeout(escribiendoTimer.value)
      escribiendoTimer.value = setTimeout(() => { escribiendo.value = '' }, 2500)
    }
  })
}

const iniciarPolling = () => {
  intervaloGeneral = setInterval(async () => {
    if (tab.value !== 'general') return
    try {
      const resp = await chatService.listarGeneral()
      mensajes.value = Array.isArray(resp.data) ? resp.data : []
    } catch {}
  }, 6000)

  intervaloPrivado = setInterval(async () => {
    if (!autenticado.value) return
    try {
      await cargarConversaciones()
      if (tab.value === 'privado' && usuarioPrivado.value && solicitudPrivadoEstado.value === 'ACEPTADA') {
        await cargarPrivado(usuarioPrivado.value, false)
      }
    } catch {}
  }, 7000)

  intervaloSolicitudes = setInterval(async () => {
    if (autenticado.value) await cargarSolicitudes().catch(() => {})
    if (tab.value === 'soporte') await cargarSoporte().catch(() => {})
  }, 10000)
}

onMounted(async () => {
  if (route.query.soporte === '1') { tab.value = 'soporte'; notificacionesSoporte.value = 0 }
  if (route.query.tab) tab.value = String(route.query.tab)
  await cargarInicial()
  await abrirPrivadoDesdeRuta()
  await enfocarNombreVisitanteDesdeHash()
  await conectarTiempoReal()
  iniciarPolling()
})

onBeforeUnmount(() => {
  chatService.desconectar()
  clearInterval(intervaloGeneral)
  clearInterval(intervaloPrivado)
  clearInterval(intervaloSolicitudes)
  clearTimeout(escribiendoTimer.value)
  clearTimeout(toastTimer.value)
})

const cargarUsuarios = async () => {
  try {
    const resp = await chatService.usuarios()
    usuarios.value = Array.isArray(resp.data) ? resp.data : []
  } catch { usuarios.value = [] }
}

const cargarConversaciones = async () => {
  try {
    const resp = await chatService.conversaciones()
    conversaciones.value = Array.isArray(resp.data) ? resp.data : []
  } catch { conversaciones.value = [] }
}

const cargarSolicitudes = async () => {
  if (!autenticado.value) return
  const resp = await chatService.solicitudesPrivado()
  solicitudes.value = resp.data || { recibidas: [], enviadas: [], pendientes: 0 }
}

const cargarBloqueados = async () => {
  if (!autenticado.value) {
    bloqueados.value = []
    return
  }

  const resp = await chatService.bloqueados()
  bloqueados.value = Array.isArray(resp.data) ? resp.data : []
}

const agregarMensajeGeneral = (mensaje) => {
  if (!mensaje?.idMensaje) return
  if (!mensajes.value.some((m) => Number(m.idMensaje) === Number(mensaje.idMensaje))) {
    mensajes.value.push(mensaje)
  }
  nextTick(bajarScroll)
}

const agregarMensajePrivado = (mensaje) => {
  if (!mensaje?.idMensaje) return
  if (!privadoMensajes.value.some((m) => Number(m.idMensaje) === Number(mensaje.idMensaje))) {
    privadoMensajes.value.push(mensaje)
  }
  nextTick(bajarScrollPrivado)
}

const reemplazarMensaje = (mensaje) => {
  const index = mensajes.value.findIndex((m) => Number(m.idMensaje) === Number(mensaje.idMensaje))
  if (index >= 0) mensajes.value[index] = mensaje
}

const reemplazarMensajePrivado = (mensaje) => {
  const index = privadoMensajes.value.findIndex((m) => Number(m.idMensaje) === Number(mensaje.idMensaje))
  if (index >= 0) privadoMensajes.value[index] = mensaje
}

const perteneceConversacion = (mensaje, idUsuario) => {
  const actual = Number(usuarioActual.value?.idUsuario)
  const otro = Number(idUsuario)
  return (Number(mensaje.idUsuario) === actual && Number(mensaje.idDestinatario) === otro) ||
    (Number(mensaje.idUsuario) === otro && Number(mensaje.idDestinatario) === actual)
}

const seleccionarArchivo = (event, privado = false) => {
  if (!privado && !asegurarInteraccionGeneral()) {
    event.target.value = ''
    return
  }
  if (!seleccionarArchivoDirecto(event.target.files?.[0] || null, privado)) event.target.value = ''
}

const seleccionarSoporteArchivo = (event) => {
  if (!seleccionarSoporteArchivoDirecto(event.target.files?.[0] || null)) event.target.value = ''
}

const subirSoporteSiHayArchivo = async () => {
  if (!soporteArchivo.value) return null
  const resp = await chatService.subirArchivo(soporteArchivo.value, 'SOPORTE')
  return {
    url: resp.data?.url,
    nombre: resp.data?.nombre || soporteArchivo.value.name,
    tipo: resp.data?.tipo || (soporteArchivo.value.type?.startsWith('image/') ? (soporteArchivo.value.type.includes('gif') ? 'GIF' : 'IMAGEN') : 'ARCHIVO')
  }
}

const subirSiHayArchivo = async (privado = false) => {
  const f = privado ? privadoArchivo.value : archivo.value
  if (!f) return null
  const resp = await chatService.subirArchivo(f, privado ? 'PRIVADO' : 'GENERAL')
  return {
    url: resp.data?.url,
    nombre: resp.data?.nombre || f.name,
    tipo: resp.data?.tipo || (f.type?.startsWith('image/') ? (f.type.includes('gif') ? 'GIF' : 'IMAGEN') : 'ARCHIVO')
  }
}

const mostrarAviso = (mensaje) => {
  avisoVista.value = mensaje || ''
  if (avisoVista.value) {
    setTimeout(() => {
      if (avisoVista.value === mensaje) avisoVista.value = ''
    }, 5500)
  }
}



const limpiarChatGeneralAdmin = async () => {
  if (!esAdminActual.value) return
  if (!confirm('¿Limpiar todo el chat general? Esta acción elimina todos los mensajes generales visibles.')) return
  try {
    await chatService.adminLimpiarGeneral()
    mensajes.value = []
    mostrarAviso('Chat general limpiado correctamente.')
  } catch (e) {
    mostrarAviso(e?.response?.data?.mensaje || 'No se pudo limpiar el chat general.')
  }
}

const pedirNombreVisitanteGeneral = () => {
  mostrarAviso('Para participar en el chat general primero fija tu nombre público. Mientras tanto puedes leer la comunidad.')
  tab.value = 'general'
  nextTick(() => {
    const el = document.getElementById('nombre-visitante')
    if (el) el.scrollIntoView({ behavior: 'smooth', block: 'center' })
    const input = el?.querySelector('input')
    if (input && !input.disabled) input.focus()
  })
}

const asegurarInteraccionGeneral = () => {
  if (visitanteGeneralFijado.value) return true
  pedirNombreVisitanteGeneral()
  return false
}

const esPdfArchivo = (f) => {
  const nombre = String(f?.name || '').toLowerCase()
  const tipo = String(f?.type || '').toLowerCase()
  return tipo.includes('pdf') || nombre.endsWith('.pdf')
}

const validarArchivoChat = (f, privado = false, soporte = false) => {
  if (!f) return { ok: false, mensaje: '' }
  if (!privado && !soporte && esPdfArchivo(f)) {
    return { ok: false, mensaje: 'Por seguridad no se permite subir PDF en el chat general. Usa imagen, GIF o texto.' }
  }
  if (f.size > 8 * 1024 * 1024) {
    return { ok: false, mensaje: 'El archivo no puede superar 8MB.' }
  }
  return { ok: true, mensaje: '' }
}

const seleccionarArchivoDirecto = (f, privado = false) => {
  if (!f) {
    privado ? privadoArchivo.value = null : archivo.value = null
    return false
  }
  const validacion = validarArchivoChat(f, privado, false)
  if (!validacion.ok) {
    alert(validacion.mensaje)
    privado ? privadoArchivo.value = null : archivo.value = null
    return false
  }
  privado ? privadoArchivo.value = f : archivo.value = f
  return true
}

const seleccionarSoporteArchivoDirecto = (f) => {
  if (!f) { soporteArchivo.value = null; return false }
  const validacion = validarArchivoChat(f, false, true)
  if (!validacion.ok) { alert(validacion.mensaje); soporteArchivo.value = null; return false }
  soporteArchivo.value = f
  return true
}

const soltarArchivo = (event, privado = false) => {
  if (!privado && !asegurarInteraccionGeneral()) return
  const f = event.dataTransfer?.files?.[0] || null
  seleccionarArchivoDirecto(f, privado)
}

const soltarSoporteArchivo = (event) => {
  seleccionarSoporteArchivoDirecto(event.dataTransfer?.files?.[0] || null)
}

const bloquearAliasSesion = (nombre) => {
  const limpio = limpiarNombreVisitante(nombre).trim()
  if (!limpio) return
  alias.value = limpio
  sessionStorage.setItem('comunidad-alias', limpio)
  sessionStorage.setItem('comunidad-visitante-alias', limpio)
  sessionStorage.setItem('comunidad-alias-bloqueado', '1')
  aliasBloqueado.value = true
}

const validarAlias = async () => {
  if (autenticado.value) return true
  if (aliasBloqueado.value && alias.value.trim()) {
    sessionStorage.setItem('comunidad-visitante-alias', alias.value.trim())
    return true
  }
  const valido = validarNombreLocal(alias.value)
  if (!valido.ok) {
    mostrarAviso(valido.mensaje)
    return false
  }

  try {
    const resp = await chatService.validarAlias(alias.value.trim(), visitanteKey, visitanteAvatar.value)
    if (resp.data?.ok === false) {
      mostrarAviso(resp.data?.mensaje || 'Ese nombre no está disponible. Elige otro distinto.')
      return false
    }
  } catch (e) {
    const mensaje = e?.response?.data?.mensaje || e?.mensajeSeguro || 'No se pudo validar el nombre. Inténtalo de nuevo.'
    mostrarAviso(mensaje)
    return false
  }

  bloquearAliasSesion(alias.value)
  return true
}

const enviarGeneral = async () => {
  if (!visitanteGeneralFijado.value && !(await validarAlias())) return
  if (modoMensaje.value === 'ENCUESTA') return enviarEncuesta()
  if (!texto.value.trim() && !archivo.value && !gifUrl.value.trim()) return

  try {
    enviando.value = true
    const mensajeSeguro = prepararTextoChat(texto.value)
    if (mensajeSeguro === null) return
    const subida = await subirSiHayArchivo(false)
    const data = {
      alias: alias.value.trim(),
      visitanteKey,
      visitanteAvatar: visitanteAvatar.value,
      mensaje: mensajeSeguro,
      respondeAId: respuestaGeneral.value?.idMensaje || null,
      tipo: subida?.tipo || (modoMensaje.value === 'STICKER' ? 'STICKER' : (gifUrl.value.trim() ? 'GIF' : 'TEXTO')),
      adjuntoUrl: subida?.url || gifUrl.value.trim(),
      adjuntoNombre: subida?.nombre || ''
    }
    const resp = await chatService.enviarGeneral(data)
    agregarMensajeGeneral(resp.data)
    texto.value = ''
    respuestaGeneral.value = null
    archivo.value = null
    gifUrl.value = ''
    modoMensaje.value = 'TEXTO'
    menuAbierto.value = ''
  } catch (e) {
    mostrarAviso(e?.response?.data?.mensaje || e?.mensajeSeguro || 'No se pudo enviar el mensaje.')
  } finally { enviando.value = false }
}

const enviarEncuesta = async () => {
  if (!visitanteGeneralFijado.value && !(await validarAlias())) return
  const pregunta = String(encuesta.value.pregunta || '').trim()
  const opciones = encuesta.value.opciones.map((o) => String(o || '').trim()).filter(Boolean)
  if (!pregunta || opciones.length < 2) {
    mostrarAviso('La encuesta necesita una pregunta y al menos dos opciones.')
    return
  }
  const validacionEncuesta = validarEncuestaLocal(pregunta, opciones)
  if (!validacionEncuesta.ok) {
    mostrarAviso(validacionEncuesta.mensaje)
    return
  }
  try {
    enviando.value = true
    const resp = await chatService.enviarGeneral({
      alias: alias.value.trim(),
      visitanteKey,
      visitanteAvatar: visitanteAvatar.value,
      tipo: 'ENCUESTA',
      mensaje: '',
      encuesta: { pregunta, opciones }
    })
    agregarMensajeGeneral(resp.data)
    encuesta.value = { pregunta: '', opciones: ['', ''] }
    modoMensaje.value = 'TEXTO'
  } catch (e) {
    mostrarAviso(e?.response?.data?.mensaje || 'No se pudo crear la encuesta.')
  } finally { enviando.value = false }
}

const votar = async (mensaje, index) => {
  if (!autenticado.value && !asegurarInteraccionGeneral()) return
  try {
    const resp = await chatService.votar(mensaje.idMensaje, index)
    reemplazarMensaje(resp.data)
  } catch (e) { alert(e?.response?.data?.mensaje || 'No se pudo votar.') }
}

const registrarReaccionVisible = (r) => {
  if (!reaccionesRapidas.slice(0, 5).includes(r) && !reaccionesExtra.value.includes(r)) {
    reaccionesExtra.value.push(r)
    localStorage.setItem('comunidad-reacciones-extra', JSON.stringify(reaccionesExtra.value))
  }
}

const guardarReaccionesUsuario = () => {
  sessionStorage.setItem('comunidad-reacciones-usuario', JSON.stringify(reaccionesUsuario.value))
}

const reaccionesVisibles = (mensaje) => {
  const usadas = Object.keys(mensaje?.reacciones || {}).filter((r) => Number(mensaje?.reacciones?.[r] || 0) > 0)
  const propia = reaccionesUsuario.value?.[mensaje?.idMensaje]
  return [...new Set([...reaccionesRapidas.slice(0, 5), ...usadas, propia].filter(Boolean))].slice(0, 10)
}

const reaccionar = async (mensaje, reaccion, privado = false) => {
  if (!privado && !autenticado.value && !asegurarInteraccionGeneral()) return
  try {
    const id = String(mensaje?.idMensaje || '')
    const anterior = reaccionesUsuario.value?.[id] || ''
    registrarReaccionVisible(reaccion)
    const resp = await chatService.reaccionar(mensaje.idMensaje, reaccion, alias.value, visitanteKey)
    if (anterior === reaccion) delete reaccionesUsuario.value[id]
    else reaccionesUsuario.value[id] = reaccion
    guardarReaccionesUsuario()
    if (String(resp.data?.sala || '') === 'SOPORTE') {
      await cargarSoporte()
    } else {
      privado ? reemplazarMensajePrivado(resp.data) : reemplazarMensaje(resp.data)
    }
  } catch (e) { mostrarAviso(e?.response?.data?.mensaje || 'No se pudo guardar la reacción.') }
}

const reaccionarCustom = async (mensaje, privado = false) => {
  const r = reaccionCustom.value.trim()
  if (!r) return
  reaccionCustom.value = ''
  await reaccionar(mensaje, r, privado)
}

const reportar = async (mensaje) => {
  const sala = String(mensaje?.sala || '').toUpperCase()
  if ((!sala || sala === 'GENERAL') && !autenticado.value && !asegurarInteraccionGeneral()) return
  try {
    await chatService.reportar(mensaje.idMensaje)
    alert('Gracias. El mensaje ha sido reportado para revisión.')
  } catch { alert('No se pudo reportar el mensaje.') }
}

const resumenRespuesta = (m) => String(m?.mensaje || m?.adjuntoNombre || m?.tipo || 'Mensaje').slice(0, 180)

const responderMensaje = (m, privado = false) => {
  if (!privado && !autenticado.value && !asegurarInteraccionGeneral()) return
  const respuesta = {
    idMensaje: m.idMensaje,
    autor: nombreSeguro(m.autor, privado ? 'Usuario' : 'Visitante'),
    texto: resumenRespuesta(m)
  }
  if (privado) respuestaPrivado.value = respuesta
  else respuestaGeneral.value = respuesta
  nextTick(() => {
    const el = document.querySelector(privado ? '.private-composer textarea' : '.composer-general textarea')
    if (el) el.focus()
  })
}

const cancelarRespuesta = (privado = false) => {
  if (privado) respuestaPrivado.value = null
  else respuestaGeneral.value = null
}

const responderSoporteMensaje = (m) => {
  soporteRespuestaA.value = {
    idMensaje: m.idMensaje,
    autor: nombreSeguro(m.autor, 'Soporte'),
    texto: resumenRespuesta(m)
  }
  if (!esAdminActual.value) {
    soporteContactarHumano.value = true
    soporteAsistenteMinimizado.value = true
  }
  nextTick(() => {
    const el = document.querySelector('.support-ticket-composer textarea, .support-admin-composer textarea')
    if (el) el.focus()
  })
}

const cancelarRespuestaSoporte = () => {
  soporteRespuestaA.value = null
}

const puedeGestionarMensaje = (m) => {
  if (!m) return false
  if (autenticado.value) return Number(m.idUsuario) === Number(usuarioActual.value?.idUsuario) || esAdminActual.value
  return Boolean(aliasBloqueado.value && alias.value && m.aliasVisitante && String(m.aliasVisitante).toLowerCase() === alias.value.trim().toLowerCase() && (!m.visitanteKey || m.visitanteKey === visitanteKey))
}

const empezarEditar = (m) => {
  if (String(m?.sala || '').toUpperCase() === 'GENERAL' && !autenticado.value && !asegurarInteraccionGeneral()) return
  editandoId.value = m.idMensaje
  editandoTexto.value = m.mensaje || ''
}

const cancelarEditar = () => {
  editandoId.value = null
  editandoTexto.value = ''
}

const guardarEdicion = async (m, privado = false) => {
  if (String(m?.sala || '').toUpperCase() === 'GENERAL' && !autenticado.value && !asegurarInteraccionGeneral()) return
  try {
    const mensajeSeguro = prepararTextoChat(editandoTexto.value)
    if (mensajeSeguro === null) return
    const resp = await chatService.editarMensaje(m.idMensaje, mensajeSeguro, alias.value, visitanteKey)
    cancelarEditar()
    if (String(resp.data?.sala || '') === 'SOPORTE') await cargarSoporte()
    else privado ? reemplazarMensajePrivado(resp.data) : reemplazarMensaje(resp.data)
  } catch (e) { mostrarAviso(e?.response?.data?.mensaje || 'No se pudo editar el mensaje.') }
}

const eliminarMensaje = async (m, privado = false) => {
  if (String(m?.sala || '').toUpperCase() === 'GENERAL' && !autenticado.value && !asegurarInteraccionGeneral()) return
  if (!confirm('¿Eliminar este mensaje?')) return
  try {
    await chatService.eliminarMensaje(m.idMensaje, alias.value, visitanteKey)
    if (String(m.sala || '') === 'SOPORTE') await cargarSoporte()
    else if (privado) privadoMensajes.value = privadoMensajes.value.filter((x) => Number(x.idMensaje) !== Number(m.idMensaje))
    else mensajes.value = mensajes.value.filter((x) => Number(x.idMensaje) !== Number(m.idMensaje))
  } catch (e) { mostrarAviso(e?.response?.data?.mensaje || 'No se pudo eliminar el mensaje.') }
}

const puedeSolicitarDesdeMensaje = (m) => {
  return autenticado.value && m?.idUsuario && Number(m.idUsuario) !== Number(usuarioActual.value?.idUsuario) && !String(m.autor || '').toLowerCase().includes('soporte')
}

const solicitarPrivadoPorMensaje = async (m) => {
  await solicitarPrivado({ idUsuario: m.idUsuario, nombre: m.autor })
}

const estadoSolicitudCon = (idUsuario) => {
  const id = Number(idUsuario)
  const aceptada = [...(solicitudes.value.recibidas || []), ...(solicitudes.value.enviadas || [])]
    .find((s) => Number(s.idSolicitante) === id || Number(s.idDestinatario) === id)
  return aceptada?.estado || ''
}

const solicitarPrivado = async (usuario) => {
  try {
    const resp = await chatService.solicitarPrivado(usuario.idUsuario)
    usuarioPrivado.value = usuario
    tab.value = 'privado'
    notificacionesPrivadas.value = 0
    solicitudPrivadoEstado.value = resp.data?.estado || 'PENDIENTE'
    privadoMensajes.value = []
    await Promise.all([cargarSolicitudes(), cargarUsuarios(), cargarConversaciones()])
    mostrarAviso(resp.data?.mensaje || 'Solicitud enviada. Te he llevado al chat de esa persona.')
  } catch (e) { alert(e?.response?.data?.mensaje || 'No se pudo enviar la solicitud.') }
}

const responderSolicitud = async (solicitud, aceptar) => {
  try {
    aceptar ? await chatService.aceptarSolicitudPrivado(solicitud.idSolicitud) : await chatService.rechazarSolicitudPrivado(solicitud.idSolicitud)
    await Promise.all([cargarSolicitudes(), cargarUsuarios(), cargarConversaciones()])
  } catch (e) { alert(e?.response?.data?.mensaje || 'No se pudo responder la solicitud.') }
}

const seleccionarUsuarioPrivado = async (usuario) => {
  if (!autenticado.value) return
  usuarioPrivado.value = usuario
  tab.value = 'privado'
  notificacionesPrivadas.value = 0
  solicitudPrivadoEstado.value = usuario.estadoSolicitud || estadoSolicitudCon(usuario.idUsuario) || ''
  if (solicitudPrivadoEstado.value === 'ACEPTADA') await cargarPrivado(usuario)
  else privadoMensajes.value = []
}

const abrirPrivadoDesdeRuta = async () => {
  const idRuta = route.query.user || route.query.usuario || route.query.idUsuario
  if (!idRuta || !autenticado.value) return
  tab.value = 'privado'
  let usuario = usuarios.value.find((u) => Number(u.idUsuario) === Number(idRuta))
  if (!usuario) {
    await cargarUsuarios().catch(() => {})
    usuario = usuarios.value.find((u) => Number(u.idUsuario) === Number(idRuta))
  }
  if (usuario) await seleccionarUsuarioPrivado(usuario)
}

const cargarPrivado = async (usuario, scroll = true) => {
  if (!usuario) return
  const resp = await chatService.listarPrivado(usuario.idUsuario)
  privadoMensajes.value = Array.isArray(resp.data) ? resp.data : []
  solicitudPrivadoEstado.value = 'ACEPTADA'
  if (scroll) { await nextTick(); bajarScrollPrivado() }
}


const bloquearPrivado = async (usuario = usuarioPrivado.value) => {
  if (!usuario?.idUsuario) return
  if (!confirm(`¿Bloquear a ${usuario.nombre}? No podrá escribirte por privado.`)) return
  try {
    await chatService.bloquearUsuario(usuario.idUsuario)
    privadoMensajes.value = []
    solicitudPrivadoEstado.value = 'BLOQUEADA'
    await Promise.all([cargarUsuarios(), cargarConversaciones(), cargarBloqueados(), cargarSolicitudes()])
    alert('Usuario bloqueado correctamente.')
  } catch (e) {
    alert(e?.response?.data?.mensaje || 'No se pudo bloquear.')
  }
}

const desbloquearPrivado = async (usuario) => {
  if (!usuario?.idUsuario) return
  try {
    await chatService.desbloquearUsuario(usuario.idUsuario)
    await Promise.all([cargarUsuarios(), cargarBloqueados()])
  } catch (e) {
    alert(e?.response?.data?.mensaje || 'No se pudo desbloquear.')
  }
}

const eliminarConversacionPrivada = async () => {
  if (!usuarioPrivado.value?.idUsuario) return
  if (!confirm('¿Eliminar esta conversación privada?')) return
  try {
    await chatService.eliminarConversacion(usuarioPrivado.value.idUsuario)
    privadoMensajes.value = []
    await cargarConversaciones()
  } catch (e) {
    alert(e?.response?.data?.mensaje || 'No se pudo eliminar la conversación.')
  }
}

const elegirEmojiPerfil = (emoji) => {
  perfilComunidad.value.fotoPerfil = emoji
  perfilArchivo.value = null
}

const quitarAvatarPerfil = () => {
  perfilComunidad.value.fotoPerfil = ''
  perfilArchivo.value = null
}

const seleccionarAvatar = async (event) => {
  const f = event.target.files?.[0] || null
  if (!f) return
  if (!f.type?.startsWith('image/')) {
    alert('Selecciona una imagen válida.')
    event.target.value = ''
    return
  }
  if (f.size > 3 * 1024 * 1024) {
    alert('La foto no puede superar 3MB.')
    event.target.value = ''
    return
  }
  perfilArchivo.value = f
  const resp = await chatService.subirArchivo(f)
  perfilComunidad.value.fotoPerfil = resp.data?.url || ''
}

const guardarPerfilComunidad = async () => {
  if (!autenticado.value) return
  try {
    const resp = await chatService.actualizarPerfil({
      nombrePublico: perfilComunidad.value.nombrePublico,
      fotoPerfil: perfilComunidad.value.fotoPerfil,
      biografia: perfilComunidad.value.biografia
    })
    usuarioActual.value = {
      ...usuarioActual.value,
      nombrePublico: Object.prototype.hasOwnProperty.call(resp.data || {}, 'nombrePublico') ? (resp.data?.nombrePublico || '') : perfilComunidad.value.nombrePublico,
      fotoPerfil: Object.prototype.hasOwnProperty.call(resp.data || {}, 'fotoPerfil') ? (resp.data?.fotoPerfil || '') : perfilComunidad.value.fotoPerfil,
      biografia: Object.prototype.hasOwnProperty.call(resp.data || {}, 'biografia') ? (resp.data?.biografia || '') : perfilComunidad.value.biografia
    }
    if (authStore && typeof authStore.actualizarPerfil === 'function') {
      authStore.actualizarPerfil({
        nombre: usuarioActual.value.nombrePublico || usuarioActual.value.nombre,
        fotoPerfil: usuarioActual.value.fotoPerfil
      })
    }
    await cargarUsuarios()
    alert('Perfil de comunidad actualizado.')
  } catch (e) {
    alert(e?.response?.data?.mensaje || 'No se pudo actualizar el perfil.')
  }
}

const esEmojiAvatar = (valor) => {
  const v = String(valor || '').trim()
  return /^[\p{Emoji_Presentation}\p{Extended_Pictographic}](?:\uFE0F)?$/u.test(v)
}

const avatarEmojiLegacy = (valor) => {
  const v = String(valor || '').trim().toLowerCase()
  if (v.includes('perro')) return '🐶'
  if (v.includes('gato')) return '🐱'
  if (v.includes('conejo')) return '🐰'
  if (v.includes('pajaro') || v.includes('pájaro')) return '🐦'
  if (v.includes('hamster') || v.includes('hámster')) return '🐹'
  if (v.includes('huella')) return '🐾'
  return ''
}

const avatarUrl = (valor) => {
  const v = String(valor || '').trim()
  if (!v || esEmojiAvatar(v) || v.startsWith('/img/avatars/')) return ''
  return urlAdjunto(v)
}

const avatarMarca = (item, fallback = '🐾') => {
  const foto = String(item?.fotoPerfil || item || '').trim()
  if (esEmojiAvatar(foto)) return foto
  const legacy = avatarEmojiLegacy(foto)
  if (legacy) return legacy
  const nombre = nombreSeguro(item?.autor || item?.nombre, '')
  return nombre ? nombre.charAt(0).toUpperCase() : fallback
}

const fotoUsuario = (u) => {
  return u?.fotoPerfil ? avatarUrl(u.fotoPerfil) : ''
}

const enviarPrivado = async () => {
  if (!usuarioPrivado.value) return
  if (solicitudPrivadoEstado.value !== 'ACEPTADA') {
    alert('Primero debe aceptarse la solicitud de privado.')
    return
  }
  if (!privadoTexto.value.trim() && !privadoArchivo.value) return
  try {
    enviando.value = true
    const mensajeSeguro = prepararTextoChat(privadoTexto.value)
    if (mensajeSeguro === null) return
    const subida = await subirSiHayArchivo(true)
    const resp = await chatService.enviarPrivado(usuarioPrivado.value.idUsuario, {
      mensaje: mensajeSeguro,
      respondeAId: respuestaPrivado.value?.idMensaje || null,
      tipo: subida?.tipo || 'TEXTO',
      adjuntoUrl: subida?.url || '',
      adjuntoNombre: subida?.nombre || '',
      etiqueta: soporteEtiqueta.value || 'General'
    })
    agregarMensajePrivado(resp.data)
    privadoTexto.value = ''
    respuestaPrivado.value = null
    privadoArchivo.value = null
    cargarConversaciones().catch(() => {})
  } catch (e) { mostrarAviso(e?.response?.data?.mensaje || 'No se pudo enviar el privado.') }
  finally { enviando.value = false }
}

const cargarSoporte = async () => {
  if (esAdminActual.value) {
    const conv = await chatService.adminSoporteConversaciones().catch(() => ({ data: [] }))
    soporteConversaciones.value = Array.isArray(conv.data) ? conv.data : []
    if (!soporteSeleccionado.value && soporteConversaciones.value.length) {
      soporteSeleccionado.value = soporteConversaciones.value[0]
    }
    if (soporteSeleccionado.value?.soporteKey) {
      const resp = await chatService.adminSoporteMensajes(soporteSeleccionado.value.soporteKey)
      soporteMensajes.value = Array.isArray(resp.data) ? resp.data : []
    }
  } else {
    if (!autenticado.value && !validarNombreLocal(alias.value).ok) return
    const resp = await chatService.listarSoporte(autenticado.value ? '' : alias.value.trim(), visitanteKey)
    soporteMensajes.value = Array.isArray(resp.data) ? resp.data : []
  }
  await nextTick()
  const el = document.getElementById('soporte-mensajes')
  if (el) el.scrollTop = el.scrollHeight
}

const seleccionarSoporteConversacion = async (c) => {
  soporteSeleccionado.value = c
  await cargarSoporte()
}

const enviarSoporte = async () => {
  if (esAdminActual.value) return responderSoporteAdmin()
  soporteAsistenteMinimizado.value = true
  if (!autenticado.value && !(await validarAlias())) return
  if (!soporteTexto.value.trim() && !soporteArchivo.value) return
  try {
    enviando.value = true
    const mensajeSeguro = prepararTextoChat(soporteTexto.value)
    if (mensajeSeguro === null) return
    const subida = await subirSoporteSiHayArchivo()
    const resp = await chatService.enviarSoporte({
      alias: alias.value.trim(),
      visitanteKey,
      visitanteAvatar: visitanteAvatar.value,
      mensaje: mensajeSeguro,
      respondeAId: soporteRespuestaA.value?.idMensaje || null,
      etiqueta: soporteEtiqueta.value,
      tipo: subida?.tipo || 'TEXTO',
      adjuntoUrl: subida?.url || '',
      adjuntoNombre: subida?.nombre || ''
    })
    soporteMensajes.value.push(resp.data)
    notificacionesSoporte.value = 0
    soporteTexto.value = ''
    soporteRespuestaA.value = null
    soporteArchivo.value = null
    await nextTick(); const el = document.getElementById('soporte-mensajes'); if (el) el.scrollTop = el.scrollHeight
  } catch (e) { mostrarAviso(e?.response?.data?.mensaje || 'No se pudo enviar a soporte.') }
  finally { enviando.value = false }
}

const responderSoporteAdmin = async () => {
  if (!soporteSeleccionado.value?.soporteKey || !soporteRespuesta.value.trim()) return
  try {
    enviando.value = true
    const mensajeSeguro = prepararTextoChat(soporteRespuesta.value)
    if (mensajeSeguro === null) return
    const resp = await chatService.adminResponderSoporte(soporteSeleccionado.value.soporteKey, { mensaje: mensajeSeguro, respondeAId: soporteRespuestaA.value?.idMensaje || null, tipo: 'TEXTO' })
    soporteMensajes.value.push(resp.data)
    soporteRespuesta.value = ''
    soporteRespuestaA.value = null
    await cargarSoporte()
  } catch (e) { alert(e?.response?.data?.mensaje || 'No se pudo responder como soporte.') }
  finally { enviando.value = false }
}


const cambiarEstadoTicket = async (estado) => {
  if (!soporteSeleccionado.value?.soporteKey) return
  try {
    await chatService.adminCambiarEstadoSoporte(soporteSeleccionado.value.soporteKey, estado)
    await cargarSoporte()
  } catch (e) {
    alert(e?.response?.data?.mensaje || 'No se pudo cambiar el estado del ticket.')
  }
}

const eliminarTicketSoporte = async () => {
  if (!soporteSeleccionado.value?.soporteKey) return
  if (!confirm('¿Eliminar este ticket completo de soporte?')) return
  try {
    await chatService.adminEliminarTicketSoporte(soporteSeleccionado.value.soporteKey)
    soporteSeleccionado.value = null
    soporteMensajes.value = []
    await cargarSoporte()
  } catch (e) {
    alert(e?.response?.data?.mensaje || 'No se pudo eliminar el ticket.')
  }
}

const avisarEscribiendo = (privado = false) => chatService.escribiendo(nombrePublico.value, privado ? usuarioPrivado.value?.idUsuario : null)
const agregarEmoji = (emoji, privado = false) => privado ? privadoTexto.value += emoji : texto.value += emoji
const usarGif = (url, tipo = 'GIF') => { gifUrl.value = url; modoMensaje.value = tipo; menuAbierto.value = '' }
const usarStickerTexto = (sticker) => { texto.value += `${texto.value ? ' ' : ''}${sticker}`; menuAbierto.value = '' }

const buscarGifs = async (sticker = false) => {
  const key = import.meta.env.VITE_GIPHY_API_KEY || ''
  if (!key) {
    sticker ? stickers.value = gifsFallback : gifs.value = gifsFallback
    return
  }
  try {
    gifCargando.value = true
    const endpoint = sticker ? 'stickers' : 'gifs'
    const q = encodeURIComponent(gifBusqueda.value || 'animals')
    const url = `https://api.giphy.com/v1/${endpoint}/search?api_key=${key}&q=${q}&limit=12&rating=g&lang=es`
    const resp = await fetch(url)
    const data = await resp.json()
    const urls = (data?.data || [])
      .map((g) => g?.images?.fixed_height?.url || g?.images?.downsized_medium?.url || g?.images?.original?.url)
      .filter(Boolean)
    if (sticker) stickers.value = urls.length ? urls : gifsFallback
    else gifs.value = urls.length ? urls : gifsFallback
  } catch {
    sticker ? stickers.value = gifsFallback : gifs.value = gifsFallback
  } finally { gifCargando.value = false }
}


const sugerenciasPorEtiqueta = (etiqueta) => {
  const e = String(etiqueta || 'General').toLowerCase()
  if (e.includes('adop')) return [
    'Revisa primero el catálogo y la ficha del animal.',
    'Si ya enviaste una solicitud, mira el estado en Mis solicitudes.',
    'Si tu duda es urgente, contacta con Soporte Patitas.'
  ]
  if (e.includes('cita') || e.includes('veter')) return [
    'Puedes pedir una cita desde tu área personal.',
    'Prepara nombre, especie, edad, síntomas y disponibilidad.',
    'Si no aparece un especialista adecuado, contacta con soporte.'
  ]
  if (e.includes('tienda')) return [
    'Comprueba que has iniciado sesión antes de confirmar el pedido.',
    'Revisa stock y cantidades del carrito.',
    'Si el pedido no aparece en Mis pedidos, contacta con soporte.'
  ]
  if (e.includes('don')) return [
    'Si donaste como visitante, usa el mismo correo al crear cuenta para ver tu historial.',
    'El justificante se envía al correo indicado.',
    'Si no llegó, revisa spam o contacta con soporte.'
  ]
  return [
    'No compartas datos personales en el chat general.',
    'Puedes consultar las secciones de catálogo, citas, tienda o donaciones.',
    'Si la ayuda automática no resuelve tu duda, contacta con Soporte Patitas.'
  ]
}

const saludoSoporte = computed(() => `Hola ${nombrePublico.value}. Soy el asistente de Soporte Patitas. ¿En qué puedo ayudarte?`)

const preguntasRapidas = [
  { etiqueta: 'Adopciones', texto: 'Quiero saber cómo adoptar', clave: 'adopcion' },
  { etiqueta: 'Citas veterinarias', texto: 'Necesito ayuda con una cita veterinaria', clave: 'citas' },
  { etiqueta: 'Tienda solidaria', texto: 'Tengo dudas sobre un pedido', clave: 'tienda' },
  { etiqueta: 'Donaciones', texto: 'Tengo dudas sobre donaciones o justificantes', clave: 'donaciones' },
  { etiqueta: 'Problema técnico', texto: 'La página me da un error', clave: 'tecnico' }
]

const iniciarAyudaSoporte = async () => {
  soporteBotMensajes.value = [{ de: 'bot', texto: saludoSoporte.value }]
  soporteBotEscribiendo.value = true
  soporteContactarHumano.value = false
  soporteFase.value = 'sugerencias'
  soporteSugerencias.value = []
  setTimeout(() => {
    soporteBotEscribiendo.value = false
  }, 650)
}

const elegirPreguntaRapida = (pregunta) => {
  soporteEtiqueta.value = pregunta.etiqueta
  soportePreguntaRapida.value = pregunta.texto
  soporteBotMensajes.value.push({ de: 'usuario', texto: pregunta.texto })
  soporteBotEscribiendo.value = true
  soporteSugerencias.value = []
  setTimeout(() => {
    soporteSugerencias.value = sugerenciasPorEtiqueta(pregunta.etiqueta)
    soporteBotMensajes.value.push({
      de: 'bot',
      texto: 'Te dejo una guía rápida. Si no te soluciona el problema, puedes abrir un ticket con soporte.'
    })
    soporteBotEscribiendo.value = false
  }, 850)
}

const analizarProblemaSoporte = () => {
  const textoProblema = soporteTexto.value.trim()
  if (!textoProblema) return
  soporteBotMensajes.value.push({ de: 'usuario', texto: textoProblema })
  soporteBotEscribiendo.value = true
  const complejo = /(error|fallo|no funciona|urgente|pago|correo|pdf|cuenta|login|contrase|pedido|solicitud|cita|admin|bloquead|problema)/i.test(textoProblema) || textoProblema.length > 80
  setTimeout(() => {
    if (complejo) {
      soporteBotMensajes.value.push({
        de: 'bot',
        texto: 'Parece una consulta que necesita revisión del equipo. Puedes enviarla a Soporte Patitas y te responderán desde administración.'
      })
      soporteContactarHumano.value = true
      soporteFase.value = 'humano'
    } else {
      soporteBotMensajes.value.push({
        de: 'bot',
        texto: 'Parece una duda básica. Revisa las sugerencias de la categoría. Si no queda resuelto, abre el ticket con soporte.'
      })
      soporteSugerencias.value = sugerenciasPorEtiqueta(soporteEtiqueta.value)
    }
    soporteBotEscribiendo.value = false
  }, 900)
}

const activarContactoHumano = () => {
  soporteContactarHumano.value = true
  soporteAsistenteMinimizado.value = true
  soporteFase.value = 'humano'
}

const abrirPerfilDetalle = (item) => {
  perfilDetalle.value = {
    nombre: nombreSeguro(item?.autor || item?.nombre, 'Usuario'),
    fotoPerfil: item?.fotoPerfil || '',
    biografia: item?.biografia || item?.tipoAutor || item?.tipo || '',
    tipo: item?.tipoAutor || item?.tipo || (item?.idUsuario ? 'Usuario registrado' : 'Visitante')
  }
}

const cerrarPerfilDetalle = () => {
  perfilDetalle.value = null
}

const addOpcionEncuesta = () => { if (encuesta.value.opciones.length < 6) encuesta.value.opciones.push('') }
const quitarOpcionEncuesta = (index) => { if (encuesta.value.opciones.length > 2) encuesta.value.opciones.splice(index, 1) }
const bajarScroll = () => { const el = document.getElementById('comunidad-mensajes'); if (el) el.scrollTop = el.scrollHeight }
const bajarScrollPrivado = () => { const el = document.getElementById('privado-mensajes'); if (el) el.scrollTop = el.scrollHeight }

const esImagen = (m) => ['IMAGEN', 'GIF', 'STICKER'].includes(String(m.tipo || '').toUpperCase()) && m.adjuntoUrl
const esArchivo = (m) => String(m.tipo || '').toUpperCase() === 'ARCHIVO' && m.adjuntoUrl
const esPdf = (m) => esArchivo(m) && String(m.adjuntoNombre || m.adjuntoUrl || '').toLowerCase().includes('.pdf')
const urlAdjunto = (url) => chatService.normalizarUrl(url)

const nombreSeguro = (valor, fallback = 'Usuario') => {
  const texto = String(valor || '').trim()
  if (!texto) return fallback
  if (texto.includes('@')) return fallback
  return texto
}


const nombresVisitanteBase = [
  'Luna Patitas', 'Brisa Verde', 'Nala Huellas', 'Milo Alegre', 'Kira Amable', 'Nube Suave',
  'Toby Feliz', 'Coco Tierno', 'Mora Dulce', 'Leo Solidario', 'Sira Noble', 'Rayo Bueno',
  'Duna Clara', 'Nora Patitas', 'Bimba Noble', 'Otto Feliz', 'Tina Alegre', 'Nico Huellas'
]

const generarNombreVisitante = () => {
  if (aliasBloqueado.value) return
  const candidatos = [...nombresVisitanteBase].sort(() => Math.random() - 0.5)
  const elegido = candidatos.find((n) => validarNombreLocal(n).ok) || 'Luna Patitas'
  alias.value = elegido
  visitanteAvatar.value = avataresVisitante[Math.floor(Math.random() * avataresVisitante.length)] || '🐾'
  mostrarAviso('Te sugerimos un nombre seguro. Pulsa “Fijar nombre” para reservarlo durante esta sesión.')
}

const generarNombresVisitante = () => {
  if (aliasBloqueado.value) return []
  return [...nombresVisitanteBase].sort(() => Math.random() - 0.5).slice(0, 4)
}

const sugerenciasNombreVisitante = ref(generarNombresVisitante())
const refrescarSugerenciasVisitante = () => {
  sugerenciasNombreVisitante.value = generarNombresVisitante()
}
const usarNombreSugerido = (nombre) => {
  if (aliasBloqueado.value) return
  alias.value = limpiarNombreVisitante(nombre)
}

const limpiarNombreVisitante = (valor) => {
  return String(valor || '')
    .normalize('NFC')
    .replace(/[^\p{L}ÁÉÍÓÚÜÑáéíóúüñÀ-ÿ ]/gu, '')
    .replace(/\s{2,}/g, ' ')
    .slice(0, 40)
}

const validarNombreLocal = (valor) => {
  const v = String(valor || '').trim().replace(/\s{2,}/g, ' ')
  if (v.length < 2) return { ok: false, mensaje: 'Escribe un nombre de al menos 2 letras.' }
  if (v.length > 40) return { ok: false, mensaje: 'El nombre no puede superar 40 letras.' }
  if (v.includes('@') || /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/.test(v)) return { ok: false, mensaje: 'No uses correos como nombre público.' }
  if (/\p{N}/u.test(v)) return { ok: false, mensaje: 'El nombre no puede contener números.' }
  if (!/^[\p{L}ÁÉÍÓÚÜÑáéíóúüñÀ-ÿ ]+$/u.test(v)) return { ok: false, mensaje: 'Solo se permiten letras y espacios en el nombre.' }
  if (!/[\p{L}ÁÉÍÓÚÜÑáéíóúüñÀ-ÿ]/u.test(v)) return { ok: false, mensaje: 'Escribe un nombre válido.' }
  const prohibidas = ['puta','puto','mierda','gilipollas','imbecil','imbécil','idiota','subnormal','cabron','cabrón','zorra','maricon','maricón','retrasado','retrasada']
  const normalizado = v.toLowerCase()
  if (prohibidas.some((p) => new RegExp(`(^|[^\\p{L}])${p}([^\\p{L}]|$)`, 'iu').test(normalizado))) return { ok: false, mensaje: 'Ese nombre contiene palabras no permitidas.' }
  return { ok: true, mensaje: '' }
}

const validarTextoEncuestaLocal = (valor, etiqueta) => {
  const v = String(valor || '').trim()
  if (!v) return { ok: false, mensaje: `${etiqueta} no puede estar vacía.` }
  if (/[<>\/\\;:\[\]{}|`~^*_#@$&+",.]/u.test(v) || v.includes('=')) return { ok: false, mensaje: `${etiqueta} contiene caracteres no permitidos.` }
  if (!/^[\p{L}\p{N}ÁÉÍÓÚÜÑáéíóúüñÀ-ÿ ?¿¡!%()]+$/u.test(v)) return { ok: false, mensaje: `${etiqueta} solo permite letras, números, espacios, ? ¿ ¡ ! % y paréntesis.` }
  return { ok: true, mensaje: '' }
}

const validarEncuestaLocal = (pregunta, opciones) => {
  const preguntaOk = validarTextoEncuestaLocal(pregunta, 'La pregunta')
  if (!preguntaOk.ok) return preguntaOk
  for (let i = 0; i < opciones.length; i += 1) {
    const opcionOk = validarTextoEncuestaLocal(opciones[i], `La opción ${i + 1}`)
    if (!opcionOk.ok) return opcionOk
  }
  return { ok: true, mensaje: '' }
}

const formatoFecha = (fecha) => fecha ? new Date(fecha).toLocaleString('es-ES') : ''
</script>

<template>
  <div class="comunidad-page">
    <div class="container py-5">
      <section class="comunidad-hero mb-4">
        <div>
          <span class="hero-badge">Comunidad Patitas</span>
          <h1>Comparte, ayuda y conecta</h1>
          <p>Chat general público, privados con solicitud aceptada, reacciones, GIFs, stickers, encuestas y archivos con vista previa segura.</p>
        </div>
        <div class="hero-actions">
          <button v-if="esAdminActual" type="button" class="bell-btn danger-admin" @click="limpiarChatGeneralAdmin">🧹 Limpiar chat general</button>
          <div class="hero-status">
            <span :class="chatService.estaConectado() ? 'online' : 'fallback'"></span>
            {{ chatService.estaConectado() ? 'Tiempo real activo' : 'Modo seguro por API' }}
          </div>
        </div>
      </section>

      <div v-if="error" class="alert alert-danger">{{ error }}</div>
      <div v-if="avisoVista && autenticado" class="alert alert-warning shadow-sm">{{ avisoVista }}</div>

      <div class="row g-4">
        <div class="col-lg-8">
          <section class="chat-card">
            <div class="tabs-chat">
              <button type="button" :class="{ active: tab === 'general' }" @click="tab = 'general'">Chat general</button>
              <button type="button" :class="{ active: tab === 'soporte' }" @click="abrirSoporte">Soporte <span v-if="notificacionesSoporte" class="notification-pill">{{ notificacionesSoporte }}</span></button>
              <button type="button" :class="{ active: tab === 'privado' }" @click="abrirPrivados">Privados <span v-if="notificacionesPrivadas" class="notification-pill">{{ notificacionesPrivadas }}</span></button>
              <button type="button" :class="{ active: tab === 'solicitudes' }" @click="tab = 'solicitudes'">Solicitudes <span v-if="solicitudes.pendientes" class="notification-pill">{{ solicitudes.pendientes }}</span></button>
              <button v-if="autenticado" type="button" :class="{ active: tab === 'bloqueados' }" @click="tab = 'bloqueados'; cargarBloqueados()">Bloqueados</button>
              <button v-if="autenticado" type="button" :class="{ active: tab === 'perfil' }" @click="tab = 'perfil'">Mi perfil</button>
            </div>

            <div v-if="tab === 'general'">
              <div v-if="cargando" class="p-4 text-center text-muted">Cargando comunidad...</div>
              <div v-else id="comunidad-mensajes" class="mensajes-box">
                <article v-for="m in mensajesOrdenados" :key="m.idMensaje" class="mensaje-card">
                  <div class="mensaje-head perfil-click" @click="abrirPerfilDetalle(m)"><span class="message-author"><img v-if="avatarUrl(m.fotoPerfil)" :src="avatarUrl(m.fotoPerfil)" alt="" /><span v-else class="avatar-fallback">{{ avatarMarca(m, '🐾') }}</span><strong>{{ nombreSeguro(m.autor, 'Visitante') }}</strong></span><span class="message-meta"><small>{{ formatoFecha(m.fecha) }}</small><small v-if="m.editado" class="edited-badge">{{ textoEditado(m) }}</small></span></div>
                  <div v-if="m.respondeAId" class="reply-preview"><strong>Responde a {{ m.respuestaAutor || 'un mensaje' }}</strong><span>{{ m.respuestaTexto || 'Mensaje anterior' }}</span></div>
                  <p v-if="m.mensaje" class="mensaje-texto">{{ m.mensaje }}</p>
                  <img v-if="esImagen(m)" :src="urlAdjunto(m.adjuntoUrl)" class="mensaje-img" alt="Imagen compartida" />
                  <div v-if="esPdf(m)" class="pdf-preview">
                    <PdfPreviewSeguro :url="m.adjuntoUrl" :nombre="m.adjuntoNombre" />
                  </div>
                  <div v-else-if="esArchivo(m)" class="archivo-preview"><strong>📎 {{ m.adjuntoNombre || 'Archivo adjunto' }}</strong><small>Vista previa no disponible. Descarga no ofrecida por privacidad.</small></div>
                  <div v-if="m.encuesta" class="poll-card">
                    <strong>{{ m.encuesta.pregunta }}</strong>
                    <button v-for="(op, index) in m.encuesta.opciones" :key="index" type="button" class="poll-option" :disabled="!visitanteGeneralFijado" @click="votar(m, index)"><span>{{ op.texto }}</span><b>{{ op.votos || 0 }} votos</b></button>
                  </div>
                  <div class="message-reactions">
                    <button v-for="r in reaccionesVisibles(m)" :key="r" type="button" class="reaction-btn" :disabled="!visitanteGeneralFijado" @click="reaccionar(m, r)"><span>{{ r }}</span><strong>{{ m.reacciones?.[r] || 0 }}</strong></button>
                    <div class="reaction-more">
                      <button type="button" class="reaction-btn" :disabled="!visitanteGeneralFijado" @click="!visitanteGeneralFijado && pedirNombreVisitanteGeneral()">＋</button>
                      <div class="reaction-menu">
                        <button v-for="r in todasReacciones" :key="r" type="button" :disabled="!visitanteGeneralFijado" @click="reaccionar(m, r)">{{ r }}</button>
                        <input v-model.trim="reaccionCustom" maxlength="2" placeholder="🙂" :disabled="!visitanteGeneralFijado" @keyup.enter="reaccionarCustom(m)" />
                      </div>
                    </div>
                  </div>
                  <div v-if="editandoId === m.idMensaje" class="edit-box"><textarea v-model="editandoTexto" class="form-control" rows="2"></textarea><button class="btn btn-sm btn-success" @click="guardarEdicion(m)">Guardar</button><button class="btn btn-sm btn-outline-secondary" @click="cancelarEditar">Cancelar</button></div>
                  <div class="message-actions"><button type="button" class="report-btn" @click="reportar(m)">Reportar</button><button type="button" class="report-btn reply-action" @click="responderMensaje(m)">Responder</button><button v-if="puedeSolicitarDesdeMensaje(m)" type="button" class="report-btn private-action" @click="solicitarPrivadoPorMensaje(m)">Solicitar privado</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn edit-action" @click="empezarEditar(m)">Editar</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn delete-action" @click="eliminarMensaje(m)">Eliminar</button></div>
                </article>
              </div>
              <div v-if="escribiendo" class="typing-line">{{ escribiendo }}</div>

              <div class="composer composer-general">
                <div v-if="!autenticado" class="alias-row">
                  <div id="nombre-visitante" class="visitor-alias-wrap"><div v-if="avisoVista" class="alert alert-warning visitor-name-alert">{{ avisoVista }}</div><input v-model.trim="alias" class="form-control" maxlength="40" placeholder="Tu nombre público" :disabled="aliasBloqueado" /><div v-if="!aliasBloqueado" class="visitor-name-helper"><button type="button" class="btn btn-sm btn-outline-success" @click="generarNombreVisitante">🎲 Generar nombre seguro</button><button type="button" class="btn btn-sm btn-outline-secondary" @click="refrescarSugerenciasVisitante">Cambiar sugerencias</button></div><div v-if="!aliasBloqueado" class="visitor-name-suggestions"><button v-for="nombre in sugerenciasNombreVisitante" :key="nombre" type="button" @click="usarNombreSugerido(nombre)">{{ nombre }}</button></div><div class="visitor-avatar-row"><button v-for="av in avataresVisitante" :key="av" type="button" :class="{ active: visitanteAvatar === av }" :disabled="aliasBloqueado" @click="visitanteAvatar = av"><span>{{ av }}</span></button></div><small v-if="aliasBloqueado" class="alias-locked">Nombre fijado para esta sesión de navegador. El registro se libera automáticamente pasadas 24 horas.</small></div>
                  <div class="alias-status-actions"><span :class="aliasValido.ok ? 'alias-ok' : 'alias-bad'">{{ aliasValido.ok ? (aliasBloqueado ? 'Nombre fijado' : 'Nombre válido') : aliasValido.mensaje }}</span><button v-if="!aliasBloqueado" type="button" class="btn btn-sm btn-success" :disabled="!aliasValido.ok" @click="validarAlias">Fijar nombre</button></div>
                </div>
                <div v-if="respuestaGeneral" class="reply-compose"><div><strong>Respondiendo a {{ respuestaGeneral.autor }}</strong><span>{{ respuestaGeneral.texto }}</span></div><button type="button" @click="cancelarRespuesta()">✕</button></div>

                <div class="visitor-readonly-notice" v-if="!visitanteGeneralFijado">Fija tu nombre público para escribir, reaccionar, responder, reportar o editar. Mientras tanto puedes leer la comunidad.</div>
                <div class="composer-tools modern-tools">
                  <button type="button" :disabled="!visitanteGeneralFijado" @click="menuAbierto = menuAbierto === 'emoji' ? '' : 'emoji'">😊 Emoji</button>
                  <button type="button" :disabled="!visitanteGeneralFijado" @click="menuAbierto = menuAbierto === 'gif' ? '' : 'gif'; buscarGifs(false)">GIF</button>
                  <button type="button" :disabled="!visitanteGeneralFijado" @click="menuAbierto = menuAbierto === 'sticker' ? '' : 'sticker'; buscarGifs(true)">Sticker</button>
                  <button type="button" :disabled="!visitanteGeneralFijado" @click="modoMensaje = modoMensaje === 'ENCUESTA' ? 'TEXTO' : 'ENCUESTA'">📊 Encuesta</button>
                </div>

                <div v-if="menuAbierto === 'emoji'" class="picker-panel emoji-panel"><button v-for="e in emojis" :key="e" type="button" @click="agregarEmoji(e)">{{ e }}</button></div>
                <div v-if="menuAbierto === 'gif'" class="picker-panel">
                  <div class="gif-search"><input v-model="gifBusqueda" class="form-control" placeholder="Buscar GIFs: perros, gatos..." @keyup.enter="buscarGifs(false)" /><button class="btn btn-outline-success" type="button" @click="buscarGifs(false)">Buscar</button></div>
                  <div class="gif-grid"><button v-for="g in gifs" :key="g" type="button" @click="usarGif(g, 'GIF')"><img :src="g" alt="GIF" /></button></div>
                </div>
                <div v-if="menuAbierto === 'sticker'" class="picker-panel">
                  <div class="sticker-row"><button v-for="s in stickersRapidos" :key="s" type="button" @click="usarStickerTexto(s)">{{ s }}</button></div>
                  <div class="gif-search mt-2"><input v-model="gifBusqueda" class="form-control" placeholder="Buscar stickers animados" @keyup.enter="buscarGifs(true)" /><button class="btn btn-outline-success" type="button" @click="buscarGifs(true)">Buscar</button></div>
                  <div class="gif-grid"><button v-for="g in stickers" :key="g" type="button" @click="usarGif(g, 'STICKER')"><img :src="g" alt="Sticker" /></button></div>
                </div>

                <textarea v-if="modoMensaje !== 'ENCUESTA'" v-model="texto" class="form-control" rows="3" maxlength="1200" :disabled="!visitanteGeneralFijado" :placeholder="visitanteGeneralFijado ? 'Escribe un mensaje para la comunidad...' : 'Primero fija tu nombre público para participar'" @input="avisarEscribiendo(false)" @keydown.enter.exact.prevent="enviarGeneral"></textarea>
                <label v-if="modoMensaje !== 'ENCUESTA'" class="drop-zone" :class="{ disabled: !visitanteGeneralFijado, filled: archivo }" @dragover.prevent @drop.prevent="soltarArchivo($event)"><input type="file" accept="image/*,.gif,.doc,.docx,.txt" :disabled="!visitanteGeneralFijado" @change="seleccionarArchivo" /><span>{{ archivo ? `Archivo listo: ${archivo.name}` : 'Arrastra una imagen/archivo aquí o haz clic. PDF no permitido en chat general' }}</span></label>
                <input v-if="modoMensaje !== 'ENCUESTA'" v-model.trim="gifUrl" type="url" class="form-control" :disabled="!visitanteGeneralFijado" placeholder="O pega aquí una URL segura de GIF" />

                <template v-if="modoMensaje === 'ENCUESTA'">
                  <input v-model.trim="encuesta.pregunta" class="form-control" maxlength="200" :disabled="!visitanteGeneralFijado" placeholder="Pregunta de la encuesta" />
                  <div v-for="(op, index) in encuesta.opciones" :key="index" class="option-row"><input v-model.trim="encuesta.opciones[index]" class="form-control" maxlength="120" :disabled="!visitanteGeneralFijado" :placeholder="`Opción ${index + 1}`" /><button type="button" class="btn btn-outline-danger" :disabled="!visitanteGeneralFijado" @click="quitarOpcionEncuesta(index)">✕</button></div>
                  <button type="button" class="btn btn-outline-success" :disabled="!visitanteGeneralFijado" @click="addOpcionEncuesta">Añadir opción</button>
                </template>

                <button class="btn btn-success fw-bold" :disabled="enviando || !puedeEnviarGeneral" @click="enviarGeneral">{{ enviando ? 'Enviando...' : 'Enviar a comunidad' }}</button>
              </div>
            </div>

            <div v-else-if="tab === 'soporte'" class="soporte-panel">
              <div class="support-head"><h3>Soporte Patitas</h3><p>Soporte general por usuario y etiquetas. No es chat privado: el equipo del centro lo gestiona desde administración.</p></div>
              <div v-if="esAdminActual" class="support-admin-layout">
                <aside class="usuarios-list"><h3>Tickets</h3><button v-for="c in soporteConversaciones" :key="c.soporteKey" type="button" :class="{ active: soporteSeleccionado?.soporteKey === c.soporteKey }" @click="seleccionarSoporteConversacion(c)"><span>{{ c.nombre || 'Consulta' }}</span><small>{{ c.etiqueta || 'General' }} · {{ c.estado || 'ABIERTO' }}</small><small>{{ c.total }} mensajes</small></button></aside>
                <section class="private-chat">
                  <div v-if="soporteSeleccionado" class="private-head"><div><strong>{{ soporteSeleccionado.nombre }}</strong><small>{{ soporteSeleccionado.etiqueta || 'General' }} · {{ soporteSeleccionado.estado || 'ABIERTO' }}</small></div><div class="private-tools"><button class="btn btn-sm btn-outline-success" @click="cambiarEstadoTicket('CONCLUIDO')">Concluir</button><button class="btn btn-sm btn-outline-secondary" @click="cambiarEstadoTicket('ABIERTO')">Reabrir</button><button class="btn btn-sm btn-outline-danger" @click="eliminarTicketSoporte">Eliminar ticket</button></div></div>
                  <div id="soporte-mensajes" class="mensajes-box private-box"><article v-for="m in soporteMensajes" :key="m.idMensaje" class="mensaje-card" :class="{ own: puedeGestionarMensaje(m) }"><div class="mensaje-head perfil-click" @click="abrirPerfilDetalle(m)"><span class="message-author"><img v-if="avatarUrl(m.fotoPerfil)" :src="avatarUrl(m.fotoPerfil)" alt="" /><span v-else class="avatar-fallback">{{ avatarMarca(m, '🐾') }}</span><strong>{{ nombreSeguro(m.autor, 'Usuario') }}</strong></span><span class="message-meta"><small>{{ formatoFecha(m.fecha) }}</small><small v-if="m.editado" class="edited-badge">{{ textoEditado(m) }}</small></span></div><div v-if="m.respondeAId" class="reply-preview"><strong>Responde a {{ m.respuestaAutor || 'un mensaje' }}</strong><span>{{ m.respuestaTexto || 'Mensaje anterior' }}</span></div><p v-if="m.mensaje" class="mensaje-texto">{{ m.mensaje }}</p><img v-if="esImagen(m)" :src="urlAdjunto(m.adjuntoUrl)" class="mensaje-img" alt="Adjunto soporte" /><PdfPreviewSeguro v-if="esPdf(m)" :url="m.adjuntoUrl" :nombre="m.adjuntoNombre" /><div v-if="editandoId === m.idMensaje" class="edit-box"><textarea v-model="editandoTexto" class="form-control" rows="2"></textarea><button class="btn btn-sm btn-success" @click="guardarEdicion(m)">Guardar</button><button class="btn btn-sm btn-outline-secondary" @click="cancelarEditar">Cancelar</button></div><div class="message-actions"><button type="button" class="report-btn" @click="reportar(m)">Reportar</button><button type="button" class="report-btn reply-action" @click="responderSoporteMensaje(m)">Responder</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn edit-action" @click="empezarEditar(m)">Editar</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn delete-action" @click="eliminarMensaje(m)">Eliminar</button></div></article><div v-if="soporteMensajes.length === 0" class="empty-private">Selecciona un ticket de soporte.</div></div>
                  <div class="typing-line" v-if="soporteBotEscribiendo">La aplicación está escribiendo...</div>
                  <div class="composer private-composer support-admin-composer"><div v-if="soporteRespuestaA" class="reply-compose"><div><strong>Respondiendo a {{ soporteRespuestaA.autor }}</strong><span>{{ soporteRespuestaA.texto }}</span></div><button type="button" @click="cancelarRespuestaSoporte">✕</button></div><textarea v-model="soporteRespuesta" class="form-control" rows="2" placeholder="Responder como Soporte Patitas..." @keydown.enter.exact.prevent="responderSoporteAdmin"></textarea><button class="btn btn-success fw-bold" :disabled="enviando || !soporteSeleccionado" @click="responderSoporteAdmin">Responder soporte</button></div>
                </section>
              </div>
              <template v-else>
                <div id="soporte-mensajes" class="mensajes-box"><article v-for="m in soporteMensajes" :key="m.idMensaje" class="mensaje-card" :class="{ own: puedeGestionarMensaje(m) }"><div class="mensaje-head perfil-click" @click="abrirPerfilDetalle(m)"><span class="message-author"><img v-if="avatarUrl(m.fotoPerfil)" :src="avatarUrl(m.fotoPerfil)" alt="" /><span v-else class="avatar-fallback">{{ avatarMarca(m, '🐾') }}</span><strong>{{ nombreSeguro(m.autor, 'Soporte Patitas') }}</strong></span><span class="message-meta"><small>{{ formatoFecha(m.fecha) }}</small><small v-if="m.editado" class="edited-badge">{{ textoEditado(m) }}</small></span></div><div v-if="m.respondeAId" class="reply-preview"><strong>Responde a {{ m.respuestaAutor || 'un mensaje' }}</strong><span>{{ m.respuestaTexto || 'Mensaje anterior' }}</span></div><p v-if="m.mensaje" class="mensaje-texto">{{ m.mensaje }}</p><img v-if="esImagen(m)" :src="urlAdjunto(m.adjuntoUrl)" class="mensaje-img" alt="Adjunto soporte" /><PdfPreviewSeguro v-if="esPdf(m)" :url="m.adjuntoUrl" :nombre="m.adjuntoNombre" /><div v-if="editandoId === m.idMensaje" class="edit-box"><textarea v-model="editandoTexto" class="form-control" rows="2"></textarea><button class="btn btn-sm btn-success" @click="guardarEdicion(m)">Guardar</button><button class="btn btn-sm btn-outline-secondary" @click="cancelarEditar">Cancelar</button></div><div class="message-actions"><button type="button" class="report-btn" @click="reportar(m)">Reportar</button><button type="button" class="report-btn reply-action" @click="responderSoporteMensaje(m)">Responder</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn edit-action" @click="empezarEditar(m)">Editar</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn delete-action" @click="eliminarMensaje(m)">Eliminar</button></div></article></div>
                <div v-if="!autenticado" class="alias-row p-3"><div id="nombre-visitante-soporte" class="visitor-alias-wrap"><div v-if="avisoVista" class="alert alert-warning visitor-name-alert">{{ avisoVista }}</div><input v-model.trim="alias" class="form-control" maxlength="40" placeholder="Tu nombre público" :disabled="aliasBloqueado" /><div class="visitor-avatar-row"><button v-for="av in avataresVisitante" :key="av" type="button" :class="{ active: visitanteAvatar === av }" :disabled="aliasBloqueado" @click="visitanteAvatar = av"><span>{{ av }}</span></button></div><small v-if="aliasBloqueado" class="alias-locked">Nombre fijado para esta sesión de navegador.</small></div><span :class="aliasValido.ok ? 'alias-ok' : 'alias-bad'">{{ aliasValido.ok ? 'Nombre válido' : aliasValido.mensaje }}</span></div>
                <div class="support-assistant" :class="{ minimized: soporteAsistenteMinimizado }">
                  <div class="support-assistant-title"><strong>Asistente Patitas</strong><button v-if="soporteAsistenteMinimizado" type="button" class="btn btn-outline-success btn-sm" @click="soporteAsistenteMinimizado = false">Mostrar</button><button v-else-if="soporteContactarHumano || soporteMensajes.length" type="button" class="btn btn-outline-secondary btn-sm" @click="soporteAsistenteMinimizado = true">Minimizar</button></div>
                  <div v-if="!soporteAsistenteMinimizado" class="support-assistant-body"><p>Primero intentamos ayudarte automáticamente. Si es algo complejo, abrimos ticket con Soporte Patitas.</p>
                  <button class="btn btn-outline-success btn-sm" type="button" @click="iniciarAyudaSoporte">Iniciar ayuda automática</button>

                  <div v-if="soporteBotMensajes.length" class="bot-chat-box">
                    <div v-for="(bm, i) in soporteBotMensajes" :key="i" class="bot-message" :class="bm.de === 'usuario' ? 'from-user' : 'from-bot'">
                      {{ bm.texto }}
                    </div>
                  </div>

                  <div v-if="soporteBotEscribiendo" class="typing-bubble"><span></span><span></span><span></span> La aplicación está escribiendo...</div>

                  <div v-if="soporteFase === 'sugerencias'" class="quick-question-grid">
                    <button v-for="p in preguntasRapidas" :key="p.clave" type="button" @click="elegirPreguntaRapida(p)">
                      {{ p.texto }}
                    </button>
                  </div>

                  <ul v-if="soporteSugerencias.length" class="suggestion-list"><li v-for="s in soporteSugerencias" :key="s">{{ s }}</li></ul>

                  <div class="support-action-row">
                    <button v-if="soporteSugerencias.length && !soporteContactarHumano" class="btn btn-success btn-sm" type="button" @click="activarContactoHumano">Necesito contactar con soporte</button>
                  </div></div>
                </div>
                <div v-if="soporteContactarHumano || soporteSugerencias.length || soporteMensajes.length" class="composer private-composer support-ticket-composer">
                  <select v-model="soporteEtiqueta" class="form-select">
                    <option value="General">General</option>
                    <option value="Adopciones">Adopciones</option>
                    <option value="Citas veterinarias">Citas veterinarias</option>
                    <option value="Tienda solidaria">Tienda solidaria</option>
                    <option value="Donaciones">Donaciones</option>
                    <option value="Problema técnico">Problema técnico</option>
                  </select>
                  <div v-if="soporteRespuestaA" class="reply-compose"><div><strong>Respondiendo a {{ soporteRespuestaA.autor }}</strong><span>{{ soporteRespuestaA.texto }}</span></div><button type="button" @click="cancelarRespuestaSoporte">✕</button></div>
                  <textarea v-model="soporteTexto" class="form-control" rows="4" maxlength="1200" placeholder="Describe aquí tu consulta para Soporte Patitas. Puedes pulsar “Analizar el texto del ticket” antes de enviarlo." @keydown.enter.exact.prevent="enviarSoporte"></textarea>
                  <label class="drop-zone" :class="{ filled: soporteArchivo }" @dragover.prevent @drop.prevent="soltarSoporteArchivo"><input type="file" accept="image/*,.gif,.pdf,.doc,.docx,.txt" @change="seleccionarSoporteArchivo" /><span>{{ soporteArchivo ? `Archivo listo: ${soporteArchivo.name}` : 'Arrastra una imagen/archivo aquí o haz clic' }}</span></label>
                  <div class="support-action-row">
                    <button class="btn btn-outline-success fw-bold" type="button" @click="analizarProblemaSoporte">Analizar el texto</button>
                    <button class="btn btn-success fw-bold" :disabled="enviando" @click="enviarSoporte">Enviar a soporte</button>
                  </div>
                </div>
              </template>
            </div>

            <div v-else-if="tab === 'privado'" class="privados-panel">
              <div v-if="!autenticado" class="login-private"><h3>Privados solo con cuenta</h3><p>Inicia sesión para hablar de forma privada.</p><RouterLink to="/login" class="btn btn-success">Iniciar sesión</RouterLink></div>
              <template v-else>
                <div class="private-layout">
                  <aside class="usuarios-list">
                    <h3>Personas</h3>
                    <button v-for="u in usuariosClientes" :key="u.idUsuario" type="button" :class="{ active: usuarioPrivado?.idUsuario === u.idUsuario }" @click="seleccionarUsuarioPrivado(u)">
                      <span class="user-row">
                        <img v-if="fotoUsuario(u)" :src="fotoUsuario(u)" alt="" />
                        <span v-else class="avatar-fallback user-avatar-fallback">{{ avatarMarca(u, '🐾') }}</span>
                        <b>{{ u.nombre }}</b>
                      </span>
                      <small>{{ u.bloqueadoPorMi ? 'Bloqueado' : u.estadoSolicitud === 'ACEPTADA' ? 'Privado activo' : u.estadoSolicitud === 'PENDIENTE' ? 'Solicitud pendiente' : 'Solicitar privado' }}</small>
                    </button>
                  </aside>
                  <section class="private-chat">
                    <div v-if="!usuarioPrivado" class="empty-private">Elige una persona para solicitar o abrir privado.</div>
                    <template v-else>
                      <div class="private-head">
                        <div class="private-profile-head">
                          <img v-if="fotoUsuario(usuarioPrivado)" :src="fotoUsuario(usuarioPrivado)" alt="" />
                          <span v-else class="avatar-fallback user-avatar-fallback large">{{ avatarMarca(usuarioPrivado, '🐾') }}</span>
                          <div>
                            <strong>{{ usuarioPrivado.nombre }}</strong>
                            <small>{{ usuarioPrivado.tipo || 'Cliente' }}</small>
                            <p v-if="usuarioPrivado.biografia">{{ usuarioPrivado.biografia }}</p>
                          </div>
                        </div>
                        <div class="private-tools">
                          <button class="btn btn-sm btn-outline-secondary" type="button" @click="eliminarConversacionPrivada">Eliminar chat</button>
                          <button class="btn btn-sm btn-outline-danger" type="button" @click="bloquearPrivado(usuarioPrivado)">Bloquear</button>
                        </div>
                      </div>
                      <div v-if="solicitudPrivadoEstado !== 'ACEPTADA'" class="request-private-box"><h3>Solicitud necesaria</h3><p>Para proteger la privacidad, esta persona debe aceptar tu solicitud antes de conversar.</p><button class="btn btn-success" type="button" @click="solicitarPrivado(usuarioPrivado)">{{ solicitudPrivadoEstado === 'PENDIENTE' ? 'Solicitud pendiente' : 'Enviar solicitud' }}</button></div>
                      <template v-else>
                        <div id="privado-mensajes" class="mensajes-box private-box">
                          <article v-for="m in privadoOrdenado" :key="m.idMensaje" class="mensaje-card" :class="{ own: Number(m.idUsuario) === Number(usuarioActual.idUsuario) }">
                            <div class="mensaje-head perfil-click" @click="abrirPerfilDetalle(m)"><span class="message-author"><img v-if="avatarUrl(m.fotoPerfil)" :src="avatarUrl(m.fotoPerfil)" alt="" /><span v-else class="avatar-fallback">{{ avatarMarca(m, '🐾') }}</span><strong>{{ nombreSeguro(m.autor, 'Usuario') }}</strong></span><span class="message-meta"><small>{{ formatoFecha(m.fecha) }}</small><small v-if="m.editado" class="edited-badge">{{ textoEditado(m) }}</small></span></div>
                            <div v-if="m.respondeAId" class="reply-preview"><strong>Responde a {{ m.respuestaAutor || 'un mensaje' }}</strong><span>{{ m.respuestaTexto || 'Mensaje anterior' }}</span></div>
                            <p v-if="m.mensaje" class="mensaje-texto">{{ m.mensaje }}</p>
                            <img v-if="esImagen(m)" :src="urlAdjunto(m.adjuntoUrl)" class="mensaje-img" alt="Imagen privada" />
                            <PdfPreviewSeguro v-if="esPdf(m)" :url="m.adjuntoUrl" :nombre="m.adjuntoNombre" />
                            <div v-else-if="esArchivo(m)" class="archivo-preview"><strong>📎 {{ m.adjuntoNombre || 'Archivo' }}</strong><small>Sin descarga directa.</small></div>
                            <div class="message-reactions compact"><button v-for="r in reaccionesVisibles(m)" :key="r" type="button" class="reaction-btn" @click="reaccionar(m, r, true)"><span>{{ r }}</span><strong>{{ m.reacciones?.[r] || 0 }}</strong></button><div class="reaction-more"><button type="button" class="reaction-btn">＋</button><div class="reaction-menu"><button v-for="r in todasReacciones" :key="r" type="button" @click="reaccionar(m, r, true)">{{ r }}</button><input v-model.trim="reaccionCustom" maxlength="2" placeholder="🙂" @keyup.enter="reaccionarCustom(m, true)" /></div></div></div>
                            <div v-if="editandoId === m.idMensaje" class="edit-box"><textarea v-model="editandoTexto" class="form-control" rows="2"></textarea><button class="btn btn-sm btn-success" @click="guardarEdicion(m, true)">Guardar</button><button class="btn btn-sm btn-outline-secondary" @click="cancelarEditar">Cancelar</button></div>
                            <div class="message-actions"><button type="button" class="report-btn" @click="reportar(m)">Reportar</button><button type="button" class="report-btn reply-action" @click="responderMensaje(m, true)">Responder</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn edit-action" @click="empezarEditar(m)">Editar</button><button v-if="puedeGestionarMensaje(m)" type="button" class="report-btn delete-action" @click="eliminarMensaje(m, true)">Eliminar</button></div>
                          </article>
                        </div>
                        <div class="composer private-composer">
                          <div v-if="respuestaPrivado" class="reply-compose"><div><strong>Respondiendo a {{ respuestaPrivado.autor }}</strong><span>{{ respuestaPrivado.texto }}</span></div><button type="button" @click="cancelarRespuesta(true)">✕</button></div>
                          <div class="composer-tools"><button v-for="e in emojis.slice(0, 12)" :key="e" type="button" @click="agregarEmoji(e, true)">{{ e }}</button></div>
                          <textarea v-model="privadoTexto" class="form-control" rows="2" maxlength="1200" placeholder="Mensaje privado..." @input="avisarEscribiendo(true)" @keydown.enter.exact.prevent="enviarPrivado"></textarea>
                          <label class="drop-zone" :class="{ filled: privadoArchivo }" @dragover.prevent @drop.prevent="soltarArchivo($event, true)"><input type="file" accept="image/*,.gif,.pdf,.doc,.docx,.txt" @change="seleccionarArchivo($event, true)" /><span>{{ privadoArchivo ? `Archivo listo: ${privadoArchivo.name}` : 'Arrastra una imagen/archivo aquí o haz clic' }}</span></label>
                          <button class="btn btn-success fw-bold" :disabled="enviando" @click="enviarPrivado">Enviar privado</button>
                        </div>
                      </template>
                    </template>
                  </section>
                </div>
              </template>
            </div>

            <div v-else-if="tab === 'bloqueados'" class="solicitudes-panel">
              <h3>Usuarios bloqueados</h3>
              <div v-if="bloqueados.length === 0" class="empty-private">No tienes usuarios bloqueados.</div>
              <article v-for="u in bloqueados" :key="u.idUsuario" class="request-card">
                <div class="user-row">
                  <img v-if="fotoUsuario(u)" :src="fotoUsuario(u)" alt="" />
                  <span v-else class="avatar-fallback user-avatar-fallback">{{ avatarMarca(u, '🐾') }}</span>
                  <div><strong>{{ u.nombre }}</strong><small>Bloqueado desde {{ formatoFecha(u.fecha) }}</small></div>
                </div>
                <button class="btn btn-sm btn-outline-success" @click="desbloquearPrivado(u)">Desbloquear</button>
              </article>
            </div>

            <div v-else-if="tab === 'perfil'" class="solicitudes-panel">
              <h3>Mi perfil de Comunidad</h3>
              <div v-if="!autenticado" class="login-private"><p>Inicia sesión para editar tu perfil de comunidad.</p><RouterLink to="/login" class="btn btn-success">Iniciar sesión</RouterLink></div>
              <div v-else class="profile-editor">
                <div class="avatar-preview"><img v-if="avatarUrl(perfilComunidad.fotoPerfil)" :src="avatarUrl(perfilComunidad.fotoPerfil)" alt="Avatar" /><span v-else>{{ esEmojiAvatar(perfilComunidad.fotoPerfil) ? perfilComunidad.fotoPerfil : '🐾' }}</span></div>
                <div class="avatar-choice-grid chat-avatar-choice">
                  <div class="avatar-choice-card">
                    <label class="form-label">Agregar foto</label>
                    <input type="file" class="form-control" accept="image/*" @change="seleccionarAvatar" />
                  </div>
                  <div class="avatar-choice-card">
                    <label class="form-label">O elegir emoji</label>
                    <div class="emoji-avatar-grid">
                      <button v-for="emoji in avataresComunidad" :key="emoji" type="button" class="emoji-avatar-btn" :class="{ active: perfilComunidad.fotoPerfil === emoji }" @click="elegirEmojiPerfil(emoji)">{{ emoji }}</button>
                    </div>
                  </div>
                </div>
                <button type="button" class="btn btn-sm btn-outline-secondary" @click="quitarAvatarPerfil">Quitar avatar</button>
                <label class="form-label">Nombre público</label>
                <input v-model.trim="perfilComunidad.nombrePublico" class="form-control" maxlength="40" placeholder="Tu nombre público" />
                <label class="form-label">Biografía corta</label>
                <textarea v-model.trim="perfilComunidad.biografia" class="form-control" rows="3" maxlength="255" placeholder="Cuenta algo breve sobre ti y tus mascotas"></textarea>
                <button class="btn btn-success" @click="guardarPerfilComunidad">Guardar perfil</button>
              </div>
            </div>

            <div v-else class="solicitudes-panel">
              <div v-if="!autenticado" class="login-private"><h3>Solicitudes solo con cuenta</h3><RouterLink to="/login" class="btn btn-success">Iniciar sesión</RouterLink></div>
              <template v-else>
                <h3>Solicitudes de privado</h3>
                <div v-if="solicitudesPendientes.length === 0" class="empty-private">No tienes solicitudes pendientes.</div>
                <article v-for="s in solicitudesPendientes" :key="s.idSolicitud" class="request-card"><div><strong>{{ s.nombre }}</strong><small>{{ s.tipo }} · quiere hablar contigo por privado</small></div><div><button class="btn btn-sm btn-success" @click="responderSolicitud(s, true)">Aceptar</button><button class="btn btn-sm btn-outline-danger" @click="responderSolicitud(s, false)">Rechazar</button></div></article>
                <h4 class="mt-4">Enviadas</h4>
                <article v-for="s in solicitudes.enviadas" :key="s.idSolicitud" class="request-card muted"><div><strong>{{ s.nombre }}</strong><small>Estado: {{ s.estado }}</small></div></article>
              </template>
            </div>
          </section>
        </div>

        <div class="col-lg-4">
          <aside class="side-card">
            <h2>Normas de la comunidad</h2>
            <ul><li>No uses correos como nombre público.</li><li>No compartas datos sensibles.</li><li>Los privados requieren solicitud aceptada.</li><li>Soporte está disponible sin solicitud.</li><li>Los mensajes ofensivos se censuran automáticamente.</li></ul>
            <div class="mini-stat"><span>Estado</span><strong>{{ autenticado ? 'Usuario registrado' : 'Visitante' }}</strong></div>
            <div class="mini-stat"><span>Solicitudes</span><strong>{{ solicitudes.pendientes || 0 }} pendientes</strong></div>
          </aside>
        </div>
      </div>

      <div v-if="toastPrivado" class="private-toast" @click="abrirToast"><strong>{{ nombreSeguro(toastPrivado.deNombre, 'Usuario') }}</strong><span>{{ toastPrivado.mensaje }}</span></div>

      <div v-if="perfilDetalle" class="profile-modal-layer" @click.self="cerrarPerfilDetalle">
        <div class="profile-modal-card">
          <button type="button" class="btn-close float-end" @click="cerrarPerfilDetalle"></button>
          <div class="profile-modal-head">
            <img v-if="avatarUrl(perfilDetalle.fotoPerfil)" :src="avatarUrl(perfilDetalle.fotoPerfil)" alt="Foto de perfil" />
            <div v-else class="avatar-large">{{ avatarMarca(perfilDetalle, '🐾') }}</div>
            <div>
              <h3>{{ perfilDetalle.nombre }}</h3>
              <span>{{ perfilDetalle.tipo }}</span>
            </div>
          </div>
          <p v-if="perfilDetalle.biografia" class="profile-bio">{{ perfilDetalle.biografia }}</p>
          <p v-else class="profile-bio muted">Este perfil todavía no tiene biografía pública.</p>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.comunidad-page{min-height:100vh;background:radial-gradient(circle at top left,rgba(25,135,84,.12),transparent 28%),#f6f8f7}.comunidad-hero{background:linear-gradient(135deg,#198754,#20c997);color:white;border-radius:30px;padding:34px;display:flex;justify-content:space-between;gap:20px;box-shadow:0 18px 45px rgba(25,135,84,.22)}.hero-badge{display:inline-block;background:white;color:#198754;border-radius:999px;padding:7px 14px;font-weight:900;margin-bottom:14px}.comunidad-hero h1{font-weight:950}.comunidad-hero p{max-width:760px;margin:0}.hero-actions{display:grid;gap:10px;align-content:start}.bell-btn{position:relative;border:none;background:white;color:#198754;border-radius:999px;padding:10px 14px;font-weight:950}.bell-btn span,.notification-pill{background:#dc3545;color:white;border-radius:999px;padding:2px 8px;margin-left:6px;font-size:.78rem}.danger-admin{color:#dc3545}
.hero-status{background:rgba(255,255,255,.18);border:1px solid rgba(255,255,255,.3);border-radius:999px;padding:10px 14px;white-space:nowrap;font-weight:800}.hero-status span{display:inline-block;width:10px;height:10px;border-radius:50%;margin-right:6px}.online{background:#86efac}.fallback{background:#fde68a}.chat-card,.side-card{background:white;border-radius:28px;box-shadow:0 16px 40px rgba(15,23,42,.08)}.chat-card{overflow:hidden}.tabs-chat{display:flex;background:#f8faf9;border-bottom:1px solid #e4e7ec}.tabs-chat button{flex:1;border:none;background:transparent;padding:16px;font-weight:900;color:#667085}.tabs-chat button.active{background:white;color:#198754}.mensajes-box{height:520px;overflow-y:auto;padding:18px;background:#f8faf9}.mensaje-card{background:white;border:1px solid #e4e7ec;border-radius:18px;padding:14px;margin-bottom:12px}.mensaje-card.own{background:#eaf7ef;border-color:#bde5ca}.mensaje-head{display:flex;justify-content:space-between;gap:12px;color:#667085;margin-bottom:8px}.mensaje-head strong{color:#198754}.mensaje-texto{margin:0 0 10px;white-space:pre-wrap}.mensaje-img{width:100%;max-height:320px;object-fit:contain;border-radius:16px;background:#111827}.pdf-preview{border:1px solid #e4e7ec;border-radius:16px;overflow:hidden;background:#f8faf9}.pdf-preview iframe{width:100%;height:460px;border:none;display:block;background:#f8faf9}.pdf-preview span,.archivo-preview small{display:block;padding:8px 12px;color:#667085;font-size:.85rem}.pdf-preview::after{content:"Vista previa protegida: sin descarga directa";display:block;padding:0 12px 10px;color:#667085;font-size:.78rem}.archivo-preview{background:#eaf7ef;border:1px solid #bde5ca;border-radius:14px;padding:12px;color:#198754}.message-reactions{display:flex;flex-wrap:wrap;gap:7px;margin-top:10px}.reaction-btn{border:1px solid #e4e7ec;background:#fff;border-radius:999px;padding:5px 9px;display:inline-flex;gap:5px;align-items:center}.reaction-btn strong{font-size:.75rem;color:#198754}.reaction-more{position:relative}.reaction-more:hover .reaction-menu{display:grid}.reaction-menu{display:none;position:absolute;bottom:36px;left:0;background:white;border:1px solid #e4e7ec;box-shadow:0 14px 30px rgba(15,23,42,.14);border-radius:16px;padding:10px;grid-template-columns:repeat(5,34px);z-index:10}.reaction-menu button{border:none;background:white;font-size:1.2rem}.report-btn{border:none;background:transparent;color:#dc3545;font-weight:800;margin-top:8px}.poll-card{background:#f8faf9;border-radius:16px;padding:12px;margin-top:10px}.poll-option{width:100%;display:flex;justify-content:space-between;border:1px solid #e4e7ec;background:white;border-radius:12px;padding:9px 12px;margin-top:8px}.composer{display:grid;gap:12px;padding:18px;border-top:1px solid #e4e7ec}.alias-row{display:grid;grid-template-columns:1fr auto;gap:10px;align-items:center}.alias-ok{color:#198754;font-weight:900}.alias-bad{color:#dc3545;font-weight:800}.composer-tools{display:flex;flex-wrap:wrap;gap:8px}.composer-tools button,.sticker-row button{border:1px solid #e4e7ec;background:#f8faf9;border-radius:999px;padding:7px 12px;font-weight:800}.picker-panel{background:#f8faf9;border:1px solid #e4e7ec;border-radius:18px;padding:14px}.emoji-panel{display:flex;flex-wrap:wrap;gap:8px}.emoji-panel button{border:none;background:white;border-radius:10px;padding:8px;font-size:1.3rem}.gif-search{display:flex;gap:8px}.gif-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(110px,1fr));gap:8px;margin-top:10px}.gif-grid button{border:none;background:white;border-radius:14px;overflow:hidden;padding:0}.gif-grid img{width:100%;height:90px;object-fit:cover}.sticker-row{display:flex;flex-wrap:wrap;gap:8px}.option-row{display:grid;grid-template-columns:1fr auto;gap:8px}.alias-status-actions{display:flex;align-items:center;gap:10px;flex-wrap:wrap}.visitor-readonly-notice{background:#fff7ed;border:1px solid #fed7aa;color:#9a3412;border-radius:16px;padding:10px 12px;font-weight:800}.drop-zone{border:2px dashed #bde5ca;background:#f8faf9;border-radius:18px;padding:14px;display:grid;place-items:center;text-align:center;color:#198754;font-weight:900;cursor:pointer;transition:.2s}.drop-zone input{display:none}.drop-zone:hover{background:#eaf7ef;border-color:#198754}.drop-zone.disabled{opacity:.6;cursor:not-allowed;background:#f1f5f9;border-color:#d0d5dd;color:#667085}.drop-zone.filled{background:#eaf7ef;border-style:solid}.typing-line{padding:8px 18px;color:#198754;font-weight:800}.private-layout{display:grid;grid-template-columns:220px 1fr}.usuarios-list{border-right:1px solid #e4e7ec;padding:16px;background:#f8faf9}.usuarios-list h3{font-weight:950;color:#198754}.usuarios-list button{width:100%;text-align:left;border:none;background:white;border-radius:14px;padding:10px;margin-bottom:8px}.usuarios-list button.active{background:#198754;color:white}.usuarios-list span,.usuarios-list small{display:block}.usuarios-list small{opacity:.75}.private-chat{min-height:620px}.private-head{padding:14px 18px;border-bottom:1px solid #e4e7ec;display:flex;justify-content:space-between}.private-box{height:410px}.login-private,.empty-private,.request-private-box{padding:34px;text-align:center;color:#667085}.request-private-box h3,.login-private h3{color:#198754;font-weight:950}.request-card{display:flex;justify-content:space-between;gap:12px;align-items:center;background:#f8faf9;border:1px solid #e4e7ec;border-radius:18px;padding:14px;margin:12px 18px}.request-card strong,.request-card small{display:block}.request-card.muted{opacity:.75}.solicitudes-panel{padding:18px}.side-card{padding:24px}.side-card h2{color:#198754;font-weight:950}.side-card li{margin-bottom:8px}.mini-stat{background:#f8faf9;border-radius:16px;padding:14px;margin-top:12px}.mini-stat span{display:block;color:#667085;font-weight:800}.mini-stat strong{color:#198754}.private-toast{position:fixed;left:24px;bottom:24px;background:#111827;color:white;border-radius:18px;padding:14px 18px;box-shadow:0 18px 40px rgba(15,23,42,.28);z-index:9999;display:grid;cursor:pointer}.private-toast span{opacity:.85}.visitor-alias-wrap{display:grid;gap:8px}.visitor-name-helper{display:flex;flex-wrap:wrap;gap:8px}.visitor-name-suggestions{display:flex;flex-wrap:wrap;gap:6px}.visitor-name-suggestions button{border:1px solid #bde5ca;background:#f0fdf4;color:#166534;border-radius:999px;padding:5px 10px;font-weight:800;font-size:.85rem}.visitor-name-alert{margin:0;padding:9px 12px;border-radius:14px;font-weight:800}.visitor-avatar-row{display:flex;flex-wrap:wrap;gap:6px}.visitor-avatar-row button{border:2px solid transparent;background:#fff;border-radius:999px;padding:2px}.visitor-avatar-row button:disabled{opacity:.55;cursor:not-allowed}.alias-locked{color:#198754;font-weight:800}.visitor-avatar-row button.active{border-color:#198754;background:#eaf7ef}.visitor-avatar-row span{width:34px;height:34px;border-radius:999px;display:grid;place-items:center;font-size:1.35rem;line-height:1}@media(max-width:992px){.comunidad-hero{flex-direction:column}.private-layout{grid-template-columns:1fr}.usuarios-list{border-right:none;border-bottom:1px solid #e4e7ec}.alias-row{grid-template-columns:1fr}.mensajes-box{height:420px}}
.message-actions{display:flex;gap:8px;flex-wrap:wrap;margin-top:8px}.private-action{color:#0d6efd}.reply-action{color:#6f42c1}.edit-action{color:#198754}.delete-action{color:#dc3545}.reply-preview{border-left:4px solid #20c997;background:#f0fdf4;border-radius:12px;padding:8px 10px;margin:6px 0 10px;display:grid;gap:2px}.reply-preview strong{color:#198754;font-size:.86rem}.reply-preview span{color:#475467;font-size:.9rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.reply-compose{display:flex;justify-content:space-between;gap:12px;align-items:center;border-left:4px solid #198754;background:#f0fdf4;border-radius:14px;padding:10px 12px}.reply-compose div{display:grid;min-width:0}.reply-compose strong{color:#198754}.reply-compose span{color:#475467;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.reply-compose button{border:none;background:#dc3545;color:#fff;border-radius:999px;width:28px;height:28px;font-weight:900}.edit-box{display:grid;gap:8px;margin-top:10px;background:#f8faf9;border:1px solid #e4e7ec;border-radius:14px;padding:10px}.reaction-menu input{grid-column:1/-1;border:1px solid #e4e7ec;border-radius:10px;padding:6px;text-align:center}.support-head{padding:18px;border-bottom:1px solid #e4e7ec}.support-head h3{font-weight:950;color:#198754}.support-head p{margin:0;color:#667085}.support-admin-layout{display:grid;grid-template-columns:240px 1fr}
@media(max-width:992px){.support-admin-layout{grid-template-columns:1fr}}

.user-row {
  display: flex;
  align-items: center;
  gap: 9px;
}

.user-row img,
.private-profile-head img,
.avatar-preview img,
.user-avatar-fallback {
  width: 38px;
  height: 38px;
  border-radius: 999px;
  object-fit: cover;
  background: #eaf7ef;
}

.user-avatar-fallback.large {
  width: 46px;
  height: 46px;
  font-size: 1.35rem;
}

.private-profile-head {
  display: flex;
  gap: 12px;
  align-items: center;
}

.private-profile-head p {
  margin: 2px 0 0;
  color: #667085;
  font-size: .85rem;
}

.private-tools {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.profile-editor {
  display: grid;
  gap: 12px;
  max-width: 520px;
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 18px;
}

.avatar-preview {
  width: 86px;
  height: 86px;
  border-radius: 999px;
  background: white;
  border: 1px solid #e4e7ec;
  display: grid;
  place-items: center;
  font-size: 2rem;
  overflow: hidden;
}


.support-assistant{margin:16px;background:#f8faf9;border:1px solid #e4e7ec;border-radius:18px;padding:14px}.support-assistant.minimized{padding:10px 14px}.support-assistant-title{display:flex;align-items:center;justify-content:space-between;gap:10px}.support-assistant-body{display:grid;gap:8px}.support-assistant strong{color:#198754;font-weight:950}.support-assistant p{color:#667085;margin:4px 0 10px}.suggestion-list{margin:10px 0;padding-left:18px;color:#344054}.typing-bubble{display:inline-flex;gap:5px;align-items:center;background:#eaf7ef;color:#198754;border-radius:999px;padding:7px 12px;margin-top:10px;font-weight:800}.typing-bubble span{width:6px;height:6px;background:#198754;border-radius:50%;display:inline-block;animation:bounceTyping 1s infinite ease-in-out}.typing-bubble span:nth-child(2){animation-delay:.15s}.typing-bubble span:nth-child(3){animation-delay:.3s}@keyframes bounceTyping{0%,80%,100%{transform:translateY(0);opacity:.45}40%{transform:translateY(-4px);opacity:1}}

.bot-chat-box{display:grid;gap:8px;margin-top:12px}.bot-message{max-width:86%;border-radius:16px;padding:10px 12px;background:white;border:1px solid #e4e7ec;color:#344054}.bot-message.from-user{justify-self:end;background:#198754;color:white;border-color:#198754}.bot-message.from-bot{justify-self:start;background:#eaf7ef;color:#14532d}.quick-question-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(190px,1fr));gap:8px;margin-top:12px}.quick-question-grid button{border:1px solid #bde5ca;background:white;color:#198754;border-radius:14px;padding:10px;font-weight:900;text-align:left}.problem-analyzer{display:grid;gap:8px;margin-top:12px}.support-action-row{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}.support-ticket-composer{background:#f8faf9}.message-author{display:inline-flex;align-items:center;gap:8px}.message-author img,.avatar-fallback{width:28px;height:28px;border-radius:999px;object-fit:cover;background:#eaf7ef;color:#198754;display:inline-grid;place-items:center;font-weight:950}.perfil-click{cursor:pointer}.profile-modal-layer{position:fixed;inset:0;background:rgba(15,23,42,.55);z-index:10000;display:grid;place-items:center;padding:20px}.profile-modal-card{background:white;border-radius:24px;max-width:420px;width:100%;padding:24px;box-shadow:0 24px 70px rgba(15,23,42,.28)}.profile-modal-head{display:flex;gap:14px;align-items:center}.profile-modal-head img,.avatar-large{width:74px;height:74px;border-radius:999px;object-fit:cover;background:#eaf7ef;color:#198754;display:grid;place-items:center;font-size:2rem;font-weight:950}.profile-modal-head h3{margin:0;color:#198754;font-weight:950}.profile-modal-head span{color:#667085;font-weight:800}.profile-bio{margin:18px 0 0;color:#344054}.profile-bio.muted{color:#667085}

.avatar-choice-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1rem;width:100%}.avatar-choice-card{border:1px solid #dcefe3;border-radius:18px;padding:1rem;background:#fbfffd}.emoji-avatar-grid{display:flex;flex-wrap:wrap;gap:.45rem}.emoji-avatar-btn{width:42px;height:42px;border-radius:999px;border:1px solid #cfe8d7;background:#fff;font-size:1.35rem;display:grid;place-items:center;transition:.15s}.emoji-avatar-btn:hover,.emoji-avatar-btn.active{background:#dff5e7;border-color:#198754;transform:translateY(-1px)}.chat-avatar-choice{margin:.5rem 0 0}@media (max-width: 768px){.avatar-choice-grid{grid-template-columns:1fr}}

.message-meta{display:inline-flex;align-items:center;gap:6px;flex-wrap:wrap}.edited-badge{border:1px solid #bbf7d0;background:#f0fdf4;color:#166534;border-radius:999px;padding:2px 7px;font-weight:900;font-size:.72rem}.edited-badge::before{content:"✎ ";}
</style>

