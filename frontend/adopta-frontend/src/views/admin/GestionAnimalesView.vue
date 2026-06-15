<script setup>
import { computed, onMounted, ref } from 'vue'
import { animalService } from '@/services/animalService'

const animales = ref([])
const especies = ref([])

const cargando = ref(false)
const guardando = ref(false)
const borrando = ref(null)
const cargandoImagenes = ref(false)
const subiendoImagenes = ref(false)

const error = ref('')
const mensaje = ref('')

const modalAbierto = ref(false)
const modoEdicion = ref(false)
const animalEditandoId = ref(null)

const imagenesAnimal = ref([])
const animalImagenesTitulo = ref('')
const animalImagenesId = ref(null)
const imagenCarruselIndex = ref(0)
const archivosSubidaImagenes = ref([])

const filtros = ref({
  nombre: '',
  especie: '',
  estado: '',
  pagina: 0,
  size: 100
})

const form = ref({
  idAnimal: null,
  nombre: '',
  especie: '',
  edad: '',
  tamano: '',
  personalidad: '',
  necesidadesEspeciales: '',
  estadoSanitario: '',
  estado: 'DISPONIBLE'
})

const estados = [
  'DISPONIBLE',
  'RESERVADO',
  'ADOPTADO'
]

const tamanos = [
  'Pequeño',
  'Mediano',
  'Grande'
]

const limpiarMensajes = () => {
  error.value = ''
  mensaje.value = ''
}

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const edadMaximaPorEspecie = (especie) => {
  const e = String(especie || '').trim().toLowerCase()

  if (e.includes('perro')) return 30
  if (e.includes('gato')) return 30
  if (e.includes('conejo')) return 15
  if (e.includes('hamster') || e.includes('hámster')) return 4
  if (e.includes('cobaya') || e.includes('cuyo')) return 8
  if (e.includes('huron') || e.includes('hurón')) return 12

  if (
    e.includes('ave') ||
    e.includes('pajaro') ||
    e.includes('pájaro') ||
    e.includes('loro')
  ) {
    return 80
  }

  if (e.includes('tortuga')) return 120

  return 40
}

const textoEdadPermitida = computed(() => {
  const especie = String(form.value.especie || '').trim()

  if (!especie) {
    return 'Introduce la especie para calcular el límite recomendado.'
  }

  return `Edad permitida para ${especie}: 0 - ${edadMaximaPorEspecie(especie)} años.`
})

const validarAnimalFront = () => {
  const nombre = String(form.value.nombre || '').trim()
  const especie = String(form.value.especie || '').trim()
  const edadRaw = form.value.edad
  const edad = Number(edadRaw)
  const tamano = String(form.value.tamano || '').trim()
  const personalidad = String(form.value.personalidad || '').trim()
  const estadoSanitario = String(form.value.estadoSanitario || '').trim()
  const necesidadesEspeciales = String(form.value.necesidadesEspeciales || '').trim()

  if (!nombre) {
    return 'El nombre del animal es obligatorio.'
  }

  if (nombre.length < 2) {
    return 'El nombre debe tener al menos 2 caracteres.'
  }

  if (nombre.length > 100) {
    return 'El nombre no puede superar los 100 caracteres.'
  }

  if (!especie) {
    return 'La especie del animal es obligatoria.'
  }

  if (especie.length < 3) {
    return 'La especie debe tener al menos 3 caracteres.'
  }

  if (especie.length > 50) {
    return 'La especie no puede superar los 50 caracteres.'
  }

  if (edadRaw === null || edadRaw === undefined || edadRaw === '') {
    return 'La edad del animal es obligatoria.'
  }

  if (Number.isNaN(edad)) {
    return 'La edad debe ser un número válido.'
  }

  if (!Number.isInteger(edad)) {
    return 'La edad debe ser un número entero.'
  }

  if (edad < 0) {
    return 'La edad no puede ser negativa.'
  }

  const edadMaxima = edadMaximaPorEspecie(especie)

  if (edad > edadMaxima) {
    return `La edad no es realista para la especie indicada. Para ${especie}, la edad máxima permitida es ${edadMaxima} años. Cambia la edad para poder guardar el animal.`
  }

  if (!tamano) {
    return 'El tamaño del animal es obligatorio.'
  }

  if (tamano.length > 50) {
    return 'El tamaño no puede superar los 50 caracteres.'
  }

  if (!personalidad) {
    return 'La personalidad del animal es obligatoria.'
  }

  if (personalidad.length < 10) {
    return 'La personalidad debe tener al menos 10 caracteres para que la ficha sea más completa.'
  }

  if (!estadoSanitario) {
    return 'El estado sanitario del animal es obligatorio.'
  }

  if (estadoSanitario.length < 5) {
    return 'El estado sanitario debe tener al menos 5 caracteres.'
  }

  if (necesidadesEspeciales.length > 1000) {
    return 'Las necesidades especiales no pueden superar los 1000 caracteres.'
  }

  if (!form.value.estado) {
    return 'El estado del animal es obligatorio.'
  }

  return null
}

