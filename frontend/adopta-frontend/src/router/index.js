import { createRouter, createWebHistory } from 'vue-router'
import { authStore } from '@/stores/auth'
import CarritoView from '@/views/CarritoView.vue'

const routes = [

  /* =========================
     PUBLICAS
  ========================= */

  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/HomeView.vue')
  },

  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue')
  },

  {
    path: '/registro',
    name: 'Registro',
    component: () => import('@/views/RegistroView.vue')
  },

  {
    path: '/catalogo',
    name: 'Catalogo',
    component: () => import('@/views/CatalogoView.vue')
  },

  {
    path: '/animal/:id',
    name: 'FichaAnimal',
    component: () => import('@/views/FichaAnimalView.vue'),
    props: true
  },

  {
    path: '/noticias',
    name: 'Noticias',
    component: () => import('@/views/NoticiasView.vue')
  },

  {
    path: '/noticias/:id',
    name: 'NoticiaDetalle',
    component: () => import('@/views/NoticiaDetalleView.vue'),
    props: true
  },

  {
    path: '/especialistas',
    name: 'Especialistas',
    component: () => import('@/views/EspecialistasView.vue')
  },
  {
    path: '/foro',
    redirect: '/comunidad'
  },

  {
    path: '/comunidad',
    name: 'Comunidad',
    component: () => import('@/views/ChatView.vue')
  },


  /* =========================
     TIENDA / PRODUCTOS
  ========================= */

  {
    path: '/tienda',
    name: 'Tienda',
    component: () => import('@/views/TiendaView.vue')
  },

  {
    path: '/producto/:id',
    name: 'ProductoDetalle',
    component: () => import('@/views/DetalleProductoView.vue'),
    props: true
  },

  {
    path: '/mis-pedidos',
    name: 'MisPedidos',
    component: () => import('@/views/MisPedidosView.vue'),
    meta: { requiereAuth: true }
  },

  {
    path: '/carrito',
    name: 'Carrito',
    component: CarritoView
  },

  /* =========================
     DONACIONES
  ========================= */

  {
    path: '/donaciones',
    name: 'Donaciones',
    component: () => import('@/views/DonacionesView.vue')
  },

  {
    path: '/mis-donaciones',
    name: 'MisDonaciones',
    component: () => import('@/views/MisDonacionesView.vue')
  },

  /* =========================
     AREA PERSONAL
  ========================= */

  {
    path: '/area-personal',
    name: 'AreaPersonal',
    component: () => import('@/views/AreaPersonalView.vue'),
    meta: { requiereAuth: true }
  },

  {
    path: '/favoritos',
    name: 'Favoritos',
    component: () => import('@/views/FavoritosView.vue'),
    meta: { requiereAuth: true }
  },

  {
    path: '/mis-solicitudes',
    name: 'MisSolicitudes',
    component: () => import('@/views/MisSolicitudesView.vue'),
    meta: { requiereAuth: true }
  },

  {
    path: '/iniciar-solicitud/:idAnimal',
    name: 'IniciarSolicitud',
    component: () => import('@/views/IniciarSolicitudView.vue'),
    props: true,
    meta: { requiereAuth: true }
  },


  {
    path: '/especialista-panel',
    name: 'PanelEspecialista',
    component: () => import('@/views/EspecialistaPanelView.vue'),
    meta: { requiereAuth: true, requiereEspecialista: true }
  },

  /* =========================
     ADMIN GENERAL
  ========================= */

  {
    path: '/admin',
    name: 'PanelAdmin',
    component: () => import('@/views/admin/PanelAdminView.vue'),
    meta: {
      requiereAuth: true,
      requiereAdmin: true
    }
  },

  {
    path: '/admin/animales',
    name: 'GestionAnimales',
    component: () => import('@/views/admin/GestionAnimalesView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/solicitudes',
    name: 'GestionSolicitudes',
    component: () => import('@/views/admin/GestionSolicitudesView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/usuarios',
    name: 'GestionUsuarios',
    component: () => import('@/views/admin/GestionUsuariosView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/citas',
    name: 'GestionCitas',
    component: () => import('@/views/admin/GestionCitasView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/especialistas',
    name: 'GestionEspecialistas',
    component: () => import('@/views/admin/GestionEspecialistasView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/noticias',
    name: 'GestionNoticias',
    component: () => import('@/views/admin/GestionNoticiasView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/estadisticas',
    name: 'Estadisticas',
    component: () => import('@/views/admin/EstadisticasView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/store',
    name: 'GestionStore',
    component: () => import('@/views/admin/GestionStore.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },


  {
    path: '/admin/foro',
    redirect: '/admin/comunidad'
  },

  {
    path: '/admin/comunidad',
    name: 'GestionComunidad',
    component: () => import('@/views/admin/GestionComunidadView.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  },

  {
    path: '/admin/donaciones',
    name: 'GestionDonaciones',
    component: () => import('@/views/admin/GestionDonaciones.vue'),
    meta: { requiereAuth: true, requiereAdmin: true }
  }

]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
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

    return tokenValido(token)
      ? String(token).trim()
      : null

  } catch {
    return null
  }
}

function obtenerToken() {
  /*
   * Sesión por pestaña.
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
   * Compatibilidad con sesiones antiguas en localStorage.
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

/* =========================
   GUARD AUTENTICACION
========================= */

router.beforeEach((to) => {
  const token = obtenerToken()

  try {
    if (
      authStore &&
      typeof authStore.sincronizarDesdeStorage === 'function'
    ) {
      authStore.sincronizarDesdeStorage()
    }
  } catch {
    // Si el método no existe o falla, seguimos.
  }

  if (to.meta.requiereAuth && !token) {
    return {
      name: 'Login',
      query: {
        redirect: to.fullPath,
        mensaje: 'Debes iniciar sesión'
      }
    }
  }

  if (to.meta.requiereAdmin && !authStore.esAdmin()) {
    return { name: 'Home' }
  }

  if (to.meta.requiereEspecialista && !(authStore.esEspecialista && authStore.esEspecialista())) {
    return { name: 'Home' }
  }

  return true
})

export default router