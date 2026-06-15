<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { donacionService } from '@/services/donacionService'
import { getTokenSesion } from '@/services/api'

const cargando = ref(false)
const error = ref('')
const mensajeOk = ref('')
const avisoEmail = ref('')
const donaciones = ref([])
const reenviando = ref(null)

const estaLogeado = computed(() => Boolean(getTokenSesion()))

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const cargarDonaciones = async () => {
  if (!estaLogeado.value) {
    donaciones.value = []
    return
  }

  try {
    cargando.value = true
    error.value = ''
    mensajeOk.value = ''
    avisoEmail.value = ''

    const resp = await donacionService.misDonaciones()

    donaciones.value = Array.isArray(resp.data)
      ? resp.data
      : []
  } catch (e) {
    error.value = obtenerMensajeError(
      e,
      'No se pudieron cargar tus donaciones.'
    )

    donaciones.value = []
  } finally {
    cargando.value = false
  }
}

onMounted(cargarDonaciones)

const totalDonado = computed(() => {
  return donaciones.value.reduce((acc, d) => {
    return acc + Number(d.cantidad || 0)
  }, 0)
})

const totalDonadoFormateado = computed(() => formatearEuros(totalDonado.value))

const formatearEuros = (valor) => {
  return Number(valor || 0).toLocaleString('es-ES', {
    style: 'currency',
    currency: 'EUR'
  })
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'
  try { return new Date(fecha).toLocaleString('es-ES') } catch { return 'Sin fecha' }
}

const reenviarJustificante = async (donacion) => {
  error.value = ''
  mensajeOk.value = ''
  avisoEmail.value = ''

  const idDonacion = donacion?.idDonacion

  if (!idDonacion) {
    error.value = 'ID de donación no válido.'
    alert(error.value)
    return
  }

  if (!estaLogeado.value) {
    error.value = 'Debes iniciar sesión para reenviar justificantes.'
    alert(error.value)
    return
  }

  try {
    reenviando.value = idDonacion

    const resp = await donacionService.reenviarJustificante(idDonacion)

    mensajeOk.value = resp.data?.mensaje || 'Justificante reenviado correctamente.'
    avisoEmail.value = 'El justificante se ha enviado al correo asociado a esa donación.'

    alert(mensajeOk.value)
  } catch (e) {
    error.value =
      e?.response?.data?.errorEmail ||
      e?.response?.data?.mensaje ||
      obtenerMensajeError(e, 'No se pudo reenviar el justificante.')

    alert(error.value)
  } finally {
    reenviando.value = null
  }
}
</script>

<template>
  <div class="mis-donaciones-page">
    <div class="container py-5">

      <section class="hero-donaciones mb-4">
        <div>
          <span class="badge bg-light text-success mb-3">
            Área personal
          </span>

          <h1>
            Mis donaciones
          </h1>

          <p>
            Aquí aparecen tus donaciones hechas con tu cuenta y también las donaciones de visitante realizadas con el mismo correo de esta cuenta.
          </p>
        </div>

        <div class="hero-total">
          <span>Total donado</span>
          <strong>{{ totalDonadoFormateado }}</strong>
        </div>
      </section>

      <div
        v-if="!estaLogeado"
        class="login-card mb-4"
      >
        <h2>Inicia sesión para ver tu historial</h2>
        <p>
          Por privacidad, no permitimos buscar donaciones por correo desde una página pública.
          Si donaste como visitante, crea o inicia sesión con ese mismo correo y aparecerá aquí.
        </p>

        <RouterLink
          to="/login?redirect=/mis-donaciones&mensaje=Inicia sesión para ver tus donaciones"
          class="btn btn-success"
        >
          Iniciar sesión
        </RouterLink>
      </div>

      <div v-if="error" class="alert alert-danger">{{ error }}</div>
      <div v-if="mensajeOk" class="alert alert-success">{{ mensajeOk }}</div>
      <div v-if="avisoEmail" class="alert alert-warning">{{ avisoEmail }}</div>
      <div v-if="cargando" class="alert alert-info">Cargando tus donaciones...</div>

      <div
        v-else-if="estaLogeado && donaciones.length === 0"
        class="empty-card"
      >
        <div class="empty-icon">❤</div>

        <h2>
          Todavía no tienes donaciones
        </h2>

        <p>
          Cuando realices una donación con tu cuenta o con el mismo correo como visitante, aparecerá aquí.
        </p>

        <RouterLink
          to="/donaciones"
          class="btn btn-success"
        >
          Hacer una donación
        </RouterLink>
      </div>

      <div
        v-else-if="estaLogeado"
        class="row g-4"
      >
        <div
          v-for="d in donaciones"
          :key="d.idDonacion"
          class="col-md-6 col-xl-4"
        >
          <article class="donacion-card">
            <div class="donacion-card-header">
              <div>
                <span class="label">
                  {{ d.tipoDonante === 'VISITANTE' ? 'Donación de visitante vinculada' : 'Donación de cuenta' }}
                </span>

                <h2>
                  {{ formatearEuros(d.cantidad) }}
                </h2>
              </div>

              <span class="estado">
                {{ d.estado || 'COMPLETADA' }}
              </span>
            </div>

            <div class="donacion-info">
              <div>
                <span>Fecha</span>
                <strong>{{ formatearFecha(d.fecha) }}</strong>
              </div>

              <div>
                <span>Método</span>
                <strong>{{ d.metodoPago || 'DONACION_LOCAL' }}</strong>
              </div>

              <div v-if="d.referenciaPago">
                <span>Referencia</span>
                <strong>{{ d.referenciaPago }}</strong>
              </div>
            </div>

            <div
              v-if="d.mensaje"
              class="mensaje-solidario"
            >
              “{{ d.mensaje }}”
            </div>

            <button
              type="button"
              class="btn btn-outline-success w-100 mt-3"
              :disabled="reenviando === d.idDonacion"
              @click="reenviarJustificante(d)"
            >
              {{
                reenviando === d.idDonacion
                  ? 'Enviando justificante...'
                  : 'Reenviar justificante PDF'
              }}
            </button>
          </article>
        </div>
      </div>

    </div>
  </div>