const normalizarAnimal = (a) => {
  return {
    idAnimal: a.idAnimal || a.id_animal || a.id || null,
    nombre: a.nombre || '',
    especie: a.especie || '',
    edad: a.edad ?? '',
    tamano: a.tamano || '',
    personalidad: a.personalidad || '',
    necesidadesEspeciales: a.necesidadesEspeciales || a.necesidades_especiales || '',
    estadoSanitario: a.estadoSanitario || a.estado_sanitario || '',
    estado: a.estado || 'DISPONIBLE',
    fechaAlta: a.fechaAlta || a.fecha_alta || '',
    imagenPrincipal: a.imagenPrincipal || a.imagen || ''
  }
}

const cargar = async () => {
  cargando.value = true
  limpiarMensajes()

  try {
    const resp = await animalService.listarPaginado({
      page: filtros.value.pagina,
      size: filtros.value.size,
      sort: 'idAnimal'
    })

    const data = resp.data

    if (Array.isArray(data)) {
      animales.value = data.map(normalizarAnimal)
    } else if (Array.isArray(data?.content)) {
      animales.value = data.content.map(normalizarAnimal)
    } else {
      animales.value = []
    }
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value = obtenerMensajeError(e, 'Error cargando animales.')
    animales.value = []
  } finally {
    cargando.value = false
  }
}

const cargarEspecies = async () => {
  try {
    const resp = await animalService.listarEspecies()
    especies.value = Array.isArray(resp.data) ? resp.data : []
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    especies.value = []
  }
}

onMounted(async () => {
  await Promise.all([
    cargar(),
    cargarEspecies()
  ])
})

const animalesFiltrados = computed(() => {
  const nombre = filtros.value.nombre.trim().toLowerCase()
  const especie = filtros.value.especie.trim().toLowerCase()
  const estado = filtros.value.estado.trim().toUpperCase()

  return animales.value.filter((a) => {
    const coincideNombre =
      !nombre ||
      String(a.nombre || '').toLowerCase().includes(nombre)

    const coincideEspecie =
      !especie ||
      String(a.especie || '').toLowerCase() === especie

    const coincideEstado =
      !estado ||
      String(a.estado || '').toUpperCase() === estado

    return coincideNombre && coincideEspecie && coincideEstado
  })
})

const totalDisponibles = computed(() => {
  return animales.value.filter((a) => a.estado === 'DISPONIBLE').length
})

const totalReservados = computed(() => {
  return animales.value.filter((a) => a.estado === 'RESERVADO').length
})

const totalAdoptados = computed(() => {
  return animales.value.filter((a) => a.estado === 'ADOPTADO').length
})

const abrirCrear = () => {
  limpiarMensajes()
  modoEdicion.value = false
  animalEditandoId.value = null

  form.value = {
    idAnimal: null,
    nombre: '',
    especie: '',
    edad: '',
    tamano: '',
    personalidad: '',
    necesidadesEspeciales: '',
    estadoSanitario: '',
    estado: 'DISPONIBLE'
  }

  modalAbierto.value = true
}

