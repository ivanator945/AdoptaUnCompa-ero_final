<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { animalService } from '@/services/animalService'

const route = useRoute()
const router = useRouter()

const animal = ref(null)
const cargando = ref(true)
const error = ref('')
const imagenSeleccionada = ref('')

const idAnimal = computed(() => {
  return route.params.id || route.params.idAnimal
})

const imagenPorDefecto =
  'https://images.unsplash.com/photo-1450778869180-41d0601e046e?w=1200'

const normalizarImagen = (img) => {
  if (!img) return ''

  if (typeof img === 'string') {
    if (img.startsWith('http://') || img.startsWith('https://')) {
      return img
    }

    if (img.startsWith('/uploads/')) {
      return `http://localhost:8080${img}`
    }

    if (img.startsWith('uploads/')) {
      return `http://localhost:8080/${img}`
    }

    return `http://localhost:8080/uploads/${img}`
  }

  const url =
    img.urlCompleta ||
    img.urlImagen ||
    img.nombreArchivo ||
    img.imagen ||
    ''

  if (!url) return ''

  if (String(url).startsWith('http://') || String(url).startsWith('https://')) {
    return String(url)
  }

  if (String(url).startsWith('/uploads/')) {
    return `http://localhost:8080${url}`
  }

  if (String(url).startsWith('uploads/')) {
    return `http://localhost:8080/${url}`
  }

  return `http://localhost:8080/uploads/${url}`
}

const imagenes = computed(() => {
  const imgs = Array.isArray(animal.value?.imagenes)
    ? animal.value.imagenes.map(normalizarImagen).filter(Boolean)
    : []

  if (imgs.length > 0) {
    return imgs
  }

  const principal = normalizarImagen(
    animal.value?.imagenPrincipal ||
    animal.value?.imagen ||
    animal.value?.foto
  )

  return principal ? [principal] : [imagenPorDefecto]
})

const imagenActual = computed(() => {
  return imagenSeleccionada.value || imagenes.value[0] || imagenPorDefecto
})

const indiceImagenActual = computed(() => {
  const index = imagenes.value.findIndex((img) => img === imagenActual.value)
  return index >= 0 ? index : 0
})

const moverImagen = (direccion) => {
  if (imagenes.value.length <= 1) return

  const siguiente =
    (indiceImagenActual.value + direccion + imagenes.value.length) % imagenes.value.length

  imagenSeleccionada.value = imagenes.value[siguiente]
}

const cargarAnimal = async () => {
  try {
    cargando.value = true
    error.value = ''

    const response = await animalService.obtenerPorId(idAnimal.value)

    animal.value = response.data

    imagenSeleccionada.value = imagenes.value[0] || imagenPorDefecto

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value =
      e.response?.data?.mensaje ||
      'No se pudo cargar el animal.'
  } finally {
    cargando.value = false
  }
}

const iniciarSolicitud = () => {
  router.push({
    name: 'IniciarSolicitud',
    params: {
      idAnimal: idAnimal.value
    }
  })
}

const volver = () => {
  router.back()
}

onMounted(cargarAnimal)
</script>

<template>
  <div class="ficha-animal container py-5">

    <div
      v-if="cargando"
      class="text-center my-5"
    >
      <div class="spinner-border text-success"></div>
      <p class="mt-3">Cargando animal...</p>
    </div>

    <div
      v-else-if="error"
      class="alert alert-danger"
    >
      {{ error }}

      <div class="mt-3">
        <button
          class="btn btn-outline-danger"
          @click="volver"
        >
          Volver
        </button>
      </div>
    </div>

    <div
      v-else-if="animal"
      class="row g-4"
    >

      <div class="col-lg-6">
        <div class="card border-0 shadow-sm animal-img-card">
          <img
            :src="imagenActual"
            :alt="animal.nombre"
            class="animal-main-img"
          />

          <template v-if="imagenes.length > 1">
            <button
              type="button"
              class="ficha-carousel-btn prev"
              aria-label="Imagen anterior"
              @click="moverImagen(-1)"
            >
              ‹
            </button>

            <button
              type="button"
              class="ficha-carousel-btn next"
              aria-label="Imagen siguiente"
              @click="moverImagen(1)"
            >
              ›
            </button>

            <span class="ficha-carousel-counter">
              {{ indiceImagenActual + 1 }}/{{ imagenes.length }}
            </span>
          </template>
        </div>

        <div
          v-if="imagenes.length > 1"
          class="thumbs mt-3"
        >
          <button
            v-for="img in imagenes"
            :key="img"
            type="button"
            class="thumb-btn"
            :class="{ active: imagenActual === img }"
            @click="imagenSeleccionada = img"
          >
            <img
              :src="img"
              :alt="animal.nombre"
            />
          </button>
        </div>
      </div>

      <div class="col-lg-6">
        <div class="card border-0 shadow-sm info-card">
          <div class="card-body">

            <div class="d-flex justify-content-between align-items-start gap-3 mb-3">
              <div>
                <h1 class="fw-bold text-success mb-1">
                  {{ animal.nombre }}
                </h1>

                <p class="text-muted mb-0">
                  {{ animal.especie }}
                </p>
              </div>

              <span
                class="badge fs-6"
                :class="animal.estado === 'DISPONIBLE' ? 'bg-success' : animal.estado === 'RESERVADO' ? 'bg-warning text-dark' : 'bg-secondary'"
              >
                {{ animal.estado }}
              </span>
            </div>

            <div class="animal-stats mb-4">
              <div>
                <span>Edad</span>
                <strong>{{ animal.edad || 'No indicada' }}</strong>
              </div>

              <div>
                <span>Tamaño</span>
                <strong>{{ animal.tamano || 'No indicado' }}</strong>
              </div>

              <div>
                <span>Estado</span>
                <strong>{{ animal.estado || 'No indicado' }}</strong>
              </div>
            </div>

            <section class="mb-4">
              <h5 class="fw-bold">Personalidad</h5>
              <p class="text-muted">
                {{ animal.personalidad || 'No hay información de personalidad.' }}
              </p>
            </section>

            <section class="mb-4">
              <h5 class="fw-bold">Necesidades especiales</h5>
              <p class="text-muted">
                {{ animal.necesidadesEspeciales || 'No tiene necesidades especiales indicadas.' }}
              </p>
            </section>

            <section class="mb-4">
              <h5 class="fw-bold">Estado sanitario</h5>
              <p class="text-muted">
                {{ animal.estadoSanitario || 'No hay información sanitaria.' }}
              </p>
            </section>

            <div class="d-flex gap-2 flex-wrap">
              <button
                class="btn btn-success btn-lg"
                :disabled="animal.estado !== 'DISPONIBLE'"
                @click="iniciarSolicitud"
              >
                Iniciar solicitud
              </button>

              <button
                class="btn btn-outline-secondary btn-lg"
                @click="volver"
              >
                Volver
              </button>
            </div>

          </div>
        </div>
      </div>

    </div>

  </div>
</template>

<style scoped>
.animal-img-card {
  position: relative;
  border-radius: 22px;
  overflow: hidden;
}

.ficha-carousel-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 48px;
  height: 48px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  color: #198754;
  font-size: 2.1rem;
  font-weight: 900;
  line-height: 1;
  box-shadow: 0 10px 25px rgba(15, 23, 42, 0.20);
}

.ficha-carousel-btn.prev {
  left: 18px;
}

.ficha-carousel-btn.next {
  right: 18px;
}

.ficha-carousel-counter {
  position: absolute;
  right: 18px;
  bottom: 18px;
  background: rgba(15, 23, 42, 0.72);
  color: white;
  border-radius: 999px;
  padding: 7px 13px;
  font-weight: 900;
}

.animal-main-img {
  width: 100%;
  height: 520px;
  object-fit: cover;
  background: #f2f4f7;
}

.thumbs {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.thumb-btn {
  border: 3px solid transparent;
  border-radius: 14px;
  overflow: hidden;
  padding: 0;
  background: white;
  width: 92px;
  height: 78px;
  cursor: pointer;
}

.thumb-btn.active {
  border-color: #198754;
}

.thumb-btn img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.info-card {
  border-radius: 22px;
}

.info-card .card-body {
  padding: 32px;
}

.animal-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.animal-stats div {
  background: #f8faf9;
  border-radius: 16px;
  padding: 16px;
}

.animal-stats span {
  display: block;
  color: #667085;
  font-size: 0.85rem;
  font-weight: 800;
  margin-bottom: 4px;
}

.animal-stats strong {
  color: #1f2937;
}

@media (max-width: 768px) {
  .animal-main-img {
    height: 340px;
  }

  .animal-stats {
    grid-template-columns: 1fr;
  }

  .info-card .card-body {
    padding: 22px;
  }
}
</style>
