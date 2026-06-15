<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { noticiaService } from '@/services/noticiaService'

const route = useRoute()

const noticia = ref(null)
const relacionadas = ref([])
const cargando = ref(false)
const error = ref('')

const idNoticia = computed(() => Number(route.params.id))

const obtenerMensajeError = (e, fallback = 'No se pudo cargar la noticia') => {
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
    return valor.map(normalizarImagen).filter((img) => img.url)
  }

  if (typeof valor === 'string') {
    try {
      return parseImagenesCuerpo(JSON.parse(valor))
    } catch {
      return valor
        .split(',')
        .map((url) => normalizarImagen({ url: url.trim() }))
        .filter((img) => img.url)
    }
  }

  return []
}

const normalizarImagen = (img) => {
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
    titulo: n.titulo || 'Sin título',
    resumen: n.resumen || n.descripcion || n.subtitulo || '',
    contenido: n.contenido || '',
    imagen: n.imagen || n.imagenUrl || n.urlImagen || '',
    imagenesCuerpo: parseImagenesCuerpo(n.imagenesCuerpo || n.imagenesContenido),
    fecha: n.fecha || n.fechaPublicacion || n.createdAt || '',
    autor: n.autor || n.nombreAutor || 'AdoptaUnCompañero',
    categoria: n.categoria || 'Actualidad',
    destacada: Boolean(n.destacada)
  }
}

const cargar = async () => {
  if (!idNoticia.value || Number.isNaN(idNoticia.value)) {
    error.value = 'ID de noticia no válido.'
    return
  }

  try {
    cargando.value = true
    error.value = ''
    noticia.value = null
    relacionadas.value = []

    const resp = await noticiaService.obtener(idNoticia.value)
    noticia.value = normalizarNoticia(resp.data)

    const rel = await noticiaService
      .listarPublicadas()
      .catch(() => ({ data: [] }))

    relacionadas.value = Array.isArray(rel.data)
      ? rel.data
          .map(normalizarNoticia)
          .filter((n) => Number(n.idNoticia) !== Number(idNoticia.value))
          .slice(0, 3)
      : []

    window.scrollTo({
      top: 0,
      behavior: 'smooth'
    })
  } catch (e) {
    error.value = obtenerMensajeError(e)
  } finally {
    cargando.value = false
  }
}

onMounted(cargar)

watch(
  () => route.params.id,
  () => {
    cargar()
  }
)

const imagenNoticia = computed(() => {
  return noticia.value?.imagen || 'https://images.unsplash.com/photo-1601758177266-bc599de87707?auto=format&fit=crop&w=1400&q=80'
})

const contenidoParrafos = computed(() => {
  const texto = noticia.value?.contenido || noticia.value?.resumen || ''

  return texto
    .split(/\n+/)
    .map((p) => p.trim())
    .filter(Boolean)
})

const imagenesPorPosicion = (posicion) => {
  return noticia.value?.imagenesCuerpo?.filter((img) => img.posicion === posicion) || []
}

const imagenesInicio = computed(() => imagenesPorPosicion('inicio'))
const imagenesDespuesResumen = computed(() => imagenesPorPosicion('despues_resumen'))
const imagenesDespuesPrimerParrafo = computed(() => imagenesPorPosicion('despues_primer_parrafo'))
const imagenesMedio = computed(() => imagenesPorPosicion('medio'))
const imagenesFinal = computed(() => imagenesPorPosicion('final'))
const imagenesGaleria = computed(() => imagenesPorPosicion('galeria'))

const indiceMedio = computed(() => {
  if (contenidoParrafos.value.length <= 2) return 1
  return Math.floor(contenidoParrafos.value.length / 2)
})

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

const imagenRelacionada = (rel) => {
  return (
    rel.imagen ||
    'https://images.unsplash.com/photo-1450778869180-41d0601e046e?auto=format&fit=crop&w=900&q=80'
  )
}
</script>

