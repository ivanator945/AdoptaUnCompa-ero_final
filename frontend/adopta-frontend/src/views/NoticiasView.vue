<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { noticiaService } from '@/services/noticiaService'

const noticias = ref([])
const destacadas = ref([])
const cargando = ref(false)
const error = ref('')

const busqueda = ref('')
const filtro = ref('todas')

const obtenerMensajeError = (e, fallback = 'No se pudieron cargar las noticias') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const normalizarNoticia = (n) => {
  return {
    idNoticia: n.idNoticia || n.id_noticia || n.id,
    titulo: n.titulo || 'Sin título',
    resumen: n.resumen || n.descripcion || '',
    contenido: n.contenido || '',
    imagen: n.imagen || n.imagenUrl || n.urlImagen || '',
    fecha: n.fecha || n.fechaPublicacion || n.createdAt || '',
    autor: n.autor || n.nombreAutor || 'AdoptaUnCompañero',
    destacada: Boolean(n.destacada),
    publicada: n.publicada !== false,
    categoria: n.categoria || 'Actualidad'
  }
}

const cargarNoticias = async () => {
  try {
    cargando.value = true
    error.value = ''

    const [respNoticias, respDestacadas] = await Promise.all([
      noticiaService.listarPublicadas(),
      noticiaService.destacadas(4).catch(() => ({ data: [] }))
    ])

    noticias.value = Array.isArray(respNoticias.data)
      ? respNoticias.data.map(normalizarNoticia)
      : []

    destacadas.value = Array.isArray(respDestacadas.data)
      ? respDestacadas.data.map(normalizarNoticia)
      : []

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value = obtenerMensajeError(e)
  } finally {
    cargando.value = false
  }
}

onMounted(cargarNoticias)

const noticiaPrincipal = computed(() => {
  if (destacadas.value.length > 0) {
    return destacadas.value[0]
  }

  return noticias.value[0] || null
})

const noticiasSecundarias = computed(() => {
  const principalId = noticiaPrincipal.value?.idNoticia

  return noticias.value.filter((n) => n.idNoticia !== principalId)
})

const noticiasFiltradas = computed(() => {
  const texto = busqueda.value.trim().toLowerCase()

  return noticiasSecundarias.value.filter((n) => {
    const coincideTexto =
      !texto ||
      n.titulo.toLowerCase().includes(texto) ||
      n.resumen.toLowerCase().includes(texto) ||
      n.contenido.toLowerCase().includes(texto) ||
      n.categoria.toLowerCase().includes(texto)

    const coincideFiltro =
      filtro.value === 'todas' ||
      (filtro.value === 'destacadas' && n.destacada) ||
      n.categoria.toLowerCase() === filtro.value.toLowerCase()

    return coincideTexto && coincideFiltro
  })
})

const categorias = computed(() => {
  const set = new Set()

  noticias.value.forEach((n) => {
    if (n.categoria) {
      set.add(n.categoria)
    }
  })

  return Array.from(set)
})

const imagenNoticia = (n) => {
  return n?.imagen || 'https://images.unsplash.com/photo-1601758177266-bc599de87707?auto=format&fit=crop&w=1200&q=80'
}

const formatearFecha = (fecha) => {
  if (!fecha) {
    return 'Fecha no disponible'
  }

  try {
    return new Date(fecha).toLocaleDateString('es-ES', {
      day: '2-digit',
      month: 'long',
      year: 'numeric'
    })
  } catch {
    return 'Fecha no disponible'
  }
}
</script>

