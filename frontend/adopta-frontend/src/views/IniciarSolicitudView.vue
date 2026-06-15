<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { solicitudService } from '@/services/solicitudService'
import { animalService } from '@/services/animalService'

const route = useRoute()
const router = useRouter()

const idAnimal = ref(Number(route.params.idAnimal))

const animal = ref(null)
const comentarios = ref('')

const cargando = ref(false)
const enviando = ref(false)

const error = ref('')
const mensaje = ref('')
const solicitudDuplicada = ref(false)

const obtenerMensajeError = (e, fallback = 'No se pudo procesar la solicitud') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const esErrorSolicitudDuplicada = (texto) => {
  const t = String(texto || '').toLowerCase()

  return (
    t.includes('ya tienes') ||
    t.includes('ya existe') ||
    t.includes('solicitud para este animal') ||
    t.includes('duplicada') ||
    t.includes('ya has solicitado')
  )
}

const cargarAnimal = async () => {
  try {
    cargando.value = true
    error.value = ''

    const resp = await animalService.obtener(idAnimal.value)

    animal.value = resp.data

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    error.value = obtenerMensajeError(
      e,
      'No se pudo cargar la información del animal.'
    )
  } finally {
    cargando.value = false
  }
}

onMounted(cargarAnimal)

const iniciarSolicitud = async () => {
  error.value = ''
  mensaje.value = ''
  solicitudDuplicada.value = false

  if (!idAnimal.value) {
    error.value = 'No se ha encontrado el animal seleccionado.'
    return
  }

  if (comentarios.value && comentarios.value.length > 1000) {
    error.value = 'Los comentarios no pueden superar los 1000 caracteres.'
    return
  }

  try {
    enviando.value = true

    const resp = await solicitudService.iniciar(
      idAnimal.value,
      comentarios.value.trim()
    )

    mensaje.value =
      resp.data?.mensaje ||
      'Solicitud iniciada correctamente.'

    setTimeout(() => {
      router.push('/mis-solicitudes')
    }, 900)

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    const mensajeBackend = obtenerMensajeError(
      e,
      'No se pudo iniciar la solicitud.'
    )

    if (esErrorSolicitudDuplicada(mensajeBackend)) {
      solicitudDuplicada.value = true

      error.value =
        'Ya tienes una solicitud activa para este animal. No puedes iniciar otra solicitud duplicada.'
      return
    }

    error.value = mensajeBackend

  } finally {
    enviando.value = false
  }
}

const irAMisSolicitudes = () => {
  router.push('/mis-solicitudes')
}

const volverCatalogo = () => {
  router.push('/catalogo')
}
</script>

<template>
  <div class="solicitud-page">
    <div class="container py-5">

      <button
        type="button"
        class="btn btn-link text-success px-0 mb-3"
        @click="volverCatalogo"
      >
        ← Volver al catálogo
      </button>

      <div
        v-if="cargando"
        class="alert alert-info"
      >
        Cargando información del animal...
      </div>

      <div
        v-else
        class="row justify-content-center"
      >
        <div class="col-lg-8">

          <div class="card shadow-sm border-0 solicitud-card">
            <div class="card-body p-4 p-md-5">

              <div class="text-center mb-4">
                <span class="badge bg-success-subtle text-success mb-3">
                  Proceso de adopción
                </span>

                <h1 class="h3 fw-bold text-success mb-2">
                  Iniciar solicitud de adopción
                </h1>

                <p class="text-muted mb-0">
                  Completa esta solicitud para que el centro pueda revisar tu caso.
                </p>
              </div>

              <div
                v-if="animal"
                class="animal-resumen mb-4"
              >
                <div>
                  <h2 class="h5 fw-bold mb-1">
                    {{ animal.nombre }}
                  </h2>

                  <p class="mb-0 text-muted">
                    {{ animal.especie }}
                    <span v-if="animal.edad !== null && animal.edad !== undefined">
                      · {{ animal.edad }} años
                    </span>
                    <span v-if="animal.tamano">
                      · {{ animal.tamano }}
                    </span>
                  </p>
                </div>

                <span class="estado-pill">
                  {{ animal.estado || 'DISPONIBLE' }}
                </span>
              </div>

              <div
                v-if="mensaje"
                class="alert alert-success"
              >
                {{ mensaje }}
              </div>

              <div
                v-if="error && !solicitudDuplicada"
                class="alert alert-danger"
              >
                {{ error }}
              </div>

              <div
                v-if="solicitudDuplicada"
                class="duplicada-box"
              >
                <div class="duplicada-icon">
                  !
                </div>

                <div>
                  <h3>
                    Ya tienes una solicitud para este animal
                  </h3>

                  <p>
                    No puedes iniciar otro proceso de adopción para el mismo animal.
                    Puedes revisar el estado de tu solicitud actual desde tu área personal.
                  </p>

                  <div class="duplicada-actions">
                    <button
                      type="button"
                      class="btn btn-success"
                      @click="irAMisSolicitudes"
                    >
                      Ver mis solicitudes
                    </button>

                    <button
                      type="button"
                      class="btn btn-outline-success"
                      @click="volverCatalogo"
                    >
                      Volver al catálogo
                    </button>
                  </div>
                </div>
              </div>

              <form
                v-if="!solicitudDuplicada"
                @submit.prevent="iniciarSolicitud"
              >
                <div class="mb-3">
                  <label class="form-label fw-semibold">
                    Comentarios para el centro
                  </label>

                  <textarea
                    v-model.trim="comentarios"
                    class="form-control"
                    rows="5"
                    maxlength="1000"
                    placeholder="Cuéntanos por qué quieres adoptar, tu experiencia con animales, tu vivienda o cualquier información importante."
                  ></textarea>

                  <div class="form-text text-end">
                    {{ comentarios.length }}/1000
                  </div>
                </div>

                <div class="info-box mb-4">
                  <strong>Importante:</strong>
                  enviar esta solicitud no confirma automáticamente la adopción.
                  El equipo del centro revisará tu caso y te contactará si continúa el proceso.
                </div>

                <div class="d-flex flex-column flex-md-row gap-2 justify-content-end">
                  <button
                    type="button"
                    class="btn btn-outline-secondary"
                    @click="volverCatalogo"
                  >
                    Cancelar
                  </button>

                  <button
                    type="submit"
                    class="btn btn-success"
                    :disabled="enviando"
                  >
                    {{
                      enviando
                        ? 'Enviando solicitud...'
                        : 'Enviar solicitud'
                    }}
                  </button>
                </div>
              </form>

            </div>
          </div>

        </div>
      </div>

    </div>
  </div>
</template>

<style scoped>
.solicitud-page {
  background: #f6f8f7;
  min-height: 100vh;
}

.solicitud-card {
  border-radius: 22px;
}

.animal-resumen {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 18px;
}

.estado-pill {
  background: #dcfce7;
  color: #166534;
  font-weight: 800;
  padding: 7px 12px;
  border-radius: 999px;
  font-size: 0.85rem;
  white-space: nowrap;
}

.info-box {
  background: #eaf7ef;
  border-left: 5px solid #198754;
  color: #1f5132;
  border-radius: 12px;
  padding: 14px 16px;
}

.duplicada-box {
  display: flex;
  gap: 18px;
  background: #fff7e6;
  border: 1px solid #ffd88a;
  border-left: 6px solid #f59f00;
  border-radius: 18px;
  padding: 22px;
}

.duplicada-icon {
  width: 42px;
  height: 42px;
  min-width: 42px;
  border-radius: 50%;
  background: #f59f00;
  color: white;
  display: grid;
  place-items: center;
  font-weight: 900;
  font-size: 1.4rem;
}

.duplicada-box h3 {
  margin: 0 0 8px;
  color: #7c4a00;
  font-weight: 900;
  font-size: 1.15rem;
}

.duplicada-box p {
  margin: 0 0 16px;
  color: #6b4e16;
}

.duplicada-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

@media (max-width: 768px) {
  .animal-resumen {
    flex-direction: column;
    align-items: flex-start;
  }

  .duplicada-box {
    flex-direction: column;
  }
}
</style>
