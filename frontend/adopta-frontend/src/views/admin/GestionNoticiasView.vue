<script setup>
import { computed, onMounted, ref } from 'vue'
import { noticiaService } from '@/services/noticiaService'

const noticias = ref([])
const cargando = ref(false)
const guardando = ref(false)
const borrando = ref(null)
const subiendoCabecera = ref(false)
const subiendoCuerpo = ref(false)

const error = ref('')
const mensaje = ref('')

const modalAbierto = ref(false)
const editando = ref(false)
const idEditando = ref(null)

const busqueda = ref('')
const filtro = ref('todas')

const imagenArchivo = ref(null)
const previewImagen = ref('')

const imagenCuerpoUrl = ref('')
const imagenCuerpoArchivo = ref(null)
const imagenCuerpoPreview = ref('')
const imagenCuerpoPosicion = ref('despues_primer_parrafo')
const imagenCuerpoTitulo = ref('')

const form = ref({
  titulo: '',
  resumen: '',
  contenido: '',
  imagen: '',
  categoria: 'Actualidad',
  autor: 'AdoptaUnCompañero',
  publicada: true,
  destacada: false,
  imagenesCuerpo: []
})

const categorias = [
  'Actualidad',
  'Adopciones',
  'Consejos',
  'Eventos',
  'Campañas',
  'Tienda solidaria',
  'Voluntariado'
]

const posicionesImagen = [
  { value: 'despues_resumen', label: 'Debajo del resumen' },
  { value: 'inicio', label: 'Al inicio del cuerpo' },
  { value: 'despues_primer_parrafo', label: 'Después del primer párrafo' },
  { value: 'medio', label: 'A mitad del contenido' },
  { value: 'final', label: 'Al final de la noticia' },
  { value: 'galeria', label: 'Galería final' }
]

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const parseImagenesCuerpo = (valor) => {
  if (!valor) return []

  if (Array.isArray(valor)) {
    return valor
      .map(normalizarImagenCuerpo)
      .filter((img) => img.url)
  }

  if (typeof valor === 'string') {
    try {
      const parsed = JSON.parse(valor)
      return parseImagenesCuerpo(parsed)
    } catch {
      return valor
        .split(',')
        .map((url) => normalizarImagenCuerpo({ url: url.trim() }))
        .filter((img) => img.url)
    }
  }

  return []
}

const normalizarImagenCuerpo = (img) => {
  if (typeof img === 'string') {
    return {
      url: img.trim(),
      posicion: 'galeria',
      titulo: ''
    }
  }

  return {
    url: String(img?.url || img?.imagen || img?.src || '').trim(),
    posicion: String(img?.posicion || img?.position || 'galeria').trim(),
    titulo: String(img?.titulo || img?.caption || img?.descripcion || '').trim()
  }
}

const normalizarNoticia = (n) => {
  return {
    idNoticia: n.idNoticia || n.id_noticia || n.id,
    titulo: n.titulo || '',
    resumen: n.resumen || n.descripcion || n.subtitulo || '',
    contenido: n.contenido || '',
    imagen: n.imagen || n.imagenUrl || n.urlImagen || '',
    imagenesCuerpo: parseImagenesCuerpo(n.imagenesCuerpo || n.imagenesContenido),
    categoria: n.categoria || 'Actualidad',
    autor: n.autor || n.nombreAutor || 'AdoptaUnCompañero',
    fecha: n.fecha || n.fechaPublicacion || '',
    publicada: n.publicada !== false,
    destacada: Boolean(n.destacada)
  }
}

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''

    const resp = await noticiaService
      .listarAdmin()
      .catch(() => noticiaService.listarPublicadas())

    noticias.value = Array.isArray(resp.data)
      ? resp.data.map(normalizarNoticia)
      : []
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudieron cargar las noticias.')
  } finally {
    cargando.value = false
  }
}

onMounted(cargar)

