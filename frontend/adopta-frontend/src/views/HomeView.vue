<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import TarjetaAnimal from '@/components/TarjetaAnimal.vue'
import { animalService } from '@/services/animalService'
import { noticiaService } from '@/services/noticiaService'
import { authStore } from '@/stores/auth'

const router = useRouter()

const animalesDestacados = ref([])
const noticiasDestacadas = ref([])
const cargando = ref(true)
const error = ref(null)

const beneficios = [
  {
    icono: 'bi bi-heart-pulse',
    titulo: 'Adopciones responsables',
    texto: 'Acompañamos cada proceso para encontrar la familia adecuada para cada animal.'
  },
  {
    icono: 'bi bi-shield-check',
    titulo: 'Animales cuidados',
    texto: 'Trabajamos con seguimiento, revisiones, atención veterinaria y bienestar diario.'
  },
  {
    icono: 'bi bi-people',
    titulo: 'Comunidad solidaria',
    texto: 'Donaciones, tienda solidaria y voluntariado ayudan a sostener el refugio.'
  }
]

const pasos = [
  {
    numero: '01',
    titulo: 'Explora el catálogo',
    texto: 'Filtra por especie, edad, tamaño o estado y encuentra animales compatibles contigo.'
  },
  {
    numero: '02',
    titulo: 'Consulta su ficha',
    texto: 'Revisa sus fotos, características, personalidad y estado de adopción.'
  },
  {
    numero: '03',
    titulo: 'Inicia la solicitud',
    texto: 'Envía tu solicitud y el equipo revisará el caso para una adopción segura.'
  },
  {
    numero: '04',
    titulo: 'Conoce a tu compañero',
    texto: 'Agenda la cita, resuelve dudas y prepárate para darle un hogar definitivo.'
  }
]

const normalizarUrlImagen = (valor, fallback = '/img/Portada.jpeg') => {
  if (!valor) return fallback

  const img = String(valor).trim()

  if (!img) return fallback

  if (
    img.startsWith('http://') ||
    img.startsWith('https://') ||
    img.startsWith('data:image')
  ) {
    return img
  }

  if (img.startsWith('/uploads/')) {
    return `http://localhost:8080${img}`
  }

  if (img.startsWith('uploads/')) {
    return `http://localhost:8080/${img}`
  }

  if (img.startsWith('/img/')) {
    return img
  }

  return `http://localhost:8080/uploads/${img}`
}

const urlImagenNoticia = (noticia) => {
  return normalizarUrlImagen(
    noticia?.imagen || noticia?.imagenUrl || noticia?.urlImagen,
    '/img/Portada.jpeg'
  )
}

const recortar = (texto, max = 150) => {
  if (!texto) return ''
  return texto.length > max ? texto.slice(0, max).trim() + '…' : texto
}

const obtenerResumenNoticia = (noticia) => {
  return (
    noticia?.resumen ||
    noticia?.subtitulo ||
    recortar(noticia?.contenido || '', 190) ||
    'Descubre las últimas novedades de nuestro refugio y de los animales que buscan familia.'
  )
}

const extraerAnimales = (data) => {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.content)) return data.content
  if (Array.isArray(data?.animales)) return data.animales
  return []
}

const extraerNoticias = (data) => {
  if (Array.isArray(data)) return data
  if (Array.isArray(data?.content)) return data.content
  if (Array.isArray(data?.noticias)) return data.noticias
  return []
}

const cargarInicio = async () => {
  try {
    cargando.value = true
    error.value = null

    const [respAnimales, respNoticias] = await Promise.all([
      animalService.listarPaginado(0, 4),
      noticiaService.listarDestacadas(5)
    ])

    animalesDestacados.value = extraerAnimales(respAnimales.data)
    noticiasDestacadas.value = extraerNoticias(respNoticias.data)
  } catch {
    error.value = 'No se pudieron cargar los datos de inicio.'
  } finally {
    cargando.value = false
  }
}

onMounted(cargarInicio)

const verFicha = (id) => router.push(`/animal/${id}`)
const verNoticia = (id) => router.push(`/noticias/${id}`)

const noticiaPrincipal = computed(() => noticiasDestacadas.value[0] || null)

