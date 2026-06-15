import axios from 'axios'
import router from '@/router'
import { validarContenidoVisible, crearErrorContenidoSeguro } from '@/utils/contentSecurity'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

const api = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000
})

function tokenValido(token) {
  return (
    token &&
    token !== 'undefined' &&
    token !== 'null' &&
    String(token).trim() !== ''
  )
}

function obtenerTokenDesdeAuth(raw) {
  if (!raw) {
    return null
  }

  try {
    const parsed = JSON.parse(raw)

    const token =
      parsed?.token ||
      parsed?.jwt ||
      parsed?.accessToken ||
      parsed?.data?.token ||
      parsed?.usuario?.token ||
      parsed?.user?.token ||
      null

    if (tokenValido(token)) {
      return String(token).trim()
    }

    return null
  } catch {
    return null
  }
}

function obtenerToken() {
  /*
   * Sesión principal por pestaña.
   * Esto evita que dos pestañas con cuentas distintas se pisen.
   */
  const tokenSession = sessionStorage.getItem('token')

  if (tokenValido(tokenSession)) {
    return tokenSession.trim()
  }

  const tokenAuthSession = obtenerTokenDesdeAuth(
    sessionStorage.getItem('adopta-auth')
  )

  if (tokenValido(tokenAuthSession)) {
    return tokenAuthSession
  }

  /*
   * Compatibilidad temporal:
   * si todavía queda un token antiguo en localStorage, lo migramos
   * a sessionStorage una sola vez.
   */
  const tokenLocal = localStorage.getItem('token')

  if (tokenValido(tokenLocal)) {
    sessionStorage.setItem('token', tokenLocal.trim())
    localStorage.removeItem('token')
    return tokenLocal.trim()
  }

  const authLocalRaw = localStorage.getItem('adopta-auth')
  const tokenAuthLocal = obtenerTokenDesdeAuth(authLocalRaw)

  if (tokenValido(tokenAuthLocal)) {
    sessionStorage.setItem('token', tokenAuthLocal)

    if (authLocalRaw) {
      sessionStorage.setItem('adopta-auth', authLocalRaw)
    }

    localStorage.removeItem('token')
    localStorage.removeItem('adopta-auth')

    return tokenAuthLocal
  }

  return null
}

function limpiarSesionPestana() {
  sessionStorage.removeItem('token')
  sessionStorage.removeItem('adopta-auth')
  sessionStorage.removeItem('usuario')
  sessionStorage.removeItem('roles')

  /*
   * Limpieza por compatibilidad con versiones antiguas.
   */
  localStorage.removeItem('token')
  localStorage.removeItem('adopta-auth')
}

async function leerBlobError(data) {
  if (!(data instanceof Blob)) {
    return data
  }

  try {
    const text = await data.text()
    return JSON.parse(text)
  } catch {
    return null
  }
}

function normalizarUrl(url = '') {
  const u = String(url || '')

  /*
   * Si Axios recibe URL absoluta, la convertimos a pathname.
   */
  try {
    if (u.startsWith('http://') || u.startsWith('https://')) {
      return new URL(u).pathname
    }
  } catch {
    return u
  }

  return u
}

