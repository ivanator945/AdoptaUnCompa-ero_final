<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { donacionService } from '@/services/donacionService'
import { getTokenSesion } from '@/services/api'

const cargando = ref(false)
const donando = ref(false)
const error = ref('')
const mensajeOk = ref('')
const avisoEmail = ref('')

const totalRecaudado = ref(0)
const objetivo = ref(1000)
const porcentaje = ref(0)
const totalDonaciones = ref(0)
const donacionesDestacadas = ref([])

const cantidad = ref('')
const mensajeSolidario = ref('')
const metodoPago = ref('DONACION_LOCAL')
const nombreVisitante = ref('')
const emailVisitante = ref('')

const cantidadesRapidas = [5, 10, 20, 50, 100]

const estaLogeado = computed(() => Boolean(getTokenSesion()))

const porcentajeSeguro = computed(() => {
  const p = Number(porcentaje.value || 0)
  if (Number.isNaN(p)) return 0
  return Math.max(0, Math.min(100, p))
})

const totalFormateado = computed(() => formatearEuros(totalRecaudado.value))
const objetivoFormateado = computed(() => formatearEuros(objetivo.value))
const cantidadRestante = computed(() => {
  return formatearEuros(Math.max(0, Number(objetivo.value || 0) - Number(totalRecaudado.value || 0)))
})

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const normalizarMeta = (data) => {
  const total = data?.totalRecaudado ?? data?.total ?? data?.recaudado ?? 0
  const obj = data?.objetivo ?? data?.meta ?? 1000
  let porc = data?.porcentaje ?? data?.percent ?? null

  if (porc === null || porc === undefined) {
    porc = obj > 0 ? (Number(total) / Number(obj)) * 100 : 0
  }

  totalRecaudado.value = Number(total || 0)
  objetivo.value = Number(obj || 1000)
  porcentaje.value = Number(porc || 0)
  totalDonaciones.value = Number(data?.totalDonaciones || 0)
}

const cargarMeta = async () => {
  try {
    const resp = await donacionService.meta()
    normalizarMeta(resp.data || {})
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo cargar el total recaudado.')
  }
}

const cargarDestacadas = async () => {
  try {
    const resp = await donacionService.destacadas(6)
    donacionesDestacadas.value = Array.isArray(resp.data) ? resp.data : []
  } catch {
    donacionesDestacadas.value = []
  }
}

const cargarTodo = async () => {
  cargando.value = true
  error.value = ''
  mensajeOk.value = ''
  avisoEmail.value = ''

  await Promise.all([
    cargarMeta(),
    cargarDestacadas()
  ])

  cargando.value = false
}

onMounted(cargarTodo)

const seleccionarCantidad = (valor) => {
  cantidad.value = valor
}

const validarEmail = (email) => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(String(email || '').trim())

const donar = async () => {
  error.value = ''
  mensajeOk.value = ''
  avisoEmail.value = ''

  const cantidadNumero = Number(cantidad.value)

  if (!cantidad.value || Number.isNaN(cantidadNumero)) {
    error.value = 'Introduce una cantidad válida.'
    alert(error.value)
    return
  }

  if (cantidadNumero <= 0) {
    error.value = 'La cantidad debe ser mayor que 0.'
    alert(error.value)
    return
  }

  if (cantidadNumero > 10000) {
    error.value = 'La cantidad máxima por donación es de 10000 €.'
    alert(error.value)
    return
  }

  if (String(mensajeSolidario.value || '').length > 1000) {
    error.value = 'El mensaje solidario no puede superar los 1000 caracteres.'
    alert(error.value)
    return
  }

  if (!estaLogeado.value) {
    if (!nombreVisitante.value.trim()) {
      error.value = 'Indica tu nombre para emitir el justificante.'
      alert(error.value)
      return
    }

    if (!validarEmail(emailVisitante.value)) {
      error.value = 'Indica un correo electrónico válido para recibir el justificante.'
      alert(error.value)
      return
    }
  }

  try {
    donando.value = true

    const resp = await donacionService.donar(
      cantidadNumero,
      mensajeSolidario.value,
      metodoPago.value,
      {
        nombreVisitante: nombreVisitante.value.trim(),
        emailVisitante: emailVisitante.value.trim().toLowerCase()
      }
    )

    mensajeOk.value =
      resp.data?.mensaje ||
      'Donación realizada correctamente. Gracias por tu ayuda.'

    if (resp.data?.emailEnviado === false) {
      avisoEmail.value =
        'La donación se guardó, pero no se pudo enviar el justificante por correo. Si registras una cuenta con el mismo correo, podrás verla en Mis donaciones.'
    } else if (resp.data?.emailEnviado === true) {
      avisoEmail.value = estaLogeado.value
        ? 'Justificante enviado al correo de tu cuenta.'
        : 'Justificante enviado al correo indicado.'
    }

    cantidad.value = ''
    mensajeSolidario.value = ''

    if (!estaLogeado.value) {
      nombreVisitante.value = ''
      emailVisitante.value = ''
    }

    await cargarTodo()

    alert(mensajeOk.value)
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo realizar la donación.')
    alert(error.value)
  } finally {
    donando.value = false
  }
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Fecha no disponible'
  try { return new Date(fecha).toLocaleDateString('es-ES') } catch { return 'Fecha no disponible' }
}