const estadisticasInicio = computed(() => {
  const disponibles = animalesDestacados.value.filter((a) => a.estado === 'DISPONIBLE').length
  const reservados = animalesDestacados.value.filter((a) => a.estado === 'RESERVADO').length

  return [
    {
      valor: animalesDestacados.value.length,
      etiqueta: 'Animales destacados',
      icono: 'bi bi-stars'
    },
    {
      valor: disponibles,
      etiqueta: 'Disponibles ahora',
      icono: 'bi bi-check-circle'
    },
    {
      valor: reservados,
      etiqueta: 'En proceso',
      icono: 'bi bi-clock-history'
    },
    {
      valor: noticiasDestacadas.value.length,
      etiqueta: 'Noticias recientes',
      icono: 'bi bi-newspaper'
    }
  ]
})
</script>

<template>
  <main class="home-page">
    <section
      v-if="authStore.esEspecialista && authStore.esEspecialista()"
      class="container especialista-quick-panel mt-4"
    >
      <div>
        <span>Agenda profesional</span>
        <h2>Bienvenido/a a tu panel clínico</h2>
        <p>Gestiona tus citas, confirma horarios y revisa tu disponibilidad desde el panel de especialista.</p>
      </div>

      <button
        type="button"
        class="btn btn-light fw-bold"
        @click="router.push('/especialista-panel')"
      >
        Ir a mi agenda
      </button>
    </section>
    <section class="hero-home">
      <div class="hero-bg"></div>

      <div class="container hero-grid">
        <div class="hero-content">
          <span class="hero-kicker">
            Refugio · Adopción · Solidaridad
          </span>

          <h1>
            Encuentra un compañero y cambia una vida
          </h1>

          <p>
            En AdoptaUnCompañero conectamos animales que esperan una segunda oportunidad
            con familias responsables, informadas y comprometidas.
          </p>

          <div class="hero-actions">
            <RouterLink
              to="/catalogo"
              class="btn btn-light btn-lg fw-bold"
            >
              <i class="bi bi-search"></i>
              Ver animales
            </RouterLink>

            <RouterLink
              to="/donaciones"
              class="btn btn-outline-light btn-lg fw-bold"
            >
              <i class="bi bi-heart"></i>
              Ayudar ahora
            </RouterLink>

            <RouterLink
              to="/comunidad?soporte=1"
              class="btn btn-outline-light btn-lg fw-bold"
            >
              <i class="bi bi-headset"></i>
              Soporte
            </RouterLink>
          </div>
        </div>

        <aside class="hero-card">
          <div class="hero-card-badge">
            <i class="bi bi-house-heart-fill"></i>
            Adopción responsable
          </div>

          <h2>
            Antes de adoptar
          </h2>

          <p>
            Revisa su ficha, conoce su personalidad y completa una solicitud para que el equipo pueda ayudarte.
          </p>

          <RouterLink
            to="/catalogo"
            class="hero-card-link"
          >
            Empezar proceso →
          </RouterLink>
        </aside>
      </div>
    </section>

    <section class="container stats-section">
      <div class="stats-grid">
        <article
          v-for="stat in estadisticasInicio"
          :key="stat.etiqueta"
          class="stat-card"
        >
          <i :class="stat.icono"></i>
          <strong>{{ stat.valor }}</strong>
          <span>{{ stat.etiqueta }}</span>
        </article>
      </div>
    </section>

    <section class="container section-block">
      <div class="section-heading centered-heading">
        <span class="section-kicker">
          Por qué adoptar
        </span>

        <h2>
          Mucho más que llevar un animal a casa
        </h2>

        <p>
          Nuestro objetivo es que cada adopción sea segura, consciente y duradera.
        </p>
      </div>

      <div class="benefits-grid">
        <article
          v-for="beneficio in beneficios"
          :key="beneficio.titulo"
          class="benefit-card"
        >
          <div class="benefit-icon">
            <i :class="beneficio.icono"></i>
          </div>

          <h3>{{ beneficio.titulo }}</h3>
          <p>{{ beneficio.texto }}</p>
        </article>
      </div>
    </section>

    <section class="section-block section-muted">
      <div class="container">
        <div class="section-heading split-heading">
          <div>
            <span class="section-kicker">
              Compañeros destacados
            </span>

            <h2>
              Animales que buscan familia
            </h2>

            <p>
              Conoce algunos animales disponibles o en proceso. Entra en su ficha para ver más fotos y detalles.
            </p>
          </div>

          <RouterLink
            to="/catalogo"
            class="btn btn-outline-success fw-bold"
          >
            Ver catálogo completo
          </RouterLink>
        </div>

        <div
          v-if="cargando"
          class="loading-panel"
        >
          <div class="spinner-border text-success"></div>
          <p>Cargando animales destacados...</p>
        </div>

        <div
          v-else-if="error"
          class="alert alert-danger shadow-sm"
        >
          {{ error }}
        </div>

        <div
          v-else-if="animalesDestacados.length"
          class="grid-animales"
        >
          <TarjetaAnimal
            v-for="a in animalesDestacados"
            :key="a.idAnimal"
            :animal="a"
            @ver-ficha="verFicha"
          />
        </div>

        <div
          v-else
          class="empty-panel"
        >
          <i class="bi bi-paw"></i>
          <h3>No hay animales destacados ahora mismo</h3>
          <p>Vuelve más tarde o revisa el catálogo completo.</p>
        </div>
      </div>
    </section>

    <section class="container section-block">
      <div class="section-heading centered-heading">
        <span class="section-kicker">
          Cómo funciona
        </span>

        <h2>
          Un proceso claro para adoptar con confianza
        </h2>
      </div>

      <div class="steps-grid">
        <article
          v-for="paso in pasos"
          :key="paso.numero"
          class="step-card"
        >
          <span>{{ paso.numero }}</span>
          <h3>{{ paso.titulo }}</h3>
          <p>{{ paso.texto }}</p>
        </article>
      </div>
    </section>

    <section
      v-if="noticiasDestacadas.length > 0"
      class="section-block news-section"
    >
      <div class="container">
        <div class="section-heading split-heading">
          <div>
            <span class="section-kicker">
              Actualidad
            </span>

            <h2>
              Noticias y novedades del refugio
            </h2>

            <p>
              Historias, campañas, consejos y avances importantes de nuestra comunidad.
            </p>
          </div>

          <RouterLink
            to="/noticias"
            class="btn btn-outline-success fw-bold"
          >
            Ver todas
          </RouterLink>
        </div>

        <div class="news-layout">
          <article
            v-if="noticiaPrincipal"
            class="featured-news"
            @click="verNoticia(noticiaPrincipal.idNoticia || noticiaPrincipal.id)"
          >
            <img
              :src="urlImagenNoticia(noticiaPrincipal)"
              :alt="noticiaPrincipal.titulo"
            />

            <div class="featured-news-body">
              <span>{{ noticiaPrincipal.categoria || 'Actualidad' }}</span>
              <h3>{{ noticiaPrincipal.titulo }}</h3>
              <p>{{ obtenerResumenNoticia(noticiaPrincipal) }}</p>
              <button class="btn btn-light fw-bold">
                Leer noticia
              </button>
            </div>
          </article>

          <div class="small-news-list">
            <article
              v-for="n in noticiasDestacadas.slice(1, 5)"
              :key="n.idNoticia || n.id"
              class="small-news-card"
              @click="verNoticia(n.idNoticia || n.id)"
            >
              <img
                :src="urlImagenNoticia(n)"
                :alt="n.titulo"
              />

              <div>
                <span>{{ n.categoria || 'Actualidad' }}</span>
                <h4>{{ n.titulo }}</h4>
                <p>{{ obtenerResumenNoticia(n) }}</p>
              </div>
            </article>
          </div>
        </div>
      </div>
    </section>

    <section class="container section-block">
      <div class="cta-card">
        <div>
          <span class="section-kicker light-kicker">
            Forma parte del cambio
          </span>

          <h2>
            Cada ayuda suma: adopta, dona o comparte
          </h2>

          <p>
            Tu apoyo permite cubrir alimento, atención veterinaria, medicación, refugio y difusión para encontrar hogares.
          </p>
        </div>

        <div class="cta-actions">
          <RouterLink
            to="/donaciones"
            class="btn btn-light btn-lg fw-bold"
          >
            Donar
          </RouterLink>

          <RouterLink
            to="/tienda"
            class="btn btn-outline-light btn-lg fw-bold"
          >
            Tienda solidaria
          </RouterLink>

          <RouterLink
            to="/comunidad?soporte=1"
            class="btn btn-outline-light btn-lg fw-bold"
          >
            Soporte
          </RouterLink>
        </div>
      </div>
    </section>
  </main>
</template>

<style scoped>
.home-page {
  min-height: 100vh;
  background:
    radial-gradient(circle at top left, rgba(25, 135, 84, 0.12), transparent 28%),
    #f6f8f7;
}

.hero-home {
  position: relative;
  min-height: 650px;
  display: flex;
  align-items: center;
  overflow: hidden;
  color: white;
  background: #0f5132;
}

.hero-bg {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(135deg, rgba(15, 23, 42, 0.82), rgba(25, 135, 84, 0.76)),
    url('/img/Portada.jpeg');
  background-size: cover;
  background-position: center;
  transform: scale(1.02);
}

.hero-grid {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 42px;
  align-items: center;
  padding-top: 70px;
  padding-bottom: 70px;
}

.hero-content {
  max-width: 850px;
}

.hero-kicker,
.section-kicker {
  display: inline-block;
  color: #198754;
  background: #eaf7ef;
  border-radius: 999px;
  padding: 8px 14px;
  font-weight: 950;
  font-size: 0.78rem;
  text-transform: uppercase;
  letter-spacing: 0.055em;
  margin-bottom: 16px;
}

.hero-kicker {
  color: #14532d;
  background: rgba(255, 255, 255, 0.92);
}

.hero-content h1 {
  font-size: clamp(2.6rem, 6vw, 5.6rem);
  font-weight: 950;
  line-height: 0.95;
  margin-bottom: 22px;
  max-width: 900px;
}

.hero-content p {
  font-size: 1.2rem;
  line-height: 1.7;
  max-width: 720px;
  opacity: 0.96;
  margin-bottom: 0;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 30px;
}

.hero-card {
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.28);
  backdrop-filter: blur(12px);
  border-radius: 30px;
  padding: 28px;
  box-shadow: 0 22px 60px rgba(15, 23, 42, 0.26);
}

.hero-card-badge {
  width: fit-content;
  background: rgba(255, 255, 255, 0.92);
  color: #198754;
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 900;
  margin-bottom: 18px;
}

.hero-card h2 {
  font-weight: 950;
  margin-bottom: 12px;
}

.hero-card p {
  opacity: 0.94;
  line-height: 1.65;
}

.hero-card-link {
  color: white;
  font-weight: 950;
  text-decoration: none;
}

.stats-section {
  margin-top: -48px;
  position: relative;
  z-index: 3;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 24px;
  padding: 22px;
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);
}

.stat-card i {
  color: #198754;
  font-size: 1.35rem;
}

.stat-card strong {
  display: block;
  color: #111827;
  font-size: 2rem;
  font-weight: 950;
  margin-top: 8px;
}

.stat-card span {
  color: #667085;
  font-weight: 800;
}

.section-block {
  padding-top: 70px;
  padding-bottom: 70px;
}

.section-muted {
  background: #eef7f1;
}

.section-heading {
  margin-bottom: 30px;
}

.centered-heading {
  text-align: center;
  max-width: 820px;
  margin-left: auto;
  margin-right: auto;
}

.split-heading {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: end;
}

.section-heading h2 {
  color: #111827;
  font-weight: 950;
  font-size: clamp(1.9rem, 4vw, 3rem);
  margin-bottom: 10px;
}

.section-heading p {
  color: #667085;
  max-width: 720px;
  margin-bottom: 0;
  line-height: 1.65;
}

.benefits-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}

.benefit-card,
.step-card,
.empty-panel,
.loading-panel {
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 28px;
  box-shadow: 0 14px 35px rgba(15, 23, 42, 0.07);
}

.benefit-card {
  padding: 28px;
}

.benefit-icon {
  width: 58px;
  height: 58px;
  border-radius: 18px;
  display: grid;
  place-items: center;
  background: #eaf7ef;
  color: #198754;
  font-size: 1.55rem;
  margin-bottom: 18px;
}

.benefit-card h3,
.step-card h3 {
  color: #111827;
  font-weight: 950;
  margin-bottom: 10px;
}

.benefit-card p,
.step-card p {
  color: #667085;
  line-height: 1.65;
  margin-bottom: 0;
}

.grid-animales {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(255px, 1fr));
  gap: 24px;
}

.loading-panel,
.empty-panel {
  padding: 44px 24px;
  text-align: center;
  color: #667085;
}

.loading-panel p {
  margin-top: 12px;
  margin-bottom: 0;
}

.empty-panel i {
  color: #198754;
  font-size: 2.4rem;
}

.empty-panel h3 {
  margin-top: 12px;
  color: #111827;
  font-weight: 950;
}

.steps-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.step-card {
  padding: 24px;
}