function esRutaPublica(url = '', method = 'get') {
  const u = normalizarUrl(url)
  const m = String(method || 'get').toLowerCase()

  if (u.startsWith('/api/auth') || u === '/api/registro') {
    return true
  }

  if (
    (m === 'post' && (u === '/api/foro/general' || u === '/api/foro/upload' || u === '/api/foro/visitantes/validar')) ||
    (m === 'put' && /^\/api\/foro\/mensajes\/\d+\/reportar$/.test(u)) ||
    (m === 'post' && /^\/api\/foro\/mensajes\/\d+\/votar$/.test(u)) ||
    (m === 'post' && /^\/api\/foro\/mensajes\/\d+\/reaccion$/.test(u)) ||
    (m === 'put' && /^\/api\/foro\/mensajes\/\d+$/.test(u)) ||
    (m === 'delete' && /^\/api\/foro\/mensajes\/\d+$/.test(u)) ||
    (m === 'get' && u === '/api/foro/soporte') ||
    (m === 'post' && u === '/api/foro/soporte')
  ) {
    return true
  }

  /*
   * Noticias públicas SOLO en GET.
   * Importante: /api/noticias/admin NO es pública.
   * Importante: POST/PUT/DELETE de noticias admin deben enviar token.
   */
  if (m === 'get') {
    if (u === '/api/noticias/admin') {
      return false
    }

    if (
      u === '/api/noticias' ||
      u === '/api/noticias/' ||
      u === '/api/noticias/destacadas' ||
      u.startsWith('/api/noticias/')
    ) {
      return true
    }

    if (
      u === '/api/animales' ||
      u === '/api/animales/' ||
      u === '/api/animales/especies' ||
      u === '/api/animales/buscar' ||
      u.startsWith('/api/animales/')
    ) {
      return true
    }

    if (u === '/api/donaciones/meta' || u === '/api/donaciones/destacadas') {
      return true
    }

    if (
      u === '/api/foro/general' ||
      u === '/api/foro/me' ||
      u.startsWith('/uploads/')
    ) {
      return true
    }

    if (
      u === '/api/especialistas' ||
      u === '/api/especialistas/' ||
      /^\/api\/especialistas\/\d+$/.test(u)
    ) {
      return true
    }

    if (
      u === '/api/tienda/productos' ||
      u.startsWith('/api/tienda/productos/') ||
      u === '/api/productos' ||
      u.startsWith('/api/productos/') ||
      u.startsWith('/uploads/')
    ) {
      return true
    }
  }

  return false
}

api.interceptors.request.use(
  (config) => {
    const metodo = String(config.method || 'get').toLowerCase()

    if (['post', 'put', 'patch'].includes(metodo)) {
      const errorContenido = validarContenidoVisible(config.data)
      if (errorContenido) {
        throw crearErrorContenidoSeguro(errorContenido)
      }
    }

    const token = obtenerToken()

    config.headers = config.headers || {}

    const publica = esRutaPublica(config.url, config.method)

    /*
     * No enviamos token en rutas públicas.
     * Esto evita que un token caducado rompa /api/noticias/2, catálogo, home, etc.
     */
    const rutaNormalizada = normalizarUrl(config.url)
    const esComunidad = rutaNormalizada.startsWith('/api/foro')
    const esTiendaSocial = rutaNormalizada.startsWith('/api/tienda/productos')

    if (token && (!publica || (esComunidad && rutaNormalizada !== '/api/foro/visitantes/validar') || esTiendaSocial)) {
      config.headers.Authorization = `Bearer ${token}`
    } else {
      delete config.headers.Authorization
    }

    if (config.data instanceof FormData) {
      delete config.headers['Content-Type']
      delete config.headers['content-type']
    } else {
      config.headers['Content-Type'] =
        config.headers['Content-Type'] || 'application/json'
    }

    return config
  },
  (error) => Promise.reject(error)
)

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error?.response?.status
    const url = error?.config?.url

    let data = error?.response?.data

    if (data instanceof Blob) {
      data = await leerBlobError(data)
    }

    let mensajeError =
      data?.mensaje ||
      data?.error ||
      data?.message ||
      error?.message ||
      'Error desconocido'

    if (error?.code === 'ECONNABORTED') {
      mensajeError = 'La operación tardó demasiado. Revisa la conexión o inténtalo de nuevo.'
    } else if (!error?.response && error?.request) {
      mensajeError = 'No se pudo conectar con el servidor. Comprueba que el backend esté iniciado.'
    }

    error.mensajeSeguro = mensajeError

    if (status === 401) {
      /*
       * MUY IMPORTANTE:
       * Si una ruta pública falla con 401, NO mandamos al login.
       * Así /noticias/:id, catálogo, donaciones meta, etc. no redirigen.
       */
      if (esRutaPublica(url, error?.config?.method)) {
        return Promise.reject(error)
      }

      limpiarSesionPestana()

      if (router.currentRoute.value.name !== 'Login') {
        router.push({
          name: 'Login',
          query: {
            redirect: router.currentRoute.value.fullPath,
            mensaje: 'Sesión expirada. Inicia sesión de nuevo.'
          }
        })
      }
    }

    return Promise.reject(error)
  }
)

export function getTokenSesion() {
  return obtenerToken()
}

export function cerrarSesionPestana() {
  limpiarSesionPestana()
}

export default api