const abrirEditar = async (animal) => {
  limpiarMensajes()
  modoEdicion.value = true
  animalEditandoId.value = animal.idAnimal

  form.value = {
    idAnimal: animal.idAnimal,
    nombre: animal.nombre || '',
    especie: animal.especie || '',
    edad: animal.edad ?? '',
    tamano: animal.tamano || '',
    personalidad: animal.personalidad || '',
    necesidadesEspeciales: animal.necesidadesEspeciales || '',
    estadoSanitario: animal.estadoSanitario || '',
    estado: animal.estado || 'DISPONIBLE'
  }

  modalAbierto.value = true
}

const cerrarModal = () => {
  modalAbierto.value = false
  modoEdicion.value = false
  animalEditandoId.value = null
}

const guardar = async () => {
  limpiarMensajes()

  const errorValidacion = validarAnimalFront()

  if (errorValidacion) {
    error.value = errorValidacion
    alert(errorValidacion)
    return
  }

  const payload = {
    nombre: String(form.value.nombre || '').trim(),
    especie: String(form.value.especie || '').trim(),
    edad: Number(form.value.edad),
    tamano: String(form.value.tamano || '').trim(),
    personalidad: String(form.value.personalidad || '').trim(),
    necesidadesEspeciales:
      String(form.value.necesidadesEspeciales || '').trim() || 'Ninguna',
    estadoSanitario: String(form.value.estadoSanitario || '').trim(),
    estado: form.value.estado || 'DISPONIBLE'
  }

  try {
    guardando.value = true

    if (modoEdicion.value && animalEditandoId.value) {
      await animalService.actualizar(animalEditandoId.value, payload)
      mensaje.value = 'Animal actualizado correctamente.'
      alert('Animal actualizado correctamente.')
    } else {
      await animalService.insertar(payload)
      mensaje.value = 'Animal creado correctamente.'
      alert('Animal creado correctamente.')
    }

    cerrarModal()
    await cargar()
    await cargarEspecies()
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    const mensajeError = obtenerMensajeError(
      e,
      'No se pudo guardar el animal.'
    )

    error.value = mensajeError
    alert(mensajeError)
  } finally {
    guardando.value = false
  }
}

const borrar = async (animal) => {
  limpiarMensajes()

  const idAnimal = animal?.idAnimal

  if (!idAnimal) {
    alert('ID de animal no válido.')
    return
  }

  const confirmar = confirm(
    `¿Seguro que quieres eliminar completamente a ${animal.nombre}? Esta acción puede borrar solicitudes, citas, documentos, favoritos e imágenes asociadas.`
  )

  if (!confirmar) {
    return
  }

  try {
    borrando.value = idAnimal

    const resp = await animalService.borrar(idAnimal)

    mensaje.value =
      resp.data?.mensaje ||
      'Animal eliminado correctamente.'

    alert(mensaje.value)

    await cargar()
    await cargarEspecies()
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    const mensajeError = obtenerMensajeError(
      e,
      'No se pudo eliminar el animal.'
    )

    error.value = mensajeError
    alert(mensajeError)
  } finally {
    borrando.value = null
  }
}

const verImagenes = async (animal) => {
  limpiarMensajes()
  imagenesAnimal.value = []
  archivosSubidaImagenes.value = []
  imagenCarruselIndex.value = 0
  animalImagenesTitulo.value = animal.nombre || 'Animal'
  animalImagenesId.value = animal.idAnimal || null

  if (!animal?.idAnimal) {
    return
  }

  try {
    cargandoImagenes.value = true

    const resp = await animalService.listarImagenes(animal.idAnimal)

    imagenesAnimal.value = Array.isArray(resp.data)
      ? resp.data
      : []
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value = obtenerMensajeError(e, 'No se pudieron cargar las imágenes.')
  } finally {
    cargandoImagenes.value = false
  }
}