.step-card span {
  display: inline-block;
  color: #198754;
  font-weight: 950;
  font-size: 1.1rem;
  margin-bottom: 14px;
}

.news-section {
  background: #f0f8f3;
}

.news-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(320px, 0.9fr);
  gap: 24px;
}

.featured-news {
  min-height: 460px;
  position: relative;
  overflow: hidden;
  border-radius: 32px;
  cursor: pointer;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.13);
}

.featured-news img,
.small-news-card img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.25s ease;
}

.featured-news:hover img,
.small-news-card:hover img {
  transform: scale(1.04);
}

.featured-news-body {
  position: absolute;
  inset: auto 0 0 0;
  color: white;
  padding: 34px;
  background: linear-gradient(to top, rgba(15, 23, 42, 0.92), rgba(15, 23, 42, 0.14));
}

.featured-news-body span,
.small-news-card span {
  display: inline-block;
  background: #eaf7ef;
  color: #198754;
  font-weight: 950;
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 0.72rem;
  margin-bottom: 10px;
}

.featured-news-body h3 {
  font-size: 2rem;
  font-weight: 950;
  margin-bottom: 10px;
}

.featured-news-body p {
  max-width: 780px;
  opacity: 0.95;
}

.small-news-list {
  display: grid;
  gap: 16px;
}

.small-news-card {
  display: grid;
  grid-template-columns: 145px 1fr;
  gap: 16px;
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 22px;
  padding: 12px;
  cursor: pointer;
  box-shadow: 0 12px 28px rgba(15, 23, 42, 0.07);
  overflow: hidden;
}

.small-news-card img {
  border-radius: 16px;
  min-height: 128px;
}

.small-news-card h4 {
  color: #111827;
  font-weight: 950;
  font-size: 1.02rem;
  margin-bottom: 6px;
}

.small-news-card p {
  color: #667085;
  font-size: 0.9rem;
  line-height: 1.5;
  margin-bottom: 0;
}

.cta-card {
  background:
    linear-gradient(135deg, rgba(25, 135, 84, 0.96), rgba(32, 201, 151, 0.92)),
    url('/img/perrera.jpg');
  background-size: cover;
  background-position: center;
  color: white;
  border-radius: 34px;
  padding: 42px;
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  box-shadow: 0 22px 60px rgba(25, 135, 84, 0.24);
}

.light-kicker {
  background: rgba(255, 255, 255, 0.92);
  color: #198754;
}

.cta-card h2 {
  font-weight: 950;
  font-size: clamp(1.9rem, 4vw, 3rem);
  margin-bottom: 10px;
}

.cta-card p {
  max-width: 700px;
  opacity: 0.95;
  margin-bottom: 0;
}

.cta-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: end;
}

@media (max-width: 1200px) {
  .hero-grid,
  .news-layout {
    grid-template-columns: 1fr;
  }

  .hero-card {
    max-width: 560px;
  }

  .stats-grid,
  .steps-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 992px) {
  .benefits-grid {
    grid-template-columns: 1fr;
  }

  .split-heading,
  .cta-card {
    flex-direction: column;
    align-items: flex-start;
  }

  .cta-actions {
    justify-content: flex-start;
  }
}

@media (max-width: 768px) {
  .hero-home {
    min-height: 600px;
  }

  .hero-grid {
    padding-top: 44px;
    padding-bottom: 52px;
  }

  .hero-content h1 {
    font-size: 2.65rem;
  }

  .hero-content p {
    font-size: 1rem;
  }

  .stats-section {
    margin-top: 20px;
  }

  .stats-grid,
  .steps-grid {
    grid-template-columns: 1fr;
  }

  .section-block {
    padding-top: 46px;
    padding-bottom: 46px;
  }

  .small-news-card {
    grid-template-columns: 1fr;
  }

  .small-news-card img {
    height: 190px;
  }

  .featured-news {
    min-height: 410px;
  }

  .featured-news-body {
    padding: 24px;
  }

  .featured-news-body h3 {
    font-size: 1.45rem;
  }

  .cta-card {
    padding: 28px;
  }
}
.especialista-quick-panel {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 28px;
  padding: 28px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.especialista-quick-panel span {
  font-weight: 900;
  opacity: 0.9;
}

.especialista-quick-panel h2 {
  font-weight: 950;
  margin: 6px 0;
}

.especialista-quick-panel p {
  margin: 0;
  opacity: 0.95;
}

@media (max-width: 768px) {
  .especialista-quick-panel {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
