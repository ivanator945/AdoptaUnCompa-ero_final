<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { authStore } from '@/stores/auth'
import { authService } from '@/services/authService'
import { useCartStore } from '@/stores/cart'
import { chatService } from '@/services/chatService'
import { citaService } from '@/services/citaService'

const router = useRouter()
const cart = useCartStore()

const avataresComunidad = ['🐶','🐱','🐰','🐦','🐹','🐾','🦊','🐼','🐨','🦁','🐯','🐸']

const esEmojiAvatar = (valor = '') => {
  const v = String(valor || '').trim()
  return avataresComunidad.includes(v) || /^[\p{Emoji_Presentation}\p{Extended_Pictographic}](?:\uFE0F)?$/u.test(v)
}

const normalizarImagen = (url = '') => {
  const u = String(url || '').trim()
  if (!u || esEmojiAvatar(u)) return ''
  if (u.startsWith('http') || u.startsWith('/img/')) return u
  if (u.startsWith('/uploads')) return `http://localhost:8080${u}`
  return u
}

const usuarioImagen = computed(() => normalizarImagen(authStore.state.fotoPerfil))
const usuarioAvatarEmoji = computed(() => {
  const foto = String(authStore.state.fotoPerfil || '').trim()
  return esEmojiAvatar(foto) ? foto : '🐾'
})
const usuarioNombreVisible = computed(() => authStore.state.nombre || authStore.state.email || 'Mi cuenta')


// =====================
// NOTIFICACIONES COMUNIDAD
// =====================

const campanaAbierta = ref(false)
const solicitudesComunidad = ref({
  recibidas: [],
  enviadas: [],
  pendientes: 0
})
const notificacionesSistema = ref({
  comunidad: 0,
  privados: 0,
  soporte: 0,
  citas: 0,
  items: []
})
const toastSistema = ref(null)
let intervaloComunidad = null
let toastTimer = null
const identidadNotificaciones = ref({ cargada: false, idUsuario: null, email: '', nombres: [] })

const claveNotificaciones = computed(() => `patitas-notificaciones-${authStore.state.email || authStore.state.idUsuario || 'anon'}`)
const claveBandejaNotificaciones = computed(() => `${claveNotificaciones.value}-bandeja`)
const totalNotificaciones = computed(() => {
  return Number(solicitudesComunidad.value?.pendientes || 0) + Number(notificacionesSistema.value?.items?.length || 0)
})