const noticiasFiltradas = computed(() => {
  const texto = busqueda.value.trim().toLowerCase()

  return noticias.value.filter((n) => {
    const coincideTexto =
      !texto ||
      n.titulo.toLowerCase().includes(texto) ||
      n.resumen.toLowerCase().includes(texto) ||
      n.categoria.toLowerCase().includes(texto) ||
      n.autor.toLowerCase().includes(texto)

    const coincideFiltro =
      filtro.value === 'todas' ||
      (filtro.value === 'publicadas' && n.publicada) ||
      (filtro.value === 'borradores' && !n.publicada) ||
      (filtro.value === 'destacadas' && n.destacada) ||
      n.categoria.toLowerCase() === filtro.value.toLowerCase()

    return coincideTexto && coincideFiltro
  })
})

const totalPublicadas = computed(() => noticias.value.filter((n) => n.publicada).length)
const totalDestacadas = computed(() => noticias.value.filter((n) => n.destacada).length)
const totalBorradores = computed(() => noticias.value.filter((n) => !n.publicada).length)
const totalConGaleria = computed(() => noticias.value.filter((n) => n.imagenesCuerpo.length > 0).length)

const limpiarForm = () => {
  form.value = {
    titulo: '',
    resumen: '',
    contenido: '',
    imagen: '',
    categoria: 'Actualidad',
    autor: 'AdoptaUnCompañero',
    publicada: true,
    destacada: false,
    imagenesCuerpo: []
  }
}

const limpiarEditorImagenCuerpo = () => {
  imagenCuerpoUrl.value = ''
  imagenCuerpoArchivo.value = null
  imagenCuerpoPreview.value = ''
  imagenCuerpoPosicion.value = 'despues_primer_parrafo'
  imagenCuerpoTitulo.value = ''
}

const abrirCrear = () => {
  error.value = ''
  mensaje.value = ''
  editando.value = false
  idEditando.value = null
  imagenArchivo.value = null
  previewImagen.value = ''
  limpiarEditorImagenCuerpo()
  limpiarForm()
  modalAbierto.value = true
}

const abrirEditar = (noticia) => {
  error.value = ''
  mensaje.value = ''
  editando.value = true
  idEditando.value = noticia.idNoticia
  imagenArchivo.value = null
  previewImagen.value = noticia.imagen || ''
  limpiarEditorImagenCuerpo()

  form.value = {
    titulo: noticia.titulo,
    resumen: noticia.resumen,
    contenido: noticia.contenido,
    imagen: noticia.imagen,
    categoria: noticia.categoria,
    autor: noticia.autor,
    publicada: noticia.publicada,
    destacada: noticia.destacada,
    imagenesCuerpo: parseImagenesCuerpo(noticia.imagenesCuerpo)
  }

  modalAbierto.value = true
}

const cerrarModal = () => {
  modalAbierto.value = false
  editando.value = false
  idEditando.value = null
  imagenArchivo.value = null
  previewImagen.value = ''
  limpiarEditorImagenCuerpo()
}

const validar = () => {
  if (!form.value.titulo.trim()) return 'El título es obligatorio.'
  if (form.value.titulo.trim().length < 5) return 'El título debe tener al menos 5 caracteres.'
  if (!form.value.resumen.trim()) return 'El resumen es obligatorio.'
  if (form.value.resumen.trim().length < 20) return 'El resumen debe tener al menos 20 caracteres.'
  if (!form.value.contenido.trim()) return 'El contenido es obligatorio.'
  if (form.value.contenido.trim().length < 50) return 'El contenido debe tener al menos 50 caracteres.'
  return null
}

const seleccionarImagenArchivo = (event) => {
  const archivo = event.target.files?.[0] || null

  imagenArchivo.value = archivo

  if (!archivo) {
    previewImagen.value = ''
    return
  }

  if (!archivo.type.startsWith('image/')) {
    alert('Debes seleccionar una imagen válida.')
    imagenArchivo.value = null
    previewImagen.value = ''
    event.target.value = ''
    return
  }

  if (archivo.size > 5 * 1024 * 1024) {
    alert('La imagen no puede superar los 5MB.')
    imagenArchivo.value = null
    previewImagen.value = ''
    event.target.value = ''
    return
  }

  previewImagen.value = URL.createObjectURL(archivo)
}

const quitarImagenArchivo = () => {
  imagenArchivo.value = null
  previewImagen.value = ''
}

const seleccionarImagenCuerpoArchivo = (event) => {
  const archivo = event.target.files?.[0] || null

  imagenCuerpoArchivo.value = archivo

  if (!archivo) {
    imagenCuerpoPreview.value = ''
    return
  }

  if (!archivo.type.startsWith('image/')) {
    alert('Debes seleccionar una imagen válida.')
    imagenCuerpoArchivo.value = null
    imagenCuerpoPreview.value = ''
    event.target.value = ''
    return
  }

  if (archivo.size > 5 * 1024 * 1024) {
    alert('La imagen no puede superar los 5MB.')
    imagenCuerpoArchivo.value = null
    imagenCuerpoPreview.value = ''
    event.target.value = ''
    return
  }

  imagenCuerpoPreview.value = URL.createObjectURL(archivo)
}

const agregarImagenCuerpo = async () => {
  error.value = ''

  try {
    let url = imagenCuerpoUrl.value.trim()

    if (imagenCuerpoArchivo.value) {
      subiendoCuerpo.value = true
      const respImagen = await noticiaService.subirImagen(imagenCuerpoArchivo.value)
      url = respImagen.data?.url || respImagen.data?.imagen || respImagen.data?.urlImagen || url
    }

    if (!url) {
      alert('Debes indicar una URL o subir una imagen desde el PC.')
      return
    }

    form.value.imagenesCuerpo.push({
      url,
      posicion: imagenCuerpoPosicion.value,
      titulo: imagenCuerpoTitulo.value.trim()
    })

    limpiarEditorImagenCuerpo()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo añadir la imagen al cuerpo.')
    alert(error.value)
  } finally {
    subiendoCuerpo.value = false
  }
}

const eliminarImagenCuerpo = (index) => {
  form.value.imagenesCuerpo.splice(index, 1)
}

const moverImagenCuerpo = (index, direccion) => {
  const nuevo = index + direccion

  if (nuevo < 0 || nuevo >= form.value.imagenesCuerpo.length) return

  const copia = [...form.value.imagenesCuerpo]
  const [item] = copia.splice(index, 1)
  copia.splice(nuevo, 0, item)
  form.value.imagenesCuerpo = copia
}

const usarComoCabecera = (img) => {
  form.value.imagen = img.url
  previewImagen.value = img.url
}

const guardar = async () => {
  error.value = ''
  mensaje.value = ''

  const err = validar()

  if (err) {
    error.value = err
    alert(err)
    return
  }

  try {
    guardando.value = true

    let imagenFinal = form.value.imagen.trim()

    if (imagenArchivo.value) {
      subiendoCabecera.value = true
      const respImagen = await noticiaService.subirImagen(imagenArchivo.value)
      imagenFinal = respImagen.data?.url || respImagen.data?.imagen || respImagen.data?.urlImagen || imagenFinal
    }

    const payload = {
      titulo: form.value.titulo.trim(),
      resumen: form.value.resumen.trim(),
      contenido: form.value.contenido.trim(),
      imagen: imagenFinal,
      categoria: form.value.categoria,
      autor: form.value.autor.trim() || 'AdoptaUnCompañero',
      publicada: Boolean(form.value.publicada),
      destacada: Boolean(form.value.destacada),
      imagenesCuerpo: JSON.stringify(form.value.imagenesCuerpo || []),
      imagenesContenido: JSON.stringify(form.value.imagenesCuerpo || [])
    }

    if (editando.value && idEditando.value) {
      await noticiaService.actualizar(idEditando.value, payload)
      mensaje.value = 'Noticia actualizada correctamente.'
    } else {
      await noticiaService.crear(payload)
      mensaje.value = 'Noticia creada correctamente.'
    }

    alert(mensaje.value)

    cerrarModal()
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo guardar la noticia.')
    alert(error.value)
  } finally {
    guardando.value = false
    subiendoCabecera.value = false
  }
}

const borrar = async (noticia) => {
  const ok = confirm(`¿Seguro que quieres eliminar la noticia "${noticia.titulo}"?`)
  if (!ok) return

  try {
    borrando.value = noticia.idNoticia
    error.value = ''
    mensaje.value = ''

    await noticiaService.borrar(noticia.idNoticia)

    mensaje.value = 'Noticia eliminada correctamente.'
    alert(mensaje.value)
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo eliminar la noticia.')
    alert(error.value)
  } finally {
    borrando.value = null
  }
}

const togglePublicada = async (noticia) => {
  try {
    await noticiaService.publicar(noticia.idNoticia, !noticia.publicada)
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo cambiar el estado de publicación.')
    alert(error.value)
  }
}

const toggleDestacada = async (noticia) => {
  try {
    await noticiaService.destacar(noticia.idNoticia, !noticia.destacada)
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo cambiar el estado destacado.')
    alert(error.value)
  }
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'
  try {
    return new Date(fecha).toLocaleDateString('es-ES')
  } catch {
    return 'Sin fecha'
  }
}

const etiquetaPosicion = (valor) => {
  return posicionesImagen.find((p) => p.value === valor)?.label || 'Galería final'
}
</script>

<template>
  <div class="gestion-noticias-page">
    <div class="container py-4">
      <section class="admin-hero mb-4">
        <div>
          <span>Panel de administración</span>
          <h1>Gestión de noticias</h1>
          <p>
            Crea noticias con imagen de cabecera, imágenes dentro del cuerpo y una composición más profesional.
          </p>
        </div>

        <button
          type="button"
          class="btn btn-light btn-lg fw-bold"
          @click="abrirCrear"
        >
          Nueva noticia
        </button>
      </section>

      <div v-if="error" class="alert alert-danger shadow-sm">
        {{ error }}
      </div>

      <div v-if="mensaje" class="alert alert-success shadow-sm">
        {{ mensaje }}
      </div>

      <div class="row g-3 mb-4">
        <div class="col-md-3">
          <div class="stat-card">
            <span>Total</span>
            <strong>{{ noticias.length }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <span>Publicadas</span>
            <strong>{{ totalPublicadas }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <span>Destacadas</span>
            <strong>{{ totalDestacadas }}</strong>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <span>Con imágenes</span>
            <strong>{{ totalConGaleria }}</strong>
          </div>
        </div>
      </div>

      <section class="toolbar-admin mb-4">
        <input
          v-model="busqueda"
          type="text"
          class="form-control"
          placeholder="Buscar por título, resumen, autor o categoría..."
        />

        <select v-model="filtro" class="form-select">
          <option value="todas">Todas</option>
          <option value="publicadas">Publicadas</option>
          <option value="borradores">Borradores</option>
          <option value="destacadas">Destacadas</option>
          <option v-for="cat in categorias" :key="cat" :value="cat">
            {{ cat }}
          </option>
        </select>

        <button type="button" class="btn btn-outline-success" @click="cargar">
          Actualizar
        </button>
      </section>

      <div v-if="cargando" class="alert alert-info">
        Cargando noticias...
      </div>

      <div v-else-if="noticiasFiltradas.length === 0" class="empty-card">
        No hay noticias que coincidan con los filtros.
      </div>

      <div v-else class="row g-4">
        <div
          v-for="noticia in noticiasFiltradas"
          :key="noticia.idNoticia"
          class="col-lg-6"
        >
          <article class="admin-news-card">
            <div class="admin-news-img">
              <img v-if="noticia.imagen" :src="noticia.imagen" :alt="noticia.titulo" />
              <div v-else class="img-placeholder">Sin cabecera</div>
            </div>

            <div class="admin-news-body">
              <div class="badges">
                <span class="badge" :class="noticia.publicada ? 'bg-success' : 'bg-secondary'">
                  {{ noticia.publicada ? 'Publicada' : 'Borrador' }}
                </span>

                <span v-if="noticia.destacada" class="badge bg-warning text-dark">
                  Destacada
                </span>

                <span class="badge bg-light text-success border">
                  {{ noticia.categoria }}
                </span>

                <span v-if="noticia.imagenesCuerpo.length" class="badge bg-info text-dark">
                  {{ noticia.imagenesCuerpo.length }} imágenes cuerpo
                </span>
              </div>

              <h2>{{ noticia.titulo }}</h2>
              <p>{{ noticia.resumen }}</p>

              <small>{{ formatearFecha(noticia.fecha) }} · {{ noticia.autor }}</small>

              <div class="actions">
                <button class="btn btn-sm btn-outline-primary" @click="abrirEditar(noticia)">
                  Editar
                </button>

                <button class="btn btn-sm btn-outline-success" @click="togglePublicada(noticia)">
                  {{ noticia.publicada ? 'Ocultar' : 'Publicar' }}
                </button>

                <button class="btn btn-sm btn-outline-warning" @click="toggleDestacada(noticia)">
                  {{ noticia.destacada ? 'Quitar destacada' : 'Destacar' }}
                </button>

                <button
                  class="btn btn-sm btn-outline-danger"
                  :disabled="borrando === noticia.idNoticia"
                  @click="borrar(noticia)"
                >
                  {{ borrando === noticia.idNoticia ? 'Eliminando...' : 'Eliminar' }}
                </button>
              </div>
            </div>
          </article>
        </div>
      </div>

      <div v-if="modalAbierto" class="modal-layer" @click.self="cerrarModal">
        <div class="modal-card modal-card-wide">
          <div class="modal-head">
            <div>
              <h2>{{ editando ? 'Editar noticia' : 'Nueva noticia' }}</h2>
              <p>
                Define cabecera, contenido e imágenes interiores indicando dónde deben aparecer.
              </p>
            </div>

            <button type="button" class="btn-close" @click="cerrarModal"></button>
          </div>

          <form @submit.prevent="guardar">
            <div class="row g-4">
              <div class="col-lg-8">
                <div class="editor-panel">
                  <h3>Contenido principal</h3>

                  <div class="row g-3">
                    <div class="col-md-8">
                      <label class="form-label">Título *</label>
                      <input
                        v-model.trim="form.titulo"
                        type="text"
                        class="form-control"
                        maxlength="150"
                        required
                      />
                    </div>

                    <div class="col-md-4">
                      <label class="form-label">Categoría</label>
                      <select v-model="form.categoria" class="form-select">
                        <option v-for="cat in categorias" :key="cat" :value="cat">
                          {{ cat }}
                        </option>
                      </select>
                    </div>

                    <div class="col-12">
                      <label class="form-label">Resumen *</label>
                      <textarea
                        v-model.trim="form.resumen"
                        class="form-control"
                        rows="3"
                        maxlength="300"
                        required
                      ></textarea>
                    </div>

                    <div class="col-12">
                      <label class="form-label">Contenido *</label>
                      <textarea
                        v-model.trim="form.contenido"
                        class="form-control contenido-editor"
                        rows="12"
                        required
                        placeholder="Escribe la noticia. Cada salto de línea se mostrará como un párrafo."
                      ></textarea>
                    </div>

                    <div class="col-md-6">
                      <label class="form-label">Autor</label>
                      <input v-model.trim="form.autor" type="text" class="form-control" />
                    </div>

                    <div class="col-md-6 estado-switches">
                      <div class="form-check form-switch">
                        <input
                          v-model="form.publicada"
                          class="form-check-input"
                          type="checkbox"
                          id="publicada"
                        />
                        <label class="form-check-label" for="publicada">Publicar noticia</label>
                      </div>

                      <div class="form-check form-switch mt-2">
                        <input
                          v-model="form.destacada"
                          class="form-check-input"
                          type="checkbox"
                          id="destacada"
                        />
                        <label class="form-check-label" for="destacada">Marcar como destacada</label>
                      </div>
                    </div>
                  </div>
                </div>

                <div class="editor-panel mt-4">
                  <h3>Imágenes dentro del cuerpo</h3>
                  <p class="text-muted mb-3">
                    Puedes añadir varias imágenes y elegir dónde aparecerán dentro de la noticia.
                  </p>

                  <div class="row g-3 align-items-end">
                    <div class="col-md-4">
                      <label class="form-label">URL de imagen</label>
                      <input
                        v-model.trim="imagenCuerpoUrl"
                        type="url"
                        class="form-control"
                        placeholder="https://..."
                      />
                    </div>

                    <div class="col-md-4">
                      <label class="form-label">Subir desde el PC</label>
                      <input
                        type="file"
                        class="form-control"
                        accept="image/png,image/jpeg,image/jpg,image/webp"
                        @change="seleccionarImagenCuerpoArchivo"
                      />
                    </div>

                    <div class="col-md-4">
                      <label class="form-label">Dónde colocarla</label>
                      <select v-model="imagenCuerpoPosicion" class="form-select">
                        <option v-for="pos in posicionesImagen" :key="pos.value" :value="pos.value">
                          {{ pos.label }}
                        </option>
                      </select>
                    </div>

                    <div class="col-md-8">
                      <label class="form-label">Texto opcional bajo la imagen</label>
                      <input
                        v-model.trim="imagenCuerpoTitulo"
                        type="text"
                        class="form-control"
                        placeholder="Ejemplo: Jornada solidaria en el refugio"
                      />
                    </div>

                    <div class="col-md-4">
                      <button
                        type="button"
                        class="btn btn-outline-success w-100"
                        :disabled="subiendoCuerpo"
                        @click="agregarImagenCuerpo"
                      >
                        {{ subiendoCuerpo ? 'Subiendo...' : 'Añadir imagen al cuerpo' }}
                      </button>
                    </div>
                  </div>

                  <div v-if="imagenCuerpoPreview" class="preview-box mt-3">
                    <img :src="imagenCuerpoPreview" alt="Vista previa imagen cuerpo" />
                    <div>
                      <strong>Imagen seleccionada</strong>
                      <p class="mb-0">Al pulsar añadir se guardará en el cuerpo.</p>
                    </div>
                  </div>

                  <div v-if="form.imagenesCuerpo.length" class="body-images-list mt-4">
                    <div
                      v-for="(img, index) in form.imagenesCuerpo"
                      :key="img.url + index"
                      class="body-image-item"
                    >
                      <img :src="img.url" :alt="img.titulo || 'Imagen cuerpo noticia'" />

                      <div class="body-image-info">
                        <strong>{{ img.titulo || 'Imagen sin título' }}</strong>
                        <span>{{ etiquetaPosicion(img.posicion) }}</span>
                        <small>{{ img.url }}</small>
                      </div>

                      <div class="body-image-actions">
                        <button type="button" class="btn btn-sm btn-outline-secondary" @click="moverImagenCuerpo(index, -1)">
                          ↑
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-secondary" @click="moverImagenCuerpo(index, 1)">
                          ↓
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-primary" @click="usarComoCabecera(img)">
                          Usar cabecera
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-danger" @click="eliminarImagenCuerpo(index)">
                          Quitar
                        </button>
                      </div>
                    </div>
                  </div>

                  <div v-else class="empty-inline mt-3">
                    Todavía no has añadido imágenes al cuerpo de la noticia.
                  </div>
                </div>
              </div>

              <div class="col-lg-4">
                <div class="editor-panel sticky-editor">
                  <h3>Imagen de cabecera</h3>
                  <p class="text-muted">
                    Esta imagen se mostrará arriba del detalle y como miniatura principal.
                  </p>

                  <label class="form-label">URL de imagen</label>
                  <input
                    v-model.trim="form.imagen"
                    type="url"
                    class="form-control"
                    placeholder="https://..."
                  />

                  <label class="form-label mt-3">Subir desde el PC</label>
                  <input
                    type="file"
                    class="form-control"
                    accept="image/png,image/jpeg,image/jpg,image/webp"
                    @change="seleccionarImagenArchivo"
                  />

                  <div v-if="previewImagen || form.imagen" class="header-preview mt-3">
                    <img :src="previewImagen || form.imagen" alt="Vista previa cabecera" />
                    <button
                      type="button"
                      class="btn btn-sm btn-outline-danger mt-2"
                      @click="quitarImagenArchivo(); form.imagen = ''"
                    >
                      Quitar cabecera
                    </button>
                  </div>

                  <div class="composition-help mt-4">
                    <strong>Consejo de composición</strong>
                    <p>
                      Usa una cabecera horizontal y coloca imágenes del cuerpo para separar bloques largos de texto.
                    </p>
                  </div>
                </div>
              </div>
            </div>

            <div class="modal-actions">
              <button type="button" class="btn btn-outline-secondary" @click="cerrarModal">
                Cancelar
              </button>

              <button type="submit" class="btn btn-success" :disabled="guardando || subiendoCabecera">
                {{ guardando ? 'Guardando...' : 'Guardar noticia' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gestion-noticias-page {
  min-height: 100vh;
  background: #f6f8f7;
}

.admin-hero {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 28px;
  padding: 34px;
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.admin-hero span {
  font-weight: 900;
  opacity: 0.9;
}

.admin-hero h1 {
  font-weight: 950;
  margin: 6px 0;
}

.admin-hero p {
  margin: 0;
  max-width: 760px;
  opacity: 0.95;
}

.stat-card,
.toolbar-admin,
.empty-card,
.admin-news-card,
.editor-panel {
  background: white;
  border-radius: 22px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.stat-card {
  padding: 22px;
}

.stat-card span {
  display: block;
  color: #667085;
  font-weight: 800;
}

.stat-card strong {
  color: #198754;
  font-weight: 950;
  font-size: 2rem;
}

.toolbar-admin {
  padding: 18px;
  display: grid;
  grid-template-columns: 1fr 240px auto;
  gap: 12px;
}

.empty-card,
.empty-inline {
  padding: 24px;
  text-align: center;
  color: #667085;
  border: 1px dashed #cfd8d3;
  border-radius: 16px;
  background: #f8faf9;
}

.admin-news-card {
  display: grid;
  grid-template-columns: 190px 1fr;
  overflow: hidden;
  height: 100%;
}

.admin-news-img {
  background: #eaf7ef;
  min-height: 230px;
}

.admin-news-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.img-placeholder {
  height: 100%;
  display: grid;
  place-items: center;
  color: #198754;
  font-weight: 900;
}

.admin-news-body {
  padding: 22px;
}

.badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.admin-news-body h2 {
  font-weight: 950;
  color: #111827;
  font-size: 1.25rem;
}

.admin-news-body p,
.admin-news-body small {
  color: #667085;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
}

.modal-layer {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.58);
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.modal-card {
  width: min(920px, 100%);
  max-height: 92vh;
  overflow-y: auto;
  background: white;
  border-radius: 26px;
  padding: 26px;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.32);
}

.modal-card-wide {
  width: min(1180px, 100%);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
}

.modal-head h2 {
  color: #198754;
  font-weight: 950;
}

.modal-head p {
  color: #667085;
  margin: 0;
}

.editor-panel {
  padding: 22px;
}

.editor-panel h3 {
  color: #198754;
  font-weight: 950;
  margin-bottom: 12px;
}

.contenido-editor {
  min-height: 290px;
  line-height: 1.6;
}

.estado-switches {
  display: flex;
  flex-direction: column;
  justify-content: end;
}

.sticky-editor {
  position: sticky;
  top: 90px;
}

.header-preview,
.preview-box {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 14px;
}

.header-preview img {
  width: 100%;
  height: 210px;
  object-fit: cover;
  border-radius: 14px;
}

.preview-box {
  display: flex;
  gap: 16px;
  align-items: center;
}

.preview-box img {
  width: 160px;
  height: 100px;
  object-fit: cover;
  border-radius: 12px;
}

.body-images-list {
  display: grid;
  gap: 12px;
}

.body-image-item {
  display: grid;
  grid-template-columns: 120px 1fr auto;
  gap: 14px;
  align-items: center;
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 12px;
}

.body-image-item img {
  width: 120px;
  height: 82px;
  object-fit: cover;
  border-radius: 12px;
}

.body-image-info strong,
.body-image-info span,
.body-image-info small {
  display: block;
}

.body-image-info span {
  color: #198754;
  font-weight: 800;
}

.body-image-info small {
  color: #667085;
  word-break: break-all;
}

.body-image-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  justify-content: end;
}

.composition-help {
  background: #eaf7ef;
  border-left: 5px solid #198754;
  border-radius: 14px;
  padding: 14px;
  color: #1f5132;
}

.composition-help p {
  margin: 6px 0 0;
}

.modal-actions {
  display: flex;
  justify-content: end;
  gap: 10px;
  margin-top: 24px;
}

@media (max-width: 992px) {
  .admin-hero,
  .modal-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .toolbar-admin,
  .admin-news-card,
  .body-image-item {
    grid-template-columns: 1fr;
  }

  .admin-news-img {
    height: 220px;
  }

  .sticky-editor {
    position: static;
  }

  .body-image-actions {
    justify-content: flex-start;
  }
}
</style>
