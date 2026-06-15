<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { authService } from '@/services/authService'
import { authStore } from '@/stores/auth'

const router = useRouter()
const route = useRoute()

const email = ref('')
const password = ref('')
const error = ref('')
const cargando = ref(false)

const obtenerRolPrincipal = (data) => {
  const rol =
    data?.rol ||
    data?.role ||
    data?.usuario?.rol ||
    data?.usuario?.role ||
    data?.data?.rol ||
    data?.data?.usuario?.rol ||
    ''

  const roles =
    data?.roles ||
    data?.authorities ||
    data?.usuario?.roles ||
    data?.usuario?.authorities ||
    data?.data?.roles ||
    []

  if (String(rol).toUpperCase().includes('ADMIN')) {
    return 'ADMIN'
  }

  if (String(rol).toUpperCase().includes('ESPECIALISTA')) {
    return 'ESPECIALISTA'
  }

  if (Array.isArray(roles)) {
    const esAdmin = roles.some((r) => {
      if (typeof r === 'string') {
        return r.toUpperCase().includes('ADMIN')
      }

      return String(
        r?.authority ||
        r?.nombre ||
        r?.name ||
        ''
      ).toUpperCase().includes('ADMIN')
    })

    if (esAdmin) {
      return 'ADMIN'
    }

    const esEspecialista = roles.some((r) => {
      if (typeof r === 'string') {
        return r.toUpperCase().includes('ESPECIALISTA')
      }

      return String(
        r?.authority ||
        r?.nombre ||
        r?.name ||
        ''
      ).toUpperCase().includes('ESPECIALISTA')
    })

    if (esEspecialista) {
      return 'ESPECIALISTA'
    }
  }

  return 'CLIENTE'
}

const login = async () => {
  error.value = ''

  if (!email.value.trim() || !password.value.trim()) {
    error.value = 'Email y contraseña son obligatorios'
    return
  }

  try {
    cargando.value = true

    const data = await authService.login(
      email.value.trim(),
      password.value
    )

    /*
     * Guardamos la sesión SOLO en esta pestaña.
     * Así dos pestañas pueden tener usuarios distintos.
     */
    if (authStore && typeof authStore.login === 'function') {
      authStore.login(data)
    } else {
      const token =
        data?.token ||
        data?.jwt ||
        data?.accessToken ||
        data?.data?.token ||
        null

      if (!token) {
        throw new Error('El backend no devolvió token')
      }

      sessionStorage.setItem('token', token)
      sessionStorage.setItem('adopta-auth', JSON.stringify(data))

      localStorage.removeItem('token')
      localStorage.removeItem('adopta-auth')
    }

    const rolPrincipal = obtenerRolPrincipal(data)

    const destino =
      route.query.redirect ||
      (rolPrincipal === 'ADMIN' ? '/admin' : rolPrincipal === 'ESPECIALISTA' ? '/especialista-panel' : '/area-personal')

    router.push(destino)

  } catch (e) {
    error.value =
      e?.response?.data?.mensaje ||
      e?.response?.data?.error ||
      'Email o contraseña incorrectos'

  } finally {
    cargando.value = false
  }
}
</script>

<template>
  <div class="container my-5">
    <div class="row justify-content-center">
      <div class="col-md-5">

        <div class="card shadow-sm">
          <div class="card-body">

            <h1 class="h3 text-success text-center mb-4">
              Iniciar sesión
            </h1>

            <div
              v-if="route.query.mensaje"
              class="alert alert-warning"
            >
              {{ route.query.mensaje }}
            </div>

            <div
              v-if="error"
              class="alert alert-danger"
            >
              {{ error }}
            </div>

            <form @submit.prevent="login">

              <div class="mb-3">
                <label class="form-label">
                  Email
                </label>

                <input
                  v-model="email"
                  type="email"
                  class="form-control"
                  autocomplete="email"
                  required
                />
              </div>

              <div class="mb-3">
                <label class="form-label">
                  Contraseña
                </label>

                <input
                  v-model="password"
                  type="password"
                  class="form-control"
                  autocomplete="current-password"
                  required
                />
              </div>

              <button
                type="submit"
                class="btn btn-success w-100"
                :disabled="cargando"
              >
                <span v-if="cargando">
                  Entrando...
                </span>

                <span v-else>
                  Entrar
                </span>
              </button>

            </form>

          </div>
        </div>

      </div>
    </div>
  </div>
</template>

<style scoped>
.login-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 70vh;
  padding: 20px;
}

.login-card {
  background: white;
  padding: 40px;
  border-radius: var(--radius);
  box-shadow: var(--sombra-media);
  width: 100%;
  max-width: 420px;
}

.login-card h2 {
  color: var(--color-primario);
  margin-bottom: 20px;
  text-align: center;
}

.mensaje-error {
  color: #721c24;
  background-color: #f8d7da;
  border: 1px solid #f5c6cb;
  padding: 10px;
  border-radius: 4px;
  margin-bottom: 15px;
  text-align: center;
  font-size: 14px;
}
</style>