<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authService } from '@/services/authService'
import {
  construirTelefono,
  limpiarNumeroTelefono,
  paisesTelefono
} from '@/utils/paisesTelefono'

const router = useRouter()

const form = ref({
  nombre: '',
  email: '',
  password: '',
  passwordConfirm: '',
  telefonoPais: '+34',
  telefonoNumero: '',
  direccion: ''
})

const cargando = ref(false)
const error = ref(null)
const exito = ref(false)

const paisSeleccionado = computed(() => {
  return paisesTelefono.find((p) => p.prefijo === form.value.telefonoPais) || paisesTelefono[0]
})

const telefonoCompleto = computed(() => {
  return construirTelefono(
    form.value.telefonoPais,
    form.value.telefonoNumero
  )
})

const validar = () => {
  if (!form.value.nombre.trim()) {
    return 'El nombre es obligatorio.'
  }

  if (!form.value.email.trim()) {
    return 'El email es obligatorio.'
  }

  if (form.value.password.length < 6) {
    return 'La contraseña debe tener al menos 6 caracteres.'
  }

  if (form.value.password !== form.value.passwordConfirm) {
    return 'Las contraseñas no coinciden.'
  }

  const numero = limpiarNumeroTelefono(form.value.telefonoNumero)

  if (numero && (numero.length < 6 || numero.length > 18)) {
    return 'Introduce un número de teléfono válido.'
  }

  return null
}

const registrar = async () => {
  error.value = null

  const errorValidacion = validar()

  if (errorValidacion) {
    error.value = errorValidacion
    return
  }

  cargando.value = true

  try {
    await authService.registrar(
      form.value.nombre.trim(),
      form.value.email.trim().toLowerCase(),
      form.value.password,
      telefonoCompleto.value,
      form.value.direccion.trim()
    )

    exito.value = true

    setTimeout(() => {
      router.push({
        name: 'Login',
        query: {
          mensaje: 'Cuenta creada correctamente. Ya puedes iniciar sesión.'
        }
      })
    }, 1200)
  } catch (e) {
    error.value =
      e?.response?.data?.mensaje ||
      e?.mensajeSeguro ||
      'No se pudo crear la cuenta. Revisa los datos o prueba con otro email.'
  } finally {
    cargando.value = false
  }
}
</script>

<template>
  <div class="registro-wrapper">
    <div class="registro-card">
      <h2>
        <i class="bi bi-person-plus"></i>
        Crear cuenta
      </h2>

      <p class="intro">
        Crea tu cuenta para gestionar solicitudes, pedidos, favoritos y donaciones.
      </p>

      <div
        v-if="error"
        class="mensaje-error"
      >
        {{ error }}
      </div>

      <div
        v-if="exito"
        class="mensaje-ok"
      >
        Registro completado. Redirigiendo al inicio de sesión…
      </div>

      <form
        v-if="!exito"
        @submit.prevent="registrar"
      >
        <div class="mb-3">
          <label class="form-label">Nombre completo *</label>
          <input
            v-model.trim="form.nombre"
            type="text"
            class="form-control"
            autocomplete="name"
            required
          />
        </div>

        <div class="mb-3">
          <label class="form-label">Email *</label>
          <input
            v-model.trim="form.email"
            type="email"
            class="form-control"
            autocomplete="email"
            required
          />
        </div>

        <div class="row">
          <div class="col-md-6 mb-3">
            <label class="form-label">Contraseña *</label>
            <input
              v-model="form.password"
              type="password"
              class="form-control"
              autocomplete="new-password"
              required
              minlength="6"
            />
          </div>

          <div class="col-md-6 mb-3">
            <label class="form-label">Repite contraseña *</label>
            <input
              v-model="form.passwordConfirm"
              type="password"
              class="form-control"
              autocomplete="new-password"
              required
              minlength="6"
            />
          </div>
        </div>

        <div class="mb-3">
          <label class="form-label">Teléfono</label>

          <div class="telefono-grid">
            <select
              v-model="form.telefonoPais"
              class="form-select"
              aria-label="País del teléfono"
            >
              <option
                v-for="pais in paisesTelefono"
                :key="pais.codigo"
                :value="pais.prefijo"
              >
                {{ pais.nombre }} {{ pais.prefijo }}
              </option>
            </select>

            <input
              v-model="form.telefonoNumero"
              type="tel"
              class="form-control"
              :placeholder="paisSeleccionado.ejemplo"
              autocomplete="tel"
              inputmode="tel"
            />
          </div>

          <small class="text-muted">
            Se guardará como: {{ telefonoCompleto || 'sin teléfono' }}
          </small>
        </div>

        <div class="mb-3">
          <label class="form-label">Dirección</label>
          <input
            v-model.trim="form.direccion"
            type="text"
            class="form-control"
            autocomplete="street-address"
          />
        </div>

        <button
          type="submit"
          class="btn-primario w-100"
          :disabled="cargando"
        >
          <span v-if="cargando">Registrando…</span>
          <span v-else>Crear cuenta</span>
        </button>
      </form>
    </div>
  </div>
</template>

<style scoped>
.registro-wrapper {
  display: flex;
  justify-content: center;
  padding: 30px;
  background: #f6f8f7;
  min-height: 80vh;
}

.registro-card {
  background: white;
  padding: 40px;
  border-radius: var(--radius, 18px);
  box-shadow: var(--sombra-media, 0 14px 34px rgba(15, 23, 42, 0.08));
  width: 100%;
  max-width: 680px;
}

.registro-card h2 {
  color: var(--color-primario, #198754);
  margin-bottom: 8px;
  text-align: center;
  font-weight: 900;
}

.intro {
  text-align: center;
  color: #667085;
  margin-bottom: 22px;
}

.telefono-grid {
  display: grid;
  grid-template-columns: minmax(210px, 0.9fr) 1.1fr;
  gap: 10px;
}

.mensaje-error {
  color: #842029;
  background: #f8d7da;
  border: 1px solid #f5c2c7;
  padding: 12px;
  border-radius: 12px;
  margin-bottom: 16px;
}

.mensaje-ok {
  color: #0f5132;
  background: #d1e7dd;
  border: 1px solid #badbcc;
  padding: 12px;
  border-radius: 12px;
  margin-bottom: 16px;
}

@media (max-width: 768px) {
  .registro-card {
    padding: 24px;
  }

  .telefono-grid {
    grid-template-columns: 1fr;
  }
}
</style>