<template>
  <div class="detalle-page">
    <div v-if="cargando" class="container py-5">
      <div class="alert alert-info">
        Cargando noticia...
      </div>
    </div>

    <div v-else-if="error" class="container py-5">
      <div class="alert alert-danger">
        {{ error }}
      </div>

      <RouterLink to="/noticias" class="btn btn-success">
        Volver a noticias
      </RouterLink>
    </div>

    <template v-else-if="noticia">
      <section
        class="detail-hero"
        :style="{ backgroundImage: `linear-gradient(135deg, rgba(15, 23, 42, 0.78), rgba(25, 135, 84, 0.58)), url(${imagenNoticia})` }"
      >
        <div class="container">
          <RouterLink to="/noticias" class="back-link">
            ← Volver a noticias
          </RouterLink>

          <span class="tag">
            {{ noticia.categoria }}
          </span>

          <h1>
            {{ noticia.titulo }}
          </h1>

          <p>
            {{ noticia.resumen }}
          </p>

          <div class="hero-meta">
            <span>{{ formatearFecha(noticia.fecha) }}</span>
            <span>Por {{ noticia.autor }}</span>
          </div>
        </div>
      </section>

      <main class="container py-5">
        <div class="row g-4">
          <div class="col-lg-8">
            <article class="article-card">
              <div v-if="imagenesDespuesResumen.length" class="news-image-block image-block-highlight">
                <figure v-for="img in imagenesDespuesResumen" :key="img.url">
                  <img :src="img.url" :alt="img.titulo || noticia.titulo" />
                  <figcaption v-if="img.titulo">{{ img.titulo }}</figcaption>
                </figure>
              </div>

              <div v-if="imagenesInicio.length" class="news-image-block">
                <figure v-for="img in imagenesInicio" :key="img.url">
                  <img :src="img.url" :alt="img.titulo || noticia.titulo" />
                  <figcaption v-if="img.titulo">{{ img.titulo }}</figcaption>
                </figure>
              </div>

              <template
                v-for="(parrafo, index) in contenidoParrafos"
                :key="index"
              >
                <p>
                  {{ parrafo }}
                </p>

                <div
                  v-if="index === 0 && imagenesDespuesPrimerParrafo.length"
                  class="news-image-block"
                >
                  <figure v-for="img in imagenesDespuesPrimerParrafo" :key="img.url">
                    <img :src="img.url" :alt="img.titulo || noticia.titulo" />
                    <figcaption v-if="img.titulo">{{ img.titulo }}</figcaption>
                  </figure>
                </div>

                <div
                  v-if="index === indiceMedio && imagenesMedio.length"
                  class="news-image-block"
                >
                  <figure v-for="img in imagenesMedio" :key="img.url">
                    <img :src="img.url" :alt="img.titulo || noticia.titulo" />
                    <figcaption v-if="img.titulo">{{ img.titulo }}</figcaption>
                  </figure>
                </div>
              </template>

              <div v-if="imagenesFinal.length" class="news-image-block">
                <figure v-for="img in imagenesFinal" :key="img.url">
                  <img :src="img.url" :alt="img.titulo || noticia.titulo" />
                  <figcaption v-if="img.titulo">{{ img.titulo }}</figcaption>
                </figure>
              </div>

              <div v-if="imagenesGaleria.length" class="news-gallery-block">
                <h2>Galería de la noticia</h2>

                <div class="gallery-grid">
                  <figure v-for="img in imagenesGaleria" :key="img.url">
                    <img :src="img.url" :alt="img.titulo || noticia.titulo" />
                    <figcaption v-if="img.titulo">{{ img.titulo }}</figcaption>
                  </figure>
                </div>
              </div>

              <div v-if="contenidoParrafos.length === 0" class="alert alert-warning">
                Esta noticia todavía no tiene contenido desarrollado.
              </div>
            </article>
          </div>

          <div class="col-lg-4">
            <aside class="side-card">
              <h2>
                Resumen
              </h2>

              <p>
                {{ noticia.resumen || 'Sin resumen disponible.' }}
              </p>

              <div class="side-info">
                <span>Categoría</span>
                <strong>{{ noticia.categoria }}</strong>
              </div>

              <div class="side-info">
                <span>Fecha</span>
                <strong>{{ formatearFecha(noticia.fecha) }}</strong>
              </div>

              <div v-if="noticia.imagenesCuerpo.length" class="side-info">
                <span>Imágenes de apoyo</span>
                <strong>{{ noticia.imagenesCuerpo.length }}</strong>
              </div>

              <RouterLink to="/catalogo" class="btn btn-success w-100 mt-3">
                Ver animales en adopción
              </RouterLink>
            </aside>
          </div>
        </div>

        <section v-if="relacionadas.length" class="related-section mt-5">
          <div class="section-heading">
            <div>
              <span class="section-kicker">Más noticias</span>
              <h2>También puede interesarte</h2>
            </div>

            <RouterLink to="/noticias" class="btn btn-outline-success">
              Ver todas
            </RouterLink>
          </div>

          <div class="row g-4">
            <div
              v-for="rel in relacionadas"
              :key="rel.idNoticia"
              class="col-md-4"
            >
              <RouterLink :to="`/noticias/${rel.idNoticia}`" class="related-card">
                <div class="related-image-wrap">
                  <img :src="imagenRelacionada(rel)" :alt="rel.titulo" />

                  <span v-if="rel.destacada" class="related-floating">
                    Destacada
                  </span>
                </div>

                <div class="related-body">
                  <span class="related-category">
                    {{ rel.categoria }}
                  </span>

                  <strong>
                    {{ rel.titulo }}
                  </strong>

                  <p>
                    {{ rel.resumen || rel.contenido?.slice(0, 90) + '...' }}
                  </p>

                  <small>
                    {{ formatearFecha(rel.fecha) }}
                  </small>

                  <div class="related-button">
                    Leer noticia →
                  </div>
                </div>
              </RouterLink>
            </div>
          </div>
        </section>
      </main>
    </template>
  </div>