const seleccionarArchivosImagenes = (event) => {
  limpiarMensajes()

  const archivos = Array.from(event.target.files || [])

  if (archivos.length === 0) {
    archivosSubidaImagenes.value = []
    return
  }

  const errorArchivo = archivos.find((archivo) => {
    return !archivo.type.startsWith('image/') || archivo.size > 5 * 1024 * 1024
  })

  if (errorArchivo) {
    archivosSubidaImagenes.value = []
    event.target.value = ''
    alert('Solo puedes subir imágenes JPG, PNG o WEBP de máximo 5MB cada una.')
    return
  }

  archivosSubidaImagenes.value = archivos
}


const soltarArchivosImagenes = (event) => {
  const archivos = Array.from(event.dataTransfer?.files || [])
  seleccionarArchivosImagenes({ target: { files: archivos, value: '' } })
}

const subirImagenesSeleccionadas = async () => {
  limpiarMensajes()

  if (!animalImagenesId.value) {
    alert('Selecciona primero un animal.')
    return
  }

  if (archivosSubidaImagenes.value.length === 0) {
    alert('Selecciona una o varias imágenes.')
    return
  }

  try {
    subiendoImagenes.value = true

    const resp = await animalService.subirImagenes(
      animalImagenesId.value,
      archivosSubidaImagenes.value
    )

    imagenesAnimal.value = Array.isArray(resp.data?.imagenes)
      ? resp.data.imagenes
      : []

    archivosSubidaImagenes.value = []
    imagenCarruselIndex.value = 0
    mensaje.value = resp.data?.mensaje || 'Imágenes subidas correctamente.'
    alert(mensaje.value)

    await cargar()
  } catch (e) {
    const mensajeError = obtenerMensajeError(e, 'No se pudieron subir las imágenes.')
    error.value = mensajeError
    alert(mensajeError)
  } finally {
    subiendoImagenes.value = false
  }
}

const borrarImagenAnimal = async (img) => {
  limpiarMensajes()

  if (!img?.idImagen) {
    alert('ID de imagen no válido.')
    return
  }

  if (!confirm('¿Seguro que quieres eliminar esta imagen?')) {
    return
  }

  try {
    const resp = await animalService.borrarImagen(img.idImagen)

    imagenesAnimal.value = Array.isArray(resp.data?.imagenes)
      ? resp.data.imagenes
      : imagenesAnimal.value.filter((i) => i.idImagen !== img.idImagen)

    if (imagenCarruselIndex.value >= imagenesAnimal.value.length) {
      imagenCarruselIndex.value = Math.max(0, imagenesAnimal.value.length - 1)
    }

    mensaje.value = resp.data?.mensaje || 'Imagen eliminada correctamente.'
    alert(mensaje.value)

    await cargar()
  } catch (e) {
    const mensajeError = obtenerMensajeError(e, 'No se pudo eliminar la imagen.')
    error.value = mensajeError
    alert(mensajeError)
  }
}

const urlImagenAdmin = (img) => {
  const valor = img?.urlCompleta || img?.urlImagen || img?.nombreArchivo || ''

  if (!valor) return '/img/perrera.jpg'

  if (String(valor).startsWith('http://') || String(valor).startsWith('https://')) {
    return valor
  }

  if (String(valor).startsWith('/uploads/')) {
    return `http://localhost:8080${valor}`
  }

  return `http://localhost:8080/uploads/${valor}`
}

const imagenActualAdmin = computed(() => {
  if (imagenesAnimal.value.length === 0) {
    return null
  }

  const index = Math.min(
    Math.max(0, imagenCarruselIndex.value),
    imagenesAnimal.value.length - 1
  )

  return imagenesAnimal.value[index] || null
})

const moverCarruselAdmin = (direccion) => {
  if (imagenesAnimal.value.length <= 1) return

  imagenCarruselIndex.value =
    (imagenCarruselIndex.value + direccion + imagenesAnimal.value.length) %
    imagenesAnimal.value.length
}

