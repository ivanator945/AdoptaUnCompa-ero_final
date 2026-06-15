import { reactive, readonly } from 'vue'
import { useCartStore } from '@/stores/cart'

const STORAGE_KEY = 'adopta-auth'

function normalizarRol(rol) {
  if (!rol) return null

  return String(rol)
    .replace('ROLE_', '')
    .toUpperCase()
}

function normalizarRoles(roles, rol) {
  const lista = Array.isArray(roles) ? roles : []

  const normalizadas = lista.map((r) => String(r).toUpperCase())

  if (rol) {
    const rolNormalizado = normalizarRol(rol)
    normalizadas.push(`ROLE_${rolNormalizado}`)
  }

  return [...new Set(normalizadas)]
}

function cargarEstadoInicial() {
  const tokenDirecto = sessionStorage.getItem('token') || localStorage.getItem('token')
  const guardado = sessionStorage.getItem(STORAGE_KEY) || localStorage.getItem(STORAGE_KEY)

  if (!guardado) {
    return {
      autenticado: !!tokenDirecto,
      email: null,
      nombre: null,
      fotoPerfil: null,
      rol: null,
      roles: [],
      token: tokenDirecto || null
    }
  }

  try {
    const parsed = JSON.parse(guardado)

    const token =
      parsed?.token ||
      parsed?.jwt ||
      parsed?.accessToken ||
      tokenDirecto ||
      null

    const rol = normalizarRol(parsed?.rol)

    return {
      autenticado: !!token,
      email: parsed?.email || parsed?.usuario?.email || null,
      nombre: parsed?.nombre || parsed?.usuario?.nombre || parsed?.user?.nombre || null,
      fotoPerfil: parsed?.fotoPerfil || parsed?.usuario?.fotoPerfil || parsed?.user?.fotoPerfil || null,
      rol,
      roles: normalizarRoles(parsed?.roles, rol),
      token
    }
  } catch {
    sessionStorage.removeItem(STORAGE_KEY)
    localStorage.removeItem(STORAGE_KEY)

    return {
      autenticado: !!tokenDirecto,
      email: null,
      nombre: null,
      fotoPerfil: null,
      rol: null,
      roles: [],
      token: tokenDirecto || null
    }
  }
}

const state = reactive(cargarEstadoInicial())

const persistir = () => {
  const data = {
    autenticado: state.autenticado,
    email: state.email,
    nombre: state.nombre,
    fotoPerfil: state.fotoPerfil,
    rol: state.rol,
    roles: state.roles,
    token: state.token
  }

  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(data))

  if (state.token) {
    sessionStorage.setItem('token', state.token)
  } else {
    sessionStorage.removeItem('token')
    localStorage.removeItem('token')
  }
}

function recargarCarritoSeguro() {
  try {
    const cart = useCartStore()

    if (cart && typeof cart.recargarCarritoUsuarioActual === 'function') {
      cart.recargarCarritoUsuarioActual()
    }
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
  }
}

export const authStore = {
  state: readonly(state),

  login(authData) {
    const token =
      authData?.token ||
      authData?.jwt ||
      authData?.accessToken ||
      null

    const email =
      authData?.email ||
      authData?.usuario?.email ||
      null

    const rol = normalizarRol(authData?.rol)

    state.autenticado = !!token
    state.email = email
    state.nombre = authData?.nombre || authData?.usuario?.nombre || authData?.user?.nombre || email
    state.fotoPerfil = authData?.fotoPerfil || authData?.usuario?.fotoPerfil || authData?.user?.fotoPerfil || null
    state.rol = rol
    state.roles = normalizarRoles(authData?.roles, rol)
    state.token = token

    persistir()
    recargarCarritoSeguro()
  },

  logout() {
    state.autenticado = false
    state.email = null
    state.nombre = null
    state.fotoPerfil = null
    state.rol = null
    state.roles = []
    state.token = null

    sessionStorage.removeItem(STORAGE_KEY)
    localStorage.removeItem(STORAGE_KEY)
    sessionStorage.removeItem('token')
    localStorage.removeItem('token')

    recargarCarritoSeguro()
  },

  sincronizarDesdeStorage() {
    const nuevoEstado = cargarEstadoInicial()

    state.autenticado = nuevoEstado.autenticado
    state.email = nuevoEstado.email
    state.nombre = nuevoEstado.nombre
    state.fotoPerfil = nuevoEstado.fotoPerfil
    state.rol = nuevoEstado.rol
    state.roles = nuevoEstado.roles
    state.token = nuevoEstado.token

    recargarCarritoSeguro()
  },

  esAdmin() {
    return (
      state.rol === 'ADMIN' ||
      state.roles.includes('ROLE_ADMIN') ||
      state.roles.includes('ADMIN')
    )
  },

  esCliente() {
    return (
      state.rol === 'CLIENTE' ||
      state.roles.includes('ROLE_CLIENTE') ||
      state.roles.includes('CLIENTE')
    )
  },

  esEspecialista() {
    return (
      state.rol === 'ESPECIALISTA' ||
      state.roles.includes('ROLE_ESPECIALISTA') ||
      state.roles.includes('ESPECIALISTA')
    )
  },

  actualizarPerfil(datos = {}) {
    if (Object.prototype.hasOwnProperty.call(datos, 'nombre')) {
      state.nombre = datos.nombre || state.nombre
    }

    if (Object.prototype.hasOwnProperty.call(datos, 'fotoPerfil')) {
      state.fotoPerfil = datos.fotoPerfil || null
    }

    persistir()
  }
}