const leerEstadoNotificaciones = () => {
  try { return JSON.parse(localStorage.getItem(claveNotificaciones.value) || '{}') || {} } catch { return {} }
}
const guardarEstadoNotificaciones = (estado) => {
  try { localStorage.setItem(claveNotificaciones.value, JSON.stringify(estado || {})) } catch {}
}
const normalizarTextoIdentidad = (valor = '') => String(valor || '').trim().toLowerCase()
const cargarIdentidadNotificaciones = async () => {
  if (identidadNotificaciones.value.cargada) return identidadNotificaciones.value
  const nombres = [authStore.state.nombre, authStore.state.email]
  let idUsuario = authStore.state.idUsuario || null
  let email = authStore.state.email || ''
  try {
    const resp = await chatService.me()
    const me = resp.data || {}
    idUsuario = me.idUsuario || idUsuario
    email = me.email || email
    nombres.push(me.nombrePublico, me.nombre, me.email)
  } catch {}
  identidadNotificaciones.value = {
    cargada: true,
    idUsuario: idUsuario ? Number(idUsuario) : null,
    email: normalizarTextoIdentidad(email),
    nombres: [...new Set(nombres.map(normalizarTextoIdentidad).filter(Boolean))]
  }
  return identidadNotificaciones.value
}
const esActividadPropia = (item = {}) => {
  const identidad = identidadNotificaciones.value || {}
  const id = identidad.idUsuario
  const idsPosibles = [item.idUsuario, item.idAutor, item.ultimoIdUsuario, item.deIdUsuario, item.usuarioId, item.idRemitente]
    .map((v) => Number(v))
    .filter((v) => Number.isFinite(v) && v > 0)
  if (id && idsPosibles.includes(Number(id))) return true

  const email = identidad.email
  const emailsPosibles = [item.email, item.usuarioEmail, item.autorEmail, item.deEmail]
    .map(normalizarTextoIdentidad)
    .filter(Boolean)
  if (email && emailsPosibles.includes(email)) return true

  const nombres = Array.isArray(identidad.nombres) ? identidad.nombres : []
  const nombresPosibles = [item.autor, item.nombre, item.usuarioNombre, item.ultimoAutor, item.deNombre]
    .map(normalizarTextoIdentidad)
    .filter(Boolean)
  return nombresPosibles.some((n) => nombres.includes(n))
}
const actualizarContadoresDesdeItems = () => {
  const items = Array.isArray(notificacionesSistema.value.items) ? notificacionesSistema.value.items : []
  notificacionesSistema.value.comunidad = items.filter((i) => i.tipo === 'comunidad').length
  notificacionesSistema.value.privados = items.filter((i) => i.tipo === 'privados').length
  notificacionesSistema.value.soporte = items.filter((i) => i.tipo === 'soporte').length
  notificacionesSistema.value.citas = items.filter((i) => i.tipo === 'citas').length
}
const guardarBandejaNotificaciones = () => {
  try { localStorage.setItem(claveBandejaNotificaciones.value, JSON.stringify(notificacionesSistema.value.items || [])) } catch {}
}
const cargarBandejaNotificaciones = () => {
  try {
    const items = JSON.parse(localStorage.getItem(claveBandejaNotificaciones.value) || '[]')
    notificacionesSistema.value.items = Array.isArray(items) ? items.slice(0, 30) : []
  } catch {
    notificacionesSistema.value.items = []
  }
  actualizarContadoresDesdeItems()
}
const eliminarNotificacion = (id) => {
  notificacionesSistema.value.items = (notificacionesSistema.value.items || []).filter((i) => i.id !== id)
  actualizarContadoresDesdeItems()
  guardarBandejaNotificaciones()
}
const eliminarTodasNotificaciones = () => {
  notificacionesSistema.value.items = []
  actualizarContadoresDesdeItems()
  guardarBandejaNotificaciones()
}
const selloElemento = (item = {}) => String(item.idMensaje || item.idCita || item.soporteKey || item.ultimaFecha || item.fecha || item.fechaCita || '')
const maxFecha = (items = [], campos = ['fecha', 'ultimaFecha', 'fechaCita']) => {
  let max = ''
  for (const it of Array.isArray(items) ? items : []) {
    for (const c of campos) {
      const v = String(it?.[c] || '')
      if (v && v > max) max = v
    }
  }
  return max
}
const agregarNotificacionLocal = (tipo, titulo, mensaje, destino, extra = {}) => {
  const id = extra.id || `${tipo}-${extra.sello || Date.now()}-${Math.random().toString(36).slice(2, 7)}`
  const existente = (notificacionesSistema.value.items || []).some((i) => i.id === id)
  if (!existente) {
    notificacionesSistema.value.items = [{
      id,
      tipo,
      titulo,
      mensaje,
      destino,
      fecha: new Date().toISOString(),
      autor: extra.autor || '',
      icono: extra.icono || '🔔'
    }, ...(notificacionesSistema.value.items || [])].slice(0, 30)
    actualizarContadoresDesdeItems()
    guardarBandejaNotificaciones()
  }
  toastSistema.value = { tipo, titulo, mensaje, destino }
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toastSistema.value = null }, 7000)
}

const cargarNotificacionesComunidad = async () => {
  if (!authStore.state.autenticado) {
    solicitudesComunidad.value = { recibidas: [], enviadas: [], pendientes: 0 }
    notificacionesSistema.value = { comunidad: 0, privados: 0, soporte: 0, citas: 0, items: [] }
    return
  }

  await cargarIdentidadNotificaciones()
  const estado = leerEstadoNotificaciones()

  try {
    const resp = await chatService.solicitudesPrivado()
    solicitudesComunidad.value = resp.data || { recibidas: [], enviadas: [], pendientes: 0 }
  } catch {
    solicitudesComunidad.value = { recibidas: [], enviadas: [], pendientes: 0 }
  }

  try {
    const respGeneral = await chatService.listarGeneral()
    const general = Array.isArray(respGeneral.data) ? respGeneral.data : []
    const ultimoAjeno = [...general].reverse().find((m) => !esActividadPropia(m))
    const sello = selloElemento(ultimoAjeno)
    if (sello) {
      if (estado.general && estado.general !== sello) {
        agregarNotificacionLocal('comunidad', 'Comunidad', `${ultimoAjeno?.autor || 'Alguien'}: ${String(ultimoAjeno?.mensaje || 'Nuevo mensaje').slice(0, 80)}`, '/comunidad?tab=general', { sello, autor: ultimoAjeno?.autor, icono: '💬' })
      }
      estado.general = sello
    }
  } catch {}

  try {
    const respPrivados = await chatService.conversaciones()
    const conversaciones = Array.isArray(respPrivados.data) ? respPrivados.data : []
    const conversacionesAjenas = conversaciones.filter((c) => !esActividadPropia(c))
    const sello = maxFecha(conversacionesAjenas, ['ultimaFecha'])
    const primera = conversacionesAjenas[0]
    if (sello) {
      if (estado.privados && estado.privados !== sello) {
        agregarNotificacionLocal('privados', 'Privado', `${primera?.nombre || 'Usuario'} te ha escrito por privado`, `/comunidad?tab=privado${primera?.idUsuario ? `&user=${primera.idUsuario}` : ''}`, { sello, autor: primera?.nombre, icono: '✉️' })
      }
      estado.privados = sello
    }
  } catch {}

  try {
    let soporte = []
    if (authStore.esAdmin && authStore.esAdmin()) {
      const resp = await chatService.adminSoporteConversaciones()
      soporte = Array.isArray(resp.data) ? resp.data : []
    } else {
      const resp = await chatService.listarSoporte()
      soporte = Array.isArray(resp.data) ? resp.data : []
    }
    const soporteAjeno = soporte.filter((s) => !esActividadPropia(s))
    const sello = maxFecha(soporteAjeno, ['ultimaFecha', 'fecha'])
    const primero = soporteAjeno[soporteAjeno.length - 1] || soporteAjeno[0]
    if (sello) {
      if (estado.soporte && estado.soporte !== sello) {
        const destino = authStore.esAdmin && authStore.esAdmin() ? '/admin/comunidad#soporte-patitas' : '/comunidad?tab=soporte'
        agregarNotificacionLocal('soporte', 'Soporte Patitas', `${primero?.nombre || primero?.autor || primero?.ultimoAutor || 'Soporte'}: nueva actividad`, destino, { sello, autor: primero?.nombre || primero?.autor || primero?.ultimoAutor, icono: '🛟' })
      }
      estado.soporte = sello
    }
  } catch {}

  try {
    let citas = []
    if (authStore.esEspecialista && authStore.esEspecialista()) {
      const resp = await citaService.listarMisCitasEspecialista()
      citas = Array.isArray(resp.data) ? resp.data : []
    } else if (authStore.esCliente && authStore.esCliente()) {
      const resp = await citaService.listarMias()
      citas = Array.isArray(resp.data) ? resp.data : []
    }
    const sello = maxFecha(citas, ['fechaCancelacion', 'fechaCita']) + ':' + String(citas.length)
    const cancelada = citas.find((c) => String(c?.estado || '').toUpperCase() === 'CANCELADA')
    const primera = cancelada || citas[0]
    if (sello && sello !== ':0') {
      if (estado.citas && estado.citas !== sello) {
        const destino = authStore.esEspecialista && authStore.esEspecialista() ? '/especialista-panel' : '/area-personal#mis-citas'
        const texto = cancelada ? `Cita cancelada: ${cancelada?.motivoCancelacion || 'revisa el motivo'}` : `Nueva actualización de cita${primera?.nombreUsuario ? ` con ${primera.nombreUsuario}` : ''}`
        agregarNotificacionLocal('citas', 'Citas', texto, destino, { sello, autor: primera?.nombreUsuario || primera?.nombreCliente || '', icono: '📅' })
      }
      estado.citas = sello
    }
  } catch {}

  guardarEstadoNotificaciones(estado)
}
const toggleCampana = async () => {
  campanaAbierta.value = !campanaAbierta.value
  if (campanaAbierta.value) {
    await cargarNotificacionesComunidad()
  }
}

const navegarNotificacion = (destino = '/comunidad', tipo = '', id = '') => {
  if (id) eliminarNotificacion(id)
  toastSistema.value = null
  cerrarCampana()
  cerrarMenu()
  router.push(destino)
}

const cerrarCampana = () => {
  campanaAbierta.value = false
}

const irComunidadSolicitudes = () => {
  cerrarCampana()
  cerrarMenu()
  router.push('/comunidad?tab=solicitudes')
}


// =====================
// CARRITO
// =====================

onMounted(() => {
  if (cart && typeof cart.recargarCarritoUsuarioActual === 'function') {
    cart.recargarCarritoUsuarioActual()
  }

  cargarBandejaNotificaciones()
  cargarNotificacionesComunidad()
  intervaloComunidad = setInterval(cargarNotificacionesComunidad, 15000)
})

onBeforeUnmount(() => {
  clearInterval(intervaloComunidad)
  clearTimeout(toastTimer)
})

// =====================
// MENU MOBILE
// =====================

const menuAbierto = ref(false)

const toggleMenu = () => {
  menuAbierto.value = !menuAbierto.value
}

const cerrarMenu = () => {
  menuAbierto.value = false
  cerrarDropdownCliente()
  cerrarCampana()
}