const claseEstado = (estado) => {
  const e = String(estado || '').toUpperCase()

  if (e === 'DISPONIBLE') return 'badge bg-success'
  if (e === 'RESERVADO') return 'badge bg-warning text-dark'
  if (e === 'ADOPTADO') return 'badge bg-secondary'

  return 'badge bg-light text-dark'
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'

  try {
    return new Date(fecha).toLocaleDateString('es-ES')
  } catch {
    return 'Sin fecha'
  }
}
</script>

<template>
  <div class="container py-4">

    <div class="d-flex justify-content-between align-items-start gap-3 mb-4">
      <div>
        <h1 class="text-success fw-bold mb-1">
          Gestión de animales
        </h1>

        <p class="text-muted mb-0">
          Crea, edita y administra los animales disponibles para adopción.
        </p>
      </div>

      <div class="d-flex gap-2">
        <button
          type="button"
          class="btn btn-outline-success"
          @click="cargar"
        >
          Actualizar
        </button>

        <button
          type="button"
          class="btn btn-success"
          @click="abrirCrear"
        >
          Nuevo animal
        </button>
      </div>
    </div>

    <div
      v-if="mensaje"
      class="alert alert-success"
    >
      {{ mensaje }}
    </div>

    <div
      v-if="error"
      class="alert alert-danger"
    >
      {{ error }}
    </div>

    <div class="row g-3 mb-4">
      <div class="col-md-3">
        <div class="card shadow-sm border-0">
          <div class="card-body">
            <span class="text-muted fw-semibold">Total</span>
            <h2 class="text-success mb-0">
              {{ animales.length }}
            </h2>
          </div>
        </div>
      </div>

      <div class="col-md-3">
        <div class="card shadow-sm border-0">
          <div class="card-body">
            <span class="text-muted fw-semibold">Disponibles</span>
            <h2 class="text-success mb-0">
              {{ totalDisponibles }}
            </h2>
          </div>
        </div>
      </div>

      <div class="col-md-3">
        <div class="card shadow-sm border-0">
          <div class="card-body">
            <span class="text-muted fw-semibold">Reservados</span>
            <h2 class="text-warning mb-0">
              {{ totalReservados }}
            </h2>
          </div>
        </div>
      </div>

      <div class="col-md-3">
        <div class="card shadow-sm border-0">
          <div class="card-body">
            <span class="text-muted fw-semibold">Adoptados</span>
            <h2 class="text-secondary mb-0">
              {{ totalAdoptados }}
            </h2>
          </div>
        </div>
      </div>
    </div>

    <div class="card shadow-sm border-0 mb-4">
      <div class="card-body">
        <div class="row g-3 align-items-end">
          <div class="col-md-4">
            <label class="form-label">
              Buscar por nombre
            </label>

            <input
              v-model="filtros.nombre"
              type="text"
              class="form-control"
              placeholder="Ejemplo: Luna"
            />
          </div>

          <div class="col-md-3">
            <label class="form-label">
              Especie
            </label>

            <select
              v-model="filtros.especie"
              class="form-select"
            >
              <option value="">
                Todas
              </option>

              <option
                v-for="esp in especies"
                :key="esp"
                :value="esp"
              >
                {{ esp }}
              </option>
            </select>
          </div>

          <div class="col-md-3">
            <label class="form-label">
              Estado
            </label>

            <select
              v-model="filtros.estado"
              class="form-select"
            >
              <option value="">
                Todos
              </option>

              <option
                v-for="estado in estados"
                :key="estado"
                :value="estado"
              >
                {{ estado }}
              </option>
            </select>
          </div>

          <div class="col-md-2">
            <button
              type="button"
              class="btn btn-outline-secondary w-100"
              @click="filtros.nombre = ''; filtros.especie = ''; filtros.estado = ''"
            >
              Limpiar
            </button>
          </div>
        </div>
      </div>
    </div>

    <div
      v-if="cargando"
      class="alert alert-info"
    >
      Cargando animales...
    </div>

    <div
      v-else-if="animalesFiltrados.length === 0"
      class="alert alert-warning"
    >
      No hay animales que coincidan con los filtros.
    </div>

    <div
      v-else
      class="card shadow-sm border-0"
    >
      <div class="table-responsive">
        <table class="table align-middle mb-0">
          <thead class="table-light">
            <tr>
              <th>ID</th>
              <th>Animal</th>
              <th>Especie</th>
              <th>Edad</th>
              <th>Tamaño</th>
              <th>Estado</th>
              <th>Alta</th>
              <th class="text-end">
                Acciones
              </th>
            </tr>
          </thead>

          <tbody>
            <tr
              v-for="animal in animalesFiltrados"
              :key="animal.idAnimal"
            >
              <td>
                #{{ animal.idAnimal }}
              </td>

              <td>
                <strong>{{ animal.nombre }}</strong>
                <div class="text-muted small">
                  {{ animal.personalidad || 'Sin personalidad' }}
                </div>
              </td>

              <td>
                {{ animal.especie }}
              </td>

              <td>
                {{ animal.edad }} años
              </td>

              <td>
                {{ animal.tamano }}
              </td>

              <td>
                <span :class="claseEstado(animal.estado)">
                  {{ animal.estado }}
                </span>
              </td>

              <td>
                {{ formatearFecha(animal.fechaAlta) }}
              </td>

              <td class="text-end">
                <div class="btn-group btn-group-sm">
                  <button
                    type="button"
                    class="btn btn-outline-primary"
                    @click="abrirEditar(animal)"
                  >
                    Editar
                  </button>

                  <button
                    type="button"
                    class="btn btn-outline-secondary"
                    @click="verImagenes(animal)"
                  >
                    Imágenes
                  </button>

                  <button
                    type="button"
                    class="btn btn-outline-danger"
                    :disabled="borrando === animal.idAnimal"
                    @click="borrar(animal)"
                  >
                    {{
                      borrando === animal.idAnimal
                        ? 'Borrando...'
                        : 'Eliminar'
                    }}
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- MODAL CREAR / EDITAR -->
    <div
      v-if="modalAbierto"
      class="modal-backdrop-custom"
      @click.self="cerrarModal"
    >
      <div class="modal-card-custom">
        <div class="d-flex justify-content-between align-items-start mb-3">
          <div>
            <h2 class="h4 text-success fw-bold mb-1">
              {{ modoEdicion ? 'Editar animal' : 'Nuevo animal' }}
            </h2>

            <p class="text-muted mb-0">
              Completa una ficha profesional y realista.
            </p>
          </div>

          <button
            type="button"
            class="btn-close"
            @click="cerrarModal"
          ></button>
        </div>

        <div
          v-if="error"
          class="alert alert-danger"
        >
          {{ error }}
        </div>

        <form @submit.prevent="guardar">
          <div class="row g-3">

            <div class="col-md-6">
              <label class="form-label">
                Nombre *
              </label>

              <input
                v-model.trim="form.nombre"
                type="text"
                class="form-control"
                maxlength="100"
                required
              />
            </div>

            <div class="col-md-6">
              <label class="form-label">
                Especie *
              </label>

              <input
                v-model.trim="form.especie"
                type="text"
                class="form-control"
                list="lista-especies"
                maxlength="50"
                placeholder="Perro, Gato, Conejo..."
                required
              />

              <datalist id="lista-especies">
                <option
                  v-for="esp in especies"
                  :key="esp"
                  :value="esp"
                />
              </datalist>
            </div>

            <div class="col-md-4">
              <label class="form-label">
                Edad *
              </label>

              <input
                v-model.number="form.edad"
                type="number"
                class="form-control"
                min="0"
                :max="edadMaximaPorEspecie(form.especie)"
                step="1"
                required
              />

              <small class="text-muted">
                {{ textoEdadPermitida }}
              </small>
            </div>

            <div class="col-md-4">
              <label class="form-label">
                Tamaño *
              </label>

              <select
                v-model="form.tamano"
                class="form-select"
                required
              >
                <option value="">
                  Selecciona tamaño
                </option>

                <option
                  v-for="tamano in tamanos"
                  :key="tamano"
                  :value="tamano"
                >
                  {{ tamano }}
                </option>
              </select>
            </div>

            <div class="col-md-4">
              <label class="form-label">
                Estado *
              </label>

              <select
                v-model="form.estado"
                class="form-select"
                required
              >
                <option
                  v-for="estado in estados"
                  :key="estado"
                  :value="estado"
                >
                  {{ estado }}
                </option>
              </select>
            </div>

            <div class="col-12">
              <label class="form-label">
                Personalidad *
              </label>

              <textarea
                v-model.trim="form.personalidad"
                class="form-control"
                rows="3"
                minlength="10"
                placeholder="Ejemplo: Cariñoso, sociable y tranquilo con niños."
                required
              ></textarea>

              <small class="text-muted">
                Mínimo 10 caracteres.
              </small>
            </div>

            <div class="col-12">
              <label class="form-label">
                Estado sanitario *
              </label>

              <textarea
                v-model.trim="form.estadoSanitario"
                class="form-control"
                rows="2"
                minlength="5"
                placeholder="Ejemplo: Vacunado, desparasitado y esterilizado."
                required
              ></textarea>
            </div>

            <div class="col-12">
              <label class="form-label">
                Necesidades especiales
              </label>

              <textarea
                v-model.trim="form.necesidadesEspeciales"
                class="form-control"
                rows="2"
                maxlength="1000"
                placeholder="Ejemplo: Ninguna, dieta especial, medicación..."
              ></textarea>
            </div>
          </div>

          <div class="d-flex justify-content-end gap-2 mt-4">
            <button
              type="button"
              class="btn btn-outline-secondary"
              @click="cerrarModal"
            >
              Cancelar
            </button>

            <button
              type="submit"
              class="btn btn-success"
              :disabled="guardando"
            >
              {{
                guardando
                  ? 'Guardando...'
                  : modoEdicion
                    ? 'Guardar cambios'
                    : 'Crear animal'
              }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- IMÁGENES -->
    <div
      v-if="animalImagenesTitulo"
      class="card shadow-sm border-0 mt-4"
    >
      <div class="card-body">
        <div class="d-flex justify-content-between align-items-center mb-3">
          <h2 class="h5 mb-0">
            Imágenes de {{ animalImagenesTitulo }}
          </h2>

          <button
            type="button"
            class="btn btn-sm btn-outline-secondary"
            @click="animalImagenesTitulo = ''; animalImagenesId = null; imagenesAnimal = []; archivosSubidaImagenes = []"
          >
            Cerrar
          </button>
        </div>

        <div class="imagenes-upload-panel mb-4">
          <div>
            <strong>Añadir imágenes</strong>
            <p class="text-muted mb-0">
              Puedes seleccionar varias imágenes a la vez. Se mostrarán en carrusel en catálogo y ficha.
            </p>
          </div>

          <div class="imagenes-upload-actions">
            <label class="drop-zone image-drop-zone" @dragover.prevent @drop.prevent="soltarArchivosImagenes">
              <input
                type="file"
                accept="image/png,image/jpeg,image/jpg,image/webp"
                multiple
                @change="seleccionarArchivosImagenes"
              />
              <span>{{ archivosSubidaImagenes.length ? `${archivosSubidaImagenes.length} imagen(es) listas` : 'Arrastra imágenes aquí o haz clic para seleccionarlas' }}</span>
            </label>

            <button
              type="button"
              class="btn btn-success"
              :disabled="subiendoImagenes || archivosSubidaImagenes.length === 0"
              @click="subirImagenesSeleccionadas"
            >
              {{ subiendoImagenes ? 'Subiendo...' : 'Subir imágenes' }}
            </button>
          </div>

          <small
            v-if="archivosSubidaImagenes.length"
            class="text-success fw-semibold"
          >
            {{ archivosSubidaImagenes.length }} imagen(es) seleccionada(s).
          </small>
        </div>

        <div
          v-if="cargandoImagenes"
          class="alert alert-info"
        >
          Cargando imágenes...
        </div>

        <div
          v-else-if="imagenesAnimal.length === 0"
          class="alert alert-warning"
        >
          Este animal no tiene imágenes. Sube una o varias imágenes para activar el carrusel.
        </div>

        <div
          v-else
          class="admin-animal-carousel"
        >
          <div class="admin-carousel-main">
            <img
              :src="urlImagenAdmin(imagenActualAdmin)"
              class="animal-img-main"
              alt="Imagen del animal"
            />

            <template v-if="imagenesAnimal.length > 1">
              <button
                type="button"
                class="admin-carousel-btn prev"
                @click="moverCarruselAdmin(-1)"
              >
                ‹
              </button>

              <button
                type="button"
                class="admin-carousel-btn next"
                @click="moverCarruselAdmin(1)"
              >
                ›
              </button>

              <span class="admin-carousel-counter">
                {{ imagenCarruselIndex + 1 }}/{{ imagenesAnimal.length }}
              </span>
            </template>
          </div>

          <div class="admin-carousel-thumbs">
            <button
              v-for="(img, index) in imagenesAnimal"
              :key="img.idImagen"
              type="button"
              class="admin-thumb"
              :class="{ active: imagenCarruselIndex === index }"
              @click="imagenCarruselIndex = index"
            >
              <img
                :src="urlImagenAdmin(img)"
                alt="Miniatura del animal"
              />
            </button>
          </div>

          <div class="admin-carousel-actions">
            <button
              type="button"
              class="btn btn-outline-danger"
              @click="borrarImagenAnimal(imagenActualAdmin)"
            >
              Eliminar imagen actual
            </button>
          </div>
        </div>
      </div>
    </div>

  </div>
</template>

<style scoped>
.modal-backdrop-custom {
  position: fixed;
  inset: 0;
  z-index: 2000;
  background: rgba(15, 23, 42, 0.55);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.modal-card-custom {
  width: min(880px, 100%);
  max-height: 92vh;
  overflow-y: auto;
  background: #ffffff;
  border-radius: 18px;
  padding: 24px;
  box-shadow: 0 20px 60px rgba(15, 23, 42, 0.28);
}

.animal-img {
  width: 100%;
  height: 180px;
  object-fit: cover;
}


.imagenes-upload-panel {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 16px;
  display: grid;
  gap: 14px;
}

.imagenes-upload-actions {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 12px;
  align-items: center;
}

.admin-animal-carousel {
  display: grid;
  gap: 14px;
}

.admin-carousel-main {
  position: relative;
  background: #eaf7ef;
  border-radius: 18px;
  overflow: hidden;
  min-height: 360px;
}

.animal-img-main {
  width: 100%;
  height: 420px;
  object-fit: cover;
  display: block;
}

.admin-carousel-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 42px;
  height: 42px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  color: #198754;
  font-size: 2rem;
  font-weight: 900;
  line-height: 1;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.18);
}

.admin-carousel-btn.prev {
  left: 14px;
}

.admin-carousel-btn.next {
  right: 14px;
}

.admin-carousel-counter {
  position: absolute;
  right: 14px;
  bottom: 14px;
  background: rgba(15, 23, 42, 0.72);
  color: white;
  border-radius: 999px;
  padding: 6px 12px;
  font-weight: 900;
}

.admin-carousel-thumbs {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.admin-thumb {
  width: 94px;
  height: 74px;
  border: 3px solid transparent;
  border-radius: 14px;
  overflow: hidden;
  padding: 0;
  background: white;
}

.admin-thumb.active {
  border-color: #198754;
}

.admin-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.admin-carousel-actions {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 768px) {
  .imagenes-upload-actions {
    grid-template-columns: 1fr;
  }

  .animal-img-main {
    height: 280px;
  }
}

.table td,
.table th {
  vertical-align: middle;
}
.drop-zone{border:2px dashed #bde5ca;background:#f8faf9;border-radius:18px;padding:14px;display:grid;place-items:center;text-align:center;color:#198754;font-weight:900;cursor:pointer;transition:.2s}.drop-zone input{display:none}.drop-zone:hover{background:#eaf7ef;border-color:#198754}.image-drop-zone{min-height:58px}
</style>