</template>

<style scoped>
.detalle-page {
  min-height: 100vh;
  background: #f6f8f7;
}

.detail-hero {
  color: white;
  min-height: 560px;
  display: flex;
  align-items: end;
  background-size: cover;
  background-position: center;
  padding: 80px 0;
}

.back-link {
  display: inline-block;
  color: white;
  text-decoration: none;
  font-weight: 900;
  margin-bottom: 20px;
}

.tag {
  display: inline-block;
  background: white;
  color: #198754;
  border-radius: 999px;
  padding: 8px 14px;
  font-weight: 900;
  margin-bottom: 18px;
}

.detail-hero h1 {
  max-width: 900px;
  font-size: clamp(2.1rem, 5vw, 4.4rem);
  font-weight: 950;
  line-height: 1;
}

.detail-hero p {
  max-width: 820px;
  font-size: 1.15rem;
  opacity: 0.96;
}

.hero-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  font-weight: 800;
  opacity: 0.92;
}

.article-card {
  background: white;
  border-radius: 28px;
  padding: 38px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);
  font-size: 1.08rem;
  line-height: 1.85;
  color: #344054;
}

.article-card p:first-child::first-letter {
  font-size: 3.2rem;
  float: left;
  line-height: 0.95;
  padding-right: 10px;
  color: #198754;
  font-weight: 950;
}

.news-image-block {
  margin: 26px 0;
  display: grid;
  gap: 18px;
}

.news-image-block figure,
.news-gallery-block figure {
  margin: 0;
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 22px;
  overflow: hidden;
}

.news-image-block img {
  width: 100%;
  max-height: 430px;
  object-fit: cover;
  display: block;
}

.news-image-block figcaption,
.news-gallery-block figcaption {
  padding: 10px 14px;
  color: #667085;
  font-size: 0.92rem;
  font-style: italic;
}

.image-block-highlight {
  margin-top: 0;
}

.news-gallery-block {
  margin-top: 34px;
}

.news-gallery-block h2 {
  color: #198754;
  font-weight: 950;
  margin-bottom: 16px;
}

.gallery-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}

.gallery-grid img {
  width: 100%;
  height: 220px;
  object-fit: cover;
  display: block;
}

.side-card {
  position: sticky;
  top: 90px;
  background: white;
  border-radius: 28px;
  padding: 26px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);
}

.side-card h2,
.section-heading h2 {
  font-weight: 950;
  color: #111827;
}

.side-card p {
  color: #667085;
}

.side-info {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 14px;
  margin-top: 12px;
}

.side-info span {
  display: block;
  color: #667085;
  font-size: 0.85rem;
  font-weight: 800;
}

.side-info strong {
  color: #198754;
}

.section-heading {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
  margin-bottom: 18px;
}

.section-kicker {
  color: #198754;
  font-weight: 950;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  font-size: 0.78rem;
}

.related-card {
  display: block;
  height: 100%;
  background: white;
  border-radius: 24px;
  overflow: hidden;
  text-decoration: none;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.related-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 20px 42px rgba(15, 23, 42, 0.12);
}

.related-image-wrap {
  position: relative;
  height: 170px;
  overflow: hidden;
}

.related-image-wrap img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.related-floating {
  position: absolute;
  top: 12px;
  left: 12px;
  background: #198754;
  color: white;
  border-radius: 999px;
  padding: 6px 10px;
  font-weight: 900;
  font-size: 0.75rem;
}

.related-body {
  padding: 18px;
}

.related-category {
  display: inline-block;
  color: #198754;
  background: #eaf7ef;
  border-radius: 999px;
  padding: 5px 10px;
  font-weight: 900;
  font-size: 0.75rem;
  margin-bottom: 10px;
}

.related-body strong {
  display: block;
  color: #111827;
  margin-bottom: 10px;
  font-size: 1.05rem;
}

.related-body p {
  color: #667085;
  margin-bottom: 10px;
  font-size: 0.95rem;
}

.related-body small {
  color: #667085;
}

.related-button {
  margin-top: 14px;
  color: #198754;
  font-weight: 950;
}

@media (max-width: 992px) {
  .side-card {
    position: static;
  }

  .detail-hero {
    min-height: 460px;
  }

  .section-heading {
    flex-direction: column;
    align-items: flex-start;
  }

  .gallery-grid {
    grid-template-columns: 1fr;
  }
}
</style>