// =====================
// DROPDOWN CLIENTE
// =====================

const dropdownCliente = ref(false)

const toggleDropdownCliente = () => {
  dropdownCliente.value = !dropdownCliente.value
}

const cerrarDropdownCliente = () => {
  dropdownCliente.value = false
}

// =====================
// LOGOUT
// =====================

const cerrarSesion = async () => {
  try {
    await authService.logout()
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
  } finally {
    cerrarMenu()
    authStore.logout()
    router.push('/')
  }
}
</script>

<template>
  <header class="cabecera">

    <!-- LOGO -->
    <div class="logo">
      <RouterLink
        to="/"
        class="logo-link"
        @click="cerrarMenu"
      >
        <i class="bi bi-heart-fill icon-logo"></i>
        <span>AdoptaUnCompañero</span>
      </RouterLink>
    </div>

    <!-- BOTÓN MOBILE -->
    <button
      class="menu-toggle"
      :class="{ 'is-active': menuAbierto }"
      @click="toggleMenu"
      aria-label="Menú"
    >
      <span class="line"></span>
      <span class="line"></span>
      <span class="line"></span>
    </button>

    <!-- NAV -->
    <div
      class="nav-container"
      :class="{ 'is-open': menuAbierto }"
    >

      <nav class="nav-principal">

        <!-- ===================== -->
        <!-- FIJO -->
        <!-- ===================== -->

        <RouterLink
          to="/"
          @click="cerrarMenu"
        >
          Inicio
        </RouterLink>

        <RouterLink
          to="/catalogo"
          @click="cerrarMenu"
        >
          Catálogo
        </RouterLink>

        <RouterLink
          to="/noticias"
          @click="cerrarMenu"
        >
          Noticias
        </RouterLink>

        <RouterLink
          to="/especialistas"
          @click="cerrarMenu"
        >
          Especialistas
        </RouterLink>

        <RouterLink
          to="/comunidad"
          @click="cerrarMenu"
        >
          Comunidad
        </RouterLink>

        <RouterLink
          v-if="!(authStore.state.autenticado && (authStore.esCliente() || authStore.esAdmin()))"
          to="/tienda"
          class="nav-destacado"
          @click="cerrarMenu"
        >
          <i class="bi bi-shop"></i>
          Store
        </RouterLink>

        <RouterLink
          v-if="!(authStore.state.autenticado && (authStore.esCliente() || authStore.esAdmin()))"
          to="/donaciones"
          class="nav-destacado"
          @click="cerrarMenu"
        >
          <i class="bi bi-heart-fill"></i>
          Donaciones
        </RouterLink>

        <!-- ===================== -->
        <!-- CLIENTE -->
        <!-- ===================== -->

        <template v-if="authStore.state.autenticado && authStore.esCliente() && !(authStore.esEspecialista && authStore.esEspecialista())">

          <div class="dropdown-cliente">

            <button
              class="dropdown-btn"
              type="button"
              @click="toggleDropdownCliente"
            >
              <img
                v-if="usuarioImagen"
                class="cuenta-avatar"
                :src="usuarioImagen"
                alt="Perfil"
              />
              <span v-else class="cuenta-avatar cuenta-avatar-emoji" aria-hidden="true">{{ usuarioAvatarEmoji }}</span>

              <span>Mi cuenta</span>

              <i class="bi bi-chevron-down"></i>
            </button>

            <div
              v-if="dropdownCliente"
              class="dropdown-menu"
            >

              <RouterLink
                to="/area-personal"
                @click="cerrarMenu"
              >
                Mi Área
              </RouterLink>

              <RouterLink
                to="/tienda"
                @click="cerrarMenu"
              >
                <i class="bi bi-shop"></i>
                Store
              </RouterLink>

              <RouterLink
                to="/donaciones"
                @click="cerrarMenu"
              >
                <i class="bi bi-heart-fill"></i>
                Donaciones
              </RouterLink>

              <RouterLink
                to="/favoritos"
                @click="cerrarMenu"
              >
                Favoritos
              </RouterLink>

              <RouterLink
                to="/mis-solicitudes"
                @click="cerrarMenu"
              >
                Mis Solicitudes
              </RouterLink>

              <RouterLink
                to="/mis-pedidos"
                @click="cerrarMenu"
              >
                Mis Pedidos
              </RouterLink>

              <RouterLink
                to="/mis-donaciones"
                @click="cerrarMenu"
              >
                Mis Donaciones
              </RouterLink>

              <button
                class="logout-dropdown"
                type="button"
                @click="cerrarSesion"
              >
                Cerrar sesión
              </button>

            </div>

          </div>

        </template>

        <!-- ===================== -->
        <!-- ESPECIALISTA -->
        <!-- ===================== -->

        <template v-if="authStore.state.autenticado && authStore.esEspecialista && authStore.esEspecialista() && !authStore.esAdmin()">

          <div class="dropdown-cliente especialista-account-menu">

            <button
              class="dropdown-btn"
              type="button"
              @click="toggleDropdownCliente"
            >
              <img
                v-if="usuarioImagen"
                class="cuenta-avatar"
                :src="usuarioImagen"
                alt="Perfil"
              />
              <span v-else class="cuenta-avatar cuenta-avatar-emoji" aria-hidden="true">{{ usuarioAvatarEmoji }}</span>
              <span>Mi cuenta</span>
              <i class="bi bi-chevron-down"></i>
            </button>

            <div
              v-if="dropdownCliente"
              class="dropdown-menu"
            >
              <RouterLink to="/area-personal" @click="cerrarMenu">Mi Área</RouterLink>
              <RouterLink to="/especialista-panel" @click="cerrarMenu"><i class="bi bi-calendar-heart"></i> Panel Especialista</RouterLink>
              <RouterLink to="/tienda" @click="cerrarMenu"><i class="bi bi-shop"></i> Store</RouterLink>
              <RouterLink to="/donaciones" @click="cerrarMenu"><i class="bi bi-heart-fill"></i> Donaciones</RouterLink>
              <button class="logout-dropdown danger" type="button" @click="cerrarSesion"><i class="bi bi-box-arrow-right"></i> Salir</button>
            </div>

          </div>

        </template>

        <!-- ===================== -->
        <!-- ADMIN -->
        <!-- ===================== -->

        <template v-if="authStore.esAdmin()">

          <div class="dropdown-cliente admin-account-menu">

            <button
              class="dropdown-btn"
              type="button"
              @click="toggleDropdownCliente"
            >
              <img
                v-if="usuarioImagen"
                class="cuenta-avatar"
                :src="usuarioImagen"
                alt="Perfil"
              />
              <span v-else class="cuenta-avatar cuenta-avatar-emoji" aria-hidden="true">{{ usuarioAvatarEmoji }}</span>
              <span>Mi cuenta</span>
              <i class="bi bi-chevron-down"></i>
            </button>

            <div
              v-if="dropdownCliente"
              class="dropdown-menu"
            >
              <RouterLink to="/area-personal" @click="cerrarMenu">Mi Área</RouterLink>
              <RouterLink to="/tienda" @click="cerrarMenu"><i class="bi bi-shop"></i> Store</RouterLink>
              <RouterLink to="/donaciones" @click="cerrarMenu"><i class="bi bi-heart-fill"></i> Donaciones</RouterLink>
              <RouterLink v-if="authStore.esEspecialista && authStore.esEspecialista()" to="/especialista-panel" @click="cerrarMenu"><i class="bi bi-calendar-heart"></i> Panel Especialista</RouterLink>
              <RouterLink to="/admin" @click="cerrarMenu"><i class="bi bi-speedometer2"></i> Panel Admin</RouterLink>
              <button class="logout-dropdown danger" type="button" @click="cerrarSesion"><i class="bi bi-box-arrow-right"></i> Salir</button>
            </div>

          </div>

        </template>

      </nav>

      <!-- ===================== -->
      <!-- ACCIONES -->
      <!-- ===================== -->

      <div class="acciones">


        <!-- NOTIFICACIONES COMUNIDAD -->

        <div
          v-if="authStore.state.autenticado"
          class="notificaciones-comunidad"
        >
          <button
            type="button"
            class="btn-campana"
            title="Notificaciones de Comunidad"
            @click="toggleCampana"
          >
            <i class="bi bi-bell-fill"></i>

            <span
              v-if="totalNotificaciones > 0"
              class="contador-campana"
            >
              {{ totalNotificaciones }}
            </span>
          </button>

          <div
            v-if="campanaAbierta"
            class="campana-dropdown"
          >
            <div class="campana-title-row">
              <strong>Notificaciones</strong>
              <button v-if="notificacionesSistema.items.length" type="button" class="campana-trash-all" title="Eliminar todas" @click.stop="eliminarTodasNotificaciones">
                <i class="bi bi-trash3"></i> Todas
              </button>
            </div>

            <p v-if="totalNotificaciones === 0">
              No tienes notificaciones nuevas.
            </p>

            <button
              v-if="solicitudesComunidad.pendientes > 0"
              type="button"
              class="campana-item"
              @click="irComunidadSolicitudes"
            >
              <span>🤝</span>
              <b>Comunidad</b>
              <small>{{ solicitudesComunidad.pendientes }} solicitud(es) de privado.</small>
            </button>

            <div v-if="notificacionesSistema.items.length" class="campana-list">
              <div v-for="n in notificacionesSistema.items" :key="n.id" class="campana-item-wrap">
                <button type="button" class="campana-item campana-item-rich" @click="navegarNotificacion(n.destino, n.tipo, n.id)">
                  <span>{{ n.icono || '🔔' }}</span>
                  <b>{{ n.titulo }}</b>
                  <small>{{ n.mensaje }}</small>
                </button>
                <button type="button" class="campana-trash-one" title="Eliminar esta notificación" @click.stop="eliminarNotificacion(n.id)">
                  <i class="bi bi-trash3"></i>
                </button>
              </div>
            </div>

            <button
              type="button"
              class="campana-link"
              @click="navegarNotificacion('/comunidad')"
            >
              Ir a Comunidad
            </button>
          </div>
        </div>

        <!-- CARRITO GLOBAL -->

        <RouterLink
          to="/carrito"
          class="btn-carrito"
          @click="cerrarMenu"
          title="Ver carrito"
        >

          <i class="bi bi-cart-fill"></i>

          <span class="carrito-label">
            Carrito
          </span>

          <span
            v-if="cart.totalItems() > 0"
            class="contador-carrito"
          >
            {{ cart.totalItems() }}
          </span>

        </RouterLink>

        <!-- LOGIN / REGISTRO -->

        <template v-if="!authStore.state.autenticado">

          <RouterLink
            to="/login"
            class="btn-login"
            @click="cerrarMenu"
          >
            Iniciar sesión
          </RouterLink>

          <RouterLink
            to="/registro"
            class="btn-registro"
            @click="cerrarMenu"
          >
            Registrarse
          </RouterLink>

        </template>

        <!-- USER -->

        <template v-else>

          <span class="usuario-mini">
            <span>{{ usuarioNombreVisible }}</span>
          </span>

        </template>

      </div>

    </div>

    <div v-if="toastSistema" class="global-toast" @click="navegarNotificacion(toastSistema.destino, toastSistema.tipo)">
      <strong>{{ toastSistema.titulo }}</strong>
      <span>{{ toastSistema.mensaje }}</span>
    </div>

  </header>

  <!-- OVERLAY -->

  <div
    v-if="menuAbierto"
    class="menu-overlay"
    @click="cerrarMenu"
  ></div>