</template>

<style scoped>
.mis-donaciones-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(25, 135, 84, 0.14), transparent 30%),
    #f6f8f7;
}

.hero-donaciones {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 28px;
  padding: 34px;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
}

.hero-donaciones h1 {
  font-weight: 900;
  margin: 0 0 10px;
}

.hero-donaciones p {
  max-width: 720px;
  margin: 0;
  opacity: 0.95;
}

.hero-total {
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.32);
  border-radius: 22px;
  padding: 20px 24px;
  min-width: 210px;
  text-align: right;
}

.hero-total span {
  display: block;
  font-weight: 700;
  opacity: 0.9;
  margin-bottom: 6px;
}

.hero-total strong {
  font-size: 1.8rem;
  font-weight: 900;
}

.login-card,
.empty-card {
  background: white;
  border-radius: 24px;
  padding: 42px 24px;
  text-align: center;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.08);
}

.login-card h2,
.empty-card h2 {
  color: #198754;
  font-weight: 900;
}

.login-card p,
.empty-card p {
  color: #667085;
  max-width: 720px;
  margin: 0 auto 18px;
}

.empty-icon {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: #eaf7ef;
  color: #198754;
  display: grid;
  place-items: center;
  font-size: 2rem;
  margin: 0 auto 18px;
}

.donacion-card {
  height: 100%;
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 24px;
  padding: 22px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.donacion-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 18px 38px rgba(15, 23, 42, 0.12);
}

.donacion-card-header {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: flex-start;
  border-bottom: 1px solid #edf0f2;
  padding-bottom: 16px;
  margin-bottom: 16px;
}

.label {
  display: block;
  font-weight: 800;
  color: #667085;
  font-size: 0.85rem;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.donacion-card h2 {
  color: #198754;
  font-weight: 900;
  margin: 4px 0 0;
}

.estado {
  background: #dcfce7;
  color: #166534;
  font-weight: 900;
  border-radius: 999px;
  padding: 7px 11px;
  font-size: 0.78rem;
  white-space: nowrap;
}

.donacion-info {
  display: grid;
  gap: 12px;
}

.donacion-info div {
  background: #f8faf9;
  border: 1px solid #edf0f2;
  border-radius: 14px;
  padding: 12px;
}

.donacion-info span {
  display: block;
  color: #667085;
  font-weight: 700;
  font-size: 0.82rem;
  margin-bottom: 4px;
}

.donacion-info strong {
  color: #111827;
  font-size: 0.95rem;
}

.mensaje-solidario {
  margin-top: 14px;
  background: #fff7e6;
  border-left: 4px solid #f59f00;
  border-radius: 14px;
  padding: 12px 14px;
  color: #6b4e16;
  font-style: italic;
}

@media (max-width: 768px) {
  .hero-donaciones {
    flex-direction: column;
    align-items: flex-start;
  }

  .hero-total {
    width: 100%;
    text-align: left;
  }
}
</style>