function formatearEuros(valor) {
  return Number(valor || 0).toLocaleString('es-ES', {
    style: 'currency',
    currency: 'EUR'
  })
}
</script>

<template>
  <div class="donaciones-page">
    <div class="container py-5">

      <section class="hero-card mb-4">
        <div class="hero-content">
          <span class="hero-badge">Donaciones solidarias</span>

          <h1>Ayúdanos a cuidar de ellos</h1>

          <p>
            Puedes donar con tu cuenta o como visitante. Si donas como visitante,
            guardaremos el justificante de forma privada y solo podrás verlo iniciando sesión
            con ese mismo correo.
          </p>

          <div class="hero-actions">
            <a href="#donar" class="btn btn-light btn-lg fw-bold">Donar ahora</a>

            <RouterLink to="/mis-donaciones" class="btn btn-outline-light btn-lg fw-bold">
              Ver mis donaciones
            </RouterLink>
          </div>
        </div>

        <div class="hero-panel">
          <span>Recaudado</span>
          <strong>{{ totalFormateado }}</strong>
          <small>Objetivo: {{ objetivoFormateado }}</small>
        </div>
      </section>

      <div v-if="error" class="alert alert-danger shadow-sm">{{ error }}</div>
      <div v-if="mensajeOk" class="alert alert-success shadow-sm">{{ mensajeOk }}</div>
      <div v-if="avisoEmail" class="alert alert-warning shadow-sm">{{ avisoEmail }}</div>
      <div v-if="cargando" class="alert alert-info shadow-sm">Cargando datos de donaciones...</div>

      <div class="row g-4">
        <div class="col-lg-7">

          <section class="card-panel mb-4">
            <div class="section-heading">
              <div>
                <span class="section-kicker">Objetivo solidario</span>
                <h2>Progreso global de la campaña</h2>
                <p>Esta recaudación suma las donaciones de clientes registrados y visitantes, sin publicar datos personales.</p>
              </div>

              <div class="percentage-circle">
                {{ porcentajeSeguro.toFixed(0) }}%
              </div>
            </div>

            <div class="progress progress-custom mb-4">
              <div
                class="progress-bar"
                role="progressbar"
                :style="{ width: porcentajeSeguro + '%' }"
                :aria-valuenow="porcentajeSeguro"
                aria-valuemin="0"
                aria-valuemax="100"
              ></div>
            </div>

            <div class="stats-grid">
              <div class="mini-stat">
                <span>Recaudado</span>
                <strong>{{ totalFormateado }}</strong>
              </div>

              <div class="mini-stat">
                <span>Objetivo</span>
                <strong>{{ objetivoFormateado }}</strong>
              </div>

              <div class="mini-stat">
                <span>Faltan</span>
                <strong>{{ cantidadRestante }}</strong>
              </div>
            </div>

            <div class="campaign-footer">
              <span>Total de donaciones registradas: <strong>{{ totalDonaciones }}</strong></span>
              <RouterLink to="/mis-donaciones" class="btn btn-sm btn-outline-success">Ir a mis donaciones</RouterLink>
            </div>
          </section>

          <section id="donar" class="card-panel">
            <div class="section-heading mb-3">
              <div>
                <span class="section-kicker">Nueva aportación</span>
                <h2>Realizar donación</h2>
                <p v-if="estaLogeado">Tu donación se guardará en tu cuenta.</p>
                <p v-else>Como visitante, indica tu nombre y correo para recibir el justificante. No se mostrará públicamente.</p>
              </div>
            </div>

            <form @submit.prevent="donar">
              <div v-if="!estaLogeado" class="visitor-box mb-4">
                <h3>Datos privados del visitante</h3>
                <p class="visitor-note">
                  Estos datos solo se usarán para enviarte el justificante. No se publicarán en la web.
                </p>

                <div class="row g-3">
                  <div class="col-md-6">
                    <label class="form-label fw-semibold">Nombre</label>
                    <input v-model.trim="nombreVisitante" type="text" class="form-control" placeholder="Tu nombre" required />
                  </div>

                  <div class="col-md-6">
                    <label class="form-label fw-semibold">Correo electrónico</label>
                    <input v-model.trim="emailVisitante" type="email" class="form-control" placeholder="tu@email.com" required />
                  </div>
                </div>
              </div>

              <div class="mb-4">
                <label class="form-label fw-semibold">Cantidad</label>

                <div class="quick-amounts mb-3">
                  <button
                    v-for="valor in cantidadesRapidas"
                    :key="valor"
                    type="button"
                    class="quick-btn"
                    :class="{ active: Number(cantidad) === valor }"
                    @click="seleccionarCantidad(valor)"
                  >
                    {{ valor }} €
                  </button>
                </div>

                <input v-model.number="cantidad" type="number" min="1" max="10000" step="0.01" class="form-control form-control-lg" placeholder="Ejemplo: 20" required />
              </div>

              <div class="mb-4">
                <label class="form-label fw-semibold">Método de pago</label>
                <select v-model="metodoPago" class="form-select form-select-lg">
                  <option value="DONACION_LOCAL">Donación local</option>
                  <option value="TRANSFERENCIA">Transferencia</option>
                  <option value="TARJETA">Tarjeta</option>
                  <option value="BIZUM">Bizum</option>
                </select>
              </div>

              <div class="mb-4">
                <label class="form-label fw-semibold">Mensaje solidario</label>
                <textarea v-model.trim="mensajeSolidario" class="form-control" rows="4" maxlength="1000" placeholder="Escribe un mensaje de apoyo para los animales del refugio."></textarea>
                <div class="form-text text-end">{{ mensajeSolidario.length }}/1000</div>
              </div>

              <div class="info-box mb-4">
                <strong>Privacidad protegida.</strong>
                El historial completo solo aparece en Mis donaciones tras iniciar sesión con el correo asociado.
              </div>

              <button type="submit" class="btn btn-success btn-lg w-100 fw-bold" :disabled="donando">
                {{ donando ? 'Procesando donación...' : 'Confirmar donación' }}
              </button>
            </form>
          </section>

        </div>

        <div class="col-lg-5">
          <section class="card-panel sticky-panel">
            <div class="section-heading mb-3">
              <div>
                <span class="section-kicker">Donaciones destacadas</span>
                <h2>Aportaciones solidarias</h2>
                <p>Mostramos solo importes destacados de forma anónima, sin nombres, emails ni mensajes personales.</p>
              </div>
            </div>

            <RouterLink to="/mis-donaciones" class="btn btn-success w-100 fw-bold mb-3">
              Ver mis donaciones privadas
            </RouterLink>

            <div v-if="donacionesDestacadas.length === 0" class="empty-mini">
              Aún no hay donaciones destacadas públicas.
            </div>

            <div v-else class="donaciones-list">
              <article v-for="d in donacionesDestacadas" :key="d.idDonacion" class="donacion-item">
                <div class="donacion-top">
                  <div>
                    <strong>{{ formatearEuros(d.cantidad) }}</strong>
                    <p>{{ formatearFecha(d.fecha) }}</p>
                  </div>
                  <span class="status-pill">{{ d.donante || 'Donante solidario' }}</span>
                </div>
              </article>
            </div>
          </section>
        </div>
      </div>

    </div>
  </div>
</template>

<style scoped>
.donaciones-page {
  min-height: 100vh;
  background: radial-gradient(circle at top left, rgba(25, 135, 84, 0.16), transparent 28%), radial-gradient(circle at bottom right, rgba(32, 201, 151, 0.12), transparent 24%), #f6f8f7;
}

.hero-card {
  background: linear-gradient(135deg, rgba(25, 135, 84, 0.96), rgba(32, 201, 151, 0.92));
  color: white;
  border-radius: 32px;
  padding: 42px;
  box-shadow: 0 24px 65px rgba(25, 135, 84, 0.28);
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 28px;
}

.hero-content { max-width: 720px; }
.hero-badge { display: inline-block; background: white; color: #198754; border-radius: 999px; padding: 8px 14px; font-weight: 900; margin-bottom: 16px; }
.hero-card h1 { font-size: clamp(2rem, 4vw, 3.8rem); font-weight: 950; line-height: 1; margin-bottom: 16px; }
.hero-card p { font-size: 1.08rem; max-width: 760px; margin: 0; opacity: 0.96; }
.hero-actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 26px; }
.hero-panel { background: rgba(255,255,255,0.18); border: 1px solid rgba(255,255,255,0.34); border-radius: 26px; padding: 24px; min-width: 240px; text-align: right; }
.hero-panel span { display: block; font-weight: 800; opacity: 0.88; }
.hero-panel strong { display: block; font-size: 2rem; font-weight: 950; margin: 6px 0; }