</template>

<style scoped>

/* ===================== */
/* HEADER */
/* ===================== */

.cabecera {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background-color: var(--color-primario);
  color: white;
  padding: 0.8rem clamp(14px, 3vw, 5%);
  position: sticky;
  top: 0;
  z-index: 1000;
  min-height: 70px;
  height: auto;
  width: 100%;
  max-width: 100vw;
  box-sizing: border-box;
  backdrop-filter: blur(10px);
}

/* ===================== */
/* LOGO */
/* ===================== */

.logo-link {
  display: flex;
  align-items: center;
  gap: 10px;
  color: white;
  font-weight: 800;
  text-decoration: none;
  font-size: clamp(0.95rem, 1.2vw, 1.1rem);
  white-space: nowrap;
}

.icon-logo {
  font-size: 1.2rem;
}

/* ===================== */
/* NAV */
/* ===================== */

.nav-container {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: clamp(0.7rem, 1.4vw, 2rem);
  min-width: 0;
  max-width: 100%;
  box-sizing: border-box;
}

.nav-principal {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: clamp(5px, 0.7vw, 10px);
  min-width: 0;
  flex-wrap: wrap;
}

.nav-principal a {
  color: rgba(255,255,255,0.88);
  text-decoration: none;
  padding: 8px clamp(9px, 0.9vw, 15px);
  border-radius: 12px;
  transition: all 0.25s ease;
  font-weight: 500;
  white-space: nowrap;
}

.nav-principal a:hover {
  background: rgba(255,255,255,0.14);
  color: white;
}

.nav-destacado {
  background: rgba(255,255,255,0.08);
  display: flex;
  align-items: center;
  gap: 8px;
}

/* ===================== */
/* DROPDOWN CLIENTE */
/* ===================== */

.dropdown-cliente {
  position: relative;
}

.dropdown-btn {
  background: rgba(255,255,255,0.12);
  border: 1px solid rgba(255,255,255,0.08);
  color: white;
  padding: 9px 15px;
  border-radius: 50px;
  cursor: pointer;
  display: flex;
  gap: 8px;
  align-items: center;
  font-weight: 600;
  transition: all 0.25s ease;
}

.dropdown-btn:hover {
  background: rgba(255,255,255,0.2);
}

.dropdown-menu {
  position: absolute;
  top: 115%;
  right: 0;
  background: white;
  min-width: 220px;
  border-radius: 18px;
  overflow: hidden;
  box-shadow: 0 15px 35px rgba(0,0,0,0.18);
  display: flex;
  flex-direction: column;
  z-index: 2000;
  animation: fadeIn 0.2s ease;
}

.dropdown-menu a,
.logout-dropdown {
  padding: 13px 16px;
  text-decoration: none;
  color: #111827;
  background: white;
  border: none;
  text-align: left;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 500;
  transition: background 0.2s ease;
}

.dropdown-menu a:hover,
.logout-dropdown:hover {
  background: #f5f5f5;
}

.logout-dropdown.danger {
  color: #dc3545;
  font-weight: 800;
}

/* ===================== */
/* ADMIN */
/* ===================== */

.admin-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.admin-link,
.logout-admin {
  border: none;
  text-decoration: none;
  padding: 10px 16px;
  border-radius: 14px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.25s ease;
  cursor: pointer;
  font-size: 0.95rem;
}

.admin-link {
  background: rgba(255,255,255,0.12);
  color: white;
  backdrop-filter: blur(8px);
}

.admin-link:hover {
  background: rgba(255,255,255,0.22);
  transform: translateY(-1px);
}

.logout-admin {
  background: rgba(220,53,69,0.15);
  color: #ffd5d9;
  border: 1px solid rgba(255,255,255,0.08);
}

.logout-admin:hover {
  background: rgba(220,53,69,0.3);
  color: white;
  transform: translateY(-1px);
}

/* ===================== */
/* ACCIONES */
/* ===================== */

.acciones {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: clamp(8px, 1vw, 15px);
  min-width: 0;
  flex-shrink: 1;
}

.btn-login,
.btn-registro {
  padding: 9px 17px;
  border-radius: 50px;
  font-weight: 700;
  text-decoration: none;
  transition: all 0.25s ease;
}

.btn-login {
  background: white;
  color: var(--color-primario);
}

.btn-login:hover {
  transform: translateY(-1px);
}

.btn-registro {
  background: #1e293b;
  color: white;
}

.btn-registro:hover {
  background: #334155;
}

.usuario-mini {
  display: flex;
  gap: 7px;
  align-items: center;
  padding: 8px 12px;
  background: rgba(0,0,0,0.16);
  border-radius: 30px;
  font-size: 0.85rem;
}

.cuenta-avatar {
  width: 28px;
  height: 28px;
  border-radius: 999px;
  object-fit: cover;
}

.cuenta-avatar-emoji {
  display: inline-grid;
  place-items: center;
  background: #eaf7ef;
  color: #198754;
  font-size: 1.15rem;
  line-height: 1;
}

.usuario-mini-avatar {
  width: 30px;
  height: 30px;
  border-radius: 999px;
  object-fit: cover;
  background: white;
  border: 2px solid rgba(255,255,255,0.7);
}

/* ===================== */
/* CARRITO */
/* ===================== */

.btn-carrito {
  position: relative;
  color: white;
  background: #198754;
  padding: 10px 14px;
  border-radius: 14px;
  text-decoration: none;
  font-size: 0.95rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  transition: all 0.25s ease;
  font-weight: 700;
  min-width: 96px;
}

.btn-carrito:hover {
  background: #157347;
  transform: translateY(-1px);
}

.carrito-label {
  font-size: 0.9rem;
}

.contador-carrito {
  position: absolute;
  top: -9px;
  right: -10px;
  min-width: 23px;
  height: 23px;
  padding: 0 7px;
  background: #dc3545;
  color: white;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 900;
  line-height: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 3px 7px rgba(0,0,0,0.3);
}

/* ===================== */
/* MOBILE */
/* ===================== */

.menu-toggle {
  display: none;
  flex-direction: column;
  gap: 6px;
  background: none;
  border: none;
  cursor: pointer;
}

.line {
  width: 25px;
  height: 3px;
  background: white;
  border-radius: 10px;
}

@media (max-width: 1280px) {

  .menu-toggle {
    display: flex;
  }

  .nav-container {
    position: fixed;
    top: 0;
    right: 0;
    width: min(360px, 92vw);
    max-width: 92vw;
    height: 100dvh;
    background: var(--color-primario);
    flex-direction: column;
    align-items: stretch;
    justify-content: flex-start;
    gap: 16px;
    padding: 96px 18px 28px;
    transform: translateX(105%);
    transition: transform 0.3s ease;
    z-index: 1200;
    overflow-y: auto;
    overflow-x: hidden;
    box-shadow: -18px 0 35px rgba(0,0,0,0.25);
  }

  .nav-container.is-open {
    transform: translateX(0);
  }

  .nav-principal {
    flex-direction: column;
    align-items: stretch;
    width: 100%;
    flex-wrap: nowrap;
  }

  .acciones {
    flex-direction: column;
    width: 100%;
    align-items: stretch;
    margin-top: 20px;
  }

  .btn-carrito,
  .btn-login,
  .btn-registro {
    width: 100%;
    max-width: 100%;
    justify-content: center;
    box-sizing: border-box;
  }

  .admin-actions {
    flex-direction: column;
    width: 100%;
  }

  .admin-link,
  .logout-admin {
    width: 100%;
    justify-content: center;
  }

  .usuario-mini {
    justify-content: center;
  }

  .dropdown-menu {
    position: static;
    margin-top: 10px;
    width: 100%;
    min-width: 0;
    box-sizing: border-box;
  }

  .nav-principal a,
  .dropdown-btn,
  .admin-link,
  .logout-admin,
  .usuario-mini {
    max-width: 100%;
    overflow-wrap: anywhere;
    white-space: normal;
  }

  .contador-carrito {
    top: 4px;
    right: 18px;
  }
}

/* ===================== */
/* OVERLAY */
/* ===================== */

.menu-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.45);
  z-index: 999;
  backdrop-filter: blur(2px);
}

/* ===================== */
/* ANIMACIONES */
/* ===================== */

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(-6px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}


/* ===================== */
/* CAMPANA COMUNIDAD */
/* ===================== */

.notificaciones-comunidad {
  position: relative;
}

.btn-campana {
  position: relative;
  border: 1px solid rgba(255,255,255,0.35);
  background: rgba(255,255,255,0.16);
  color: white;
  border-radius: 999px;
  width: 42px;
  height: 42px;
  display: grid;
  place-items: center;
  cursor: pointer;
}

.contador-campana {
  position: absolute;
  top: -6px;
  right: -6px;
  background: #dc3545;
  color: white;
  min-width: 20px;
  height: 20px;
  border-radius: 999px;
  display: grid;
  place-items: center;
  font-size: 0.72rem;
  font-weight: 900;
  border: 2px solid var(--color-primario);
}

.campana-dropdown {
  position: absolute;
  right: 0;
  top: 52px;
  width: min(380px, calc(100vw - 28px));
  background: white;
  color: #111827;
  border-radius: 18px;
  box-shadow: 0 18px 45px rgba(15, 23, 42, 0.24);
  padding: 14px;
  z-index: 2000;
}

.campana-dropdown strong {
  color: #198754;
  font-weight: 950;
}

.campana-dropdown p {
  color: #667085;
  margin: 10px 0;
}

.campana-item,
.campana-link {
  width: 100%;
  border: 0;
  border-radius: 12px;
  padding: 10px;
  text-align: left;
  font-weight: 800;
  margin-top: 8px;
}

.campana-item {
  background: #eaf7ef;
  color: #198754;
}

.campana-link {
  background: #198754;
  color: white;
  text-align: center;
}

</style>

<style scoped>
.global-toast{position:fixed;left:22px;bottom:22px;background:#111827;color:white;border-radius:18px;padding:14px 18px;box-shadow:0 18px 45px rgba(15,23,42,.28);z-index:10050;display:grid;gap:3px;max-width:min(380px,calc(100vw - 44px));cursor:pointer}.global-toast strong{font-weight:950}.global-toast span{opacity:.88;overflow-wrap:anywhere}
.campana-item{overflow-wrap:anywhere;text-align:left}
.campana-title-row{display:flex;justify-content:space-between;align-items:center;gap:10px}.campana-trash-all{border:0;background:#fee2e2;color:#991b1b;border-radius:999px;padding:6px 10px;font-weight:900}.campana-list{display:grid;gap:8px;max-height:360px;overflow:auto;padding-right:4px}.campana-item-wrap{position:relative;display:grid;grid-template-columns:1fr auto;gap:6px;align-items:stretch}.campana-item-rich{display:grid!important;grid-template-columns:auto 1fr;gap:2px 8px;align-items:center}.campana-item-rich small{grid-column:2;color:#14532d;font-weight:700}.campana-trash-one{border:0;background:#fff1f2;color:#be123c;border-radius:12px;width:38px;font-weight:900}.global-toast{animation:toastSlideIn .22s ease}.global-toast:hover{transform:translateY(-2px)}@keyframes toastSlideIn{from{opacity:0;transform:translateY(12px)}to{opacity:1;transform:translateY(0)}}
</style>