<template>
  <div class="noticias-page">
    <section class="hero-noticias">
      <div class="container">
        <div class="hero-content">
          <span class="hero-badge">
            Noticias y actualidad
          </span>

          <h1>
            Historias que inspiran adopciones
          </h1>

          <p>
            Descubre novedades del refugio, consejos de cuidado animal,
            campañas solidarias y casos de éxito de nuestros compañeros.
          </p>
        </div>
      </div>
    </section>

    <main class="container py-5">
      <div
        v-if="error"
        class="alert alert-danger shadow-sm"
      >
        {{ error }}
      </div>

      <div
        v-if="cargando"
        class="alert alert-info shadow-sm"
      >
        Cargando noticias...
      </div>

      <section
        v-if="noticiaPrincipal && !cargando"
        class="featured-card mb-5"
      >
        <div class="featured-img-wrap">
          <img
            :src="imagenNoticia(noticiaPrincipal)"
            :alt="noticiaPrincipal.titulo"
            class="featured-img"
          />
        </div>

        <div class="featured-content">
          <span class="tag">
            {{ noticiaPrincipal.categoria }}
          </span>

          <h2>
            {{ noticiaPrincipal.titulo }}
          </h2>

          <p>
            {{ noticiaPrincipal.resumen || noticiaPrincipal.contenido?.slice(0, 180) + '...' }}
          </p>

          <div class="meta">
            <span>{{ formatearFecha(noticiaPrincipal.fecha) }}</span>
            <span>Por {{ noticiaPrincipal.autor }}</span>
          </div>

          <RouterLink
            :to="`/noticias/${noticiaPrincipal.idNoticia}`"
            class="btn btn-success btn-lg"
          >
            Leer noticia completa
          </RouterLink>
        </div>
      </section>

      <section class="toolbar-card mb-4">
        <div>
          <h2>
            Todas las noticias
          </h2>

          <p>
            Filtra por categoría o busca una noticia concreta.
          </p>
        </div>

        <div class="toolbar-actions">
          <input
            v-model="busqueda"
            type="text"
            class="form-control"
            placeholder="Buscar noticias..."
          />

          <select
            v-model="filtro"
            class="form-select"
          >
            <option value="todas">
              Todas
            </option>

            <option value="destacadas">
              Destacadas
            </option>

            <option
              v-for="cat in categorias"
              :key="cat"
              :value="cat"
            >
              {{ cat }}
            </option>
          </select>
        </div>
      </section>

      <div
        v-if="!cargando && noticiasFiltradas.length === 0"
        class="empty-card"
      >
        <div class="empty-icon">
          🐾
        </div>

        <h3>
          No hay noticias disponibles
        </h3>

        <p>
          Prueba con otra búsqueda o vuelve más tarde.
        </p>
      </div>

      <div
        v-else
        class="row g-4"
      >
        <div
          v-for="noticia in noticiasFiltradas"
          :key="noticia.idNoticia"
          class="col-md-6 col-xl-4"
        >
          <article class="news-card">
            <div class="news-image-wrap">
              <img
                :src="imagenNoticia(noticia)"
                :alt="noticia.titulo"
                class="news-image"
              />

              <span
                v-if="noticia.destacada"
                class="floating-tag"
              >
                Destacada
              </span>
            </div>

            <div class="news-body">
              <span class="tag">
                {{ noticia.categoria }}
              </span>

              <h3>
                {{ noticia.titulo }}
              </h3>

              <p>
                {{ noticia.resumen || noticia.contenido?.slice(0, 130) + '...' }}
              </p>

              <div class="meta">
                <span>{{ formatearFecha(noticia.fecha) }}</span>
              </div>

              <RouterLink
                :to="`/noticias/${noticia.idNoticia}`"
                class="read-link"
              >
                Leer más →
              </RouterLink>
            </div>
          </article>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.noticias-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(25, 135, 84, 0.12), transparent 26%),
    #f6f8f7;
}

.hero-noticias {
  background:
    linear-gradient(135deg, rgba(25, 135, 84, 0.96), rgba(32, 201, 151, 0.88)),
    url('https://images.unsplash.com/photo-1450778869180-41d0601e046e?auto=format&fit=crop&w=1400&q=80');
  background-size: cover;
  background-position: center;
  color: white;
  padding: 90px 0;
}

.hero-content {
  max-width: 780px;
}

.hero-badge,
.tag {
  display: inline-block;
  font-weight: 900;
  border-radius: 999px;
  padding: 8px 14px;
}

.hero-badge {
  background: white;
  color: #198754;
  margin-bottom: 18px;
}

.hero-noticias h1 {
  font-size: clamp(2.2rem, 5vw, 4.2rem);
  font-weight: 950;
  line-height: 1;
  margin-bottom: 18px;
}

.hero-noticias p {
  font-size: 1.12rem;
  opacity: 0.96;
}

.featured-card {
  background: white;
  border-radius: 32px;
  overflow: hidden;
  box-shadow: 0 22px 60px rgba(15, 23, 42, 0.1);
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
}

.featured-img-wrap {
  min-height: 420px;
}

.featured-img,
.news-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.featured-content {
  padding: 42px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.tag {
  background: #eaf7ef;
  color: #198754;
  font-size: 0.8rem;
  margin-bottom: 12px;
}

.featured-content h2 {
  font-weight: 950;
  color: #111827;
  margin-bottom: 16px;
}

.featured-content p {
  color: #667085;
  font-size: 1.05rem;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: #667085;
  font-size: 0.9rem;
  margin: 18px 0;
}

.toolbar-card {
  background: white;
  border-radius: 24px;
  padding: 24px;
  box-shadow: 0 14px 35px rgba(15, 23, 42, 0.06);
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
}

.toolbar-card h2 {
  font-weight: 950;
  color: #111827;
  margin: 0 0 4px;
}

.toolbar-card p {
  margin: 0;
  color: #667085;
}

.toolbar-actions {
  display: flex;
  gap: 12px;
  min-width: min(520px, 100%);
}

.news-card {
  height: 100%;
  background: white;
  border-radius: 26px;
  overflow: hidden;
  box-shadow: 0 14px 36px rgba(15, 23, 42, 0.08);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.news-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 22px 46px rgba(15, 23, 42, 0.13);
}

.news-image-wrap {
  position: relative;
  height: 220px;
}

.floating-tag {
  position: absolute;
  top: 14px;
  left: 14px;
  background: #198754;
  color: white;
  border-radius: 999px;
  padding: 7px 12px;
  font-weight: 900;
  font-size: 0.78rem;
}

.news-body {
  padding: 24px;
}

.news-body h3 {
  font-weight: 950;
  color: #111827;
  font-size: 1.25rem;
}

.news-body p {
  color: #667085;
}

.read-link {
  color: #198754;
  font-weight: 900;
  text-decoration: none;
}

.empty-card {
  text-align: center;
  background: white;
  border-radius: 24px;
  padding: 44px 24px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.empty-icon {
  font-size: 2.5rem;
  margin-bottom: 12px;
}

@media (max-width: 992px) {
  .featured-card {
    grid-template-columns: 1fr;
  }

  .featured-img-wrap {
    min-height: 280px;
  }

  .toolbar-card {
    flex-direction: column;
    align-items: stretch;
  }

  .toolbar-actions {
    flex-direction: column;
  }
}
</style>