.card-panel { background: rgba(255,255,255,0.92); border: 1px solid rgba(228,231,236,0.9); border-radius: 28px; padding: 26px; box-shadow: 0 18px 45px rgba(15, 23, 42, 0.08); }
.section-heading { display: flex; justify-content: space-between; gap: 20px; align-items: flex-start; }
.section-kicker { color: #198754; font-weight: 950; text-transform: uppercase; letter-spacing: 0.05em; font-size: 0.78rem; }
.section-heading h2 { color: #111827; font-weight: 950; margin: 4px 0 6px; }
.section-heading p { color: #667085; margin: 0; }
.percentage-circle { width: 78px; height: 78px; min-width: 78px; border-radius: 50%; display: grid; place-items: center; background: #eaf7ef; color: #198754; font-weight: 950; font-size: 1.35rem; border: 7px solid #ccebd9; }
.progress-custom { height: 20px; border-radius: 999px; background: #e9ecef; overflow: hidden; }
.progress-custom .progress-bar { background: linear-gradient(90deg, #198754, #20c997); transition: width 0.4s ease; }
.stats-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.mini-stat { background: #f8faf9; border: 1px solid #e4e7ec; border-radius: 18px; padding: 16px; }
.mini-stat span { display: block; color: #667085; font-size: 0.86rem; font-weight: 800; margin-bottom: 6px; }
.mini-stat strong { color: #198754; font-size: 1.12rem; font-weight: 950; }
.campaign-footer { margin-top: 18px; padding-top: 18px; border-top: 1px solid #edf0f2; display: flex; justify-content: space-between; gap: 14px; align-items: center; color: #667085; }
.quick-amounts { display: flex; flex-wrap: wrap; gap: 10px; }
.quick-btn { border: 1px solid #198754; color: #198754; background: white; font-weight: 900; border-radius: 999px; padding: 9px 16px; transition: all 0.18s ease; }
.quick-btn:hover, .quick-btn.active { background: #198754; color: white; }
.info-box, .visitor-box { background: #eaf7ef; color: #1f5132; border-left: 5px solid #198754; padding: 16px; border-radius: 16px; }
.visitor-box h3 { font-size: 1.1rem; font-weight: 950; color: #198754; margin-bottom: 6px; }
.visitor-note { color: #356248; margin-bottom: 14px; }
.sticky-panel { position: sticky; top: 90px; }
.empty-mini { background: #f8faf9; color: #667085; border: 1px dashed #cbd5d1; border-radius: 18px; padding: 20px; text-align: center; }
.donaciones-list { display: grid; gap: 14px; }
.donacion-item { border: 1px solid #e4e7ec; border-radius: 20px; padding: 16px; background: #ffffff; }
.donacion-top { display: flex; justify-content: space-between; gap: 12px; }
.donacion-top strong { color: #198754; font-size: 1.1rem; }
.donacion-top p { color: #667085; margin: 2px 0 0; font-size: 0.88rem; }
.status-pill { background: #dcfce7; color: #166534; font-weight: 900; border-radius: 999px; padding: 6px 10px; font-size: 0.75rem; height: fit-content; }

@media (max-width: 992px) {
  .hero-card { flex-direction: column; align-items: flex-start; }
  .hero-panel { width: 100%; text-align: left; }
  .sticky-panel { position: static; }
}

@media (max-width: 768px) {
  .hero-card { padding: 28px; }
  .section-heading { flex-direction: column; }
  .stats-grid { grid-template-columns: 1fr; }
  .campaign-footer { flex-direction: column; align-items: flex-start; }
}
</style>
