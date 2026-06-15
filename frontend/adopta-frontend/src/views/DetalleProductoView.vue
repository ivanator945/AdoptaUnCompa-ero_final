<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import tiendaService from '@/services/tiendaService'
import { useCartStore } from '@/stores/cart'
import { getTokenSesion } from '@/services/api'
import { authStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const cart = useCartStore()

const producto = ref(null)
const comentarios = ref([])
const cantidad = ref(1)
const cargando = ref(true)
const procesando = ref(false)
const mensaje = ref('')
const error = ref('')
const comentarioError = ref('')
const comentarioTexto = ref('')
const enviandoComentario = ref(false)
const respuestaAdminTexto = ref({})
const respondiendoAdmin = ref({})
const miValoracion = ref(0)
const hoverValoracion = ref(0)
const imagenActiva = ref(0)
const palabrasObscenas = ['puta','puto','mierda','gilipollas','imbecil','imbécil','idiota','subnormal','cabron','cabrón','zorra','maricon','maricón','retrasado','retrasada','tonto','tonta']
const escaparRegex = (valor = '') => String(valor).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
const censurarObscenidades = (valor = '') => {
  let textoLimpio = String(valor || '')
  palabrasObscenas.forEach((palabra) => {
    const patron = new RegExp(`(^|[^\\p{L}\\p{N}])${escaparRegex(palabra)}(?=$|[^\\p{L}\\p{N}])`, 'giu')
    textoLimpio = textoLimpio.replace(patron, (match, prefijo = '') => `${prefijo}****`)
  })
  return textoLimpio
}

const autenticado = computed(() => Boolean(getTokenSesion()))
const esAdmin = computed(() => authStore.esAdmin && authStore.esAdmin())
const visitanteKey = sessionStorage.getItem('comunidad-visitante-key') || ''
const visitanteNombre = computed(() => sessionStorage.getItem('comunidad-visitante-alias') || sessionStorage.getItem('comunidad-alias') || '')
const visitanteAvatar = computed(() => {
  return (
    sessionStorage.getItem('comunidad-visitante-avatar') ||
    sessionStorage.getItem('comunidad-avatar') ||
    sessionStorage.getItem('comunidad-foto-perfil') ||
    '🐾'
  )
})

const total = computed(() => {
  if (!producto.value) return '0.00'
  return (Number(producto.value.precio || 0) * Number(cantidad.value || 1)).toFixed(2)
})

const mediaEstrellas = computed(() => Number(producto.value?.mediaEstrellas || 0))
const estrellasRedondeadas = computed(() => Math.round(mediaEstrellas.value))

const normalizarImagen = (valor) => {
  const texto = String(valor || '').trim()
  if (!texto) return ''
  if (texto.startsWith('http') || texto.startsWith('/uploads') || texto.startsWith('data:image')) return texto
  if (texto.startsWith('uploads/')) return `/${texto}`
  return texto.startsWith('/img') ? texto : `/img/productos/${texto}`
}

const imagenes = computed(() => {
  const lista = []
  const agregar = (valor) => {
    const img = normalizarImagen(valor)
    if (img && !lista.includes(img)) lista.push(img)
  }

  agregar(producto.value?.imagen)

  const raw = producto.value?.imagenes
  if (Array.isArray(raw)) {
    raw.forEach(agregar)
  } else if (typeof raw === 'string' && raw.trim()) {
    try {
      const parsed = JSON.parse(raw)
      if (Array.isArray(parsed)) parsed.forEach(agregar)
      else agregar(parsed)
    } catch {
      raw.split(/[,;\n]/).map((x) => x.trim()).filter(Boolean).forEach(agregar)
    }
  }

  return lista.length ? lista : ['/uploads/default-producto.jpg']
})

const imagenPrincipal = computed(() => imagenes.value[imagenActiva.value] || imagenes.value[0])

const especificacionesLista = computed(() => {
  const texto = String(producto.value?.especificaciones || '').trim()
  if (!texto) return []
  return texto.split(/\n|;/).map((x) => x.trim()).filter(Boolean)
})

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''
    const response = await tiendaService.obtenerProducto(route.params.id)
    producto.value = response.data
    comentarios.value = Array.isArray(response.data?.comentarios) ? response.data.comentarios : []
    miValoracion.value = Number(response.data?.miValoracion || 0)
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo cargar el producto.'
  } finally {
    cargando.value = false
  }
}

const agregarCarrito = () => {
  if (!autenticado.value) {
    router.push({ name: 'Login', query: { redirect: route.fullPath, mensaje: 'Debes iniciar sesión para comprar.' } })
    return
  }

  if (!producto.value || Number(producto.value.stock || 0) <= 0) {
    error.value = 'Producto sin stock disponible.'
    return
  }

  for (let i = 0; i < Number(cantidad.value || 1); i += 1) {
    cart.agregar(producto.value)
  }

  mensaje.value = 'Producto añadido al carrito.'
}

const comprar = async () => {
  if (!autenticado.value) {
    router.push({ name: 'Login', query: { redirect: route.fullPath, mensaje: 'Debes iniciar sesión para comprar.' } })
    return
  }

  procesando.value = true
  error.value = ''
  mensaje.value = ''

  try {
    await tiendaService.crearPedido([
      {
        idProducto: producto.value.idProducto,
        cantidad: Number(cantidad.value || 1)
      }
    ])

    mensaje.value = 'Pedido realizado correctamente ❤️'
    await cargar()
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo crear el pedido.'
  } finally {
    procesando.value = false
  }
}

const autorComentario = () => {
  if (autenticado.value) {
    return {
      nombre: authStore.state.nombre || 'Cliente',
      avatar: authStore.state.fotoPerfil || '🐾'
    }
  }

  return {
    nombre: visitanteNombre.value,
    avatar: visitanteAvatar.value
  }
}

const publicarComentario = async () => {
  comentarioError.value = ''
  const texto = comentarioTexto.value.trim()
  if (!texto) {
    comentarioError.value = 'Escribe un comentario.'
    return
  }

  const autor = autorComentario()
  if (!autenticado.value && !autor.nombre) {
    comentarioError.value = 'Para comentar como visitante, primero fija tu nombre en Comunidad.'
    return
  }

  try {
    enviandoComentario.value = true
    error.value = ''
    comentarioError.value = ''
    await tiendaService.comentarProducto(producto.value.idProducto, {
      comentario: texto,
      nombre: autor.nombre,
      avatar: autor.avatar,
      visitanteKey
    })
    comentarioTexto.value = ''
    mensaje.value = 'Comentario publicado.'
    const res = await tiendaService.comentariosProducto(producto.value.idProducto)
    comentarios.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    comentarioError.value = e?.response?.data?.mensaje || 'No se pudo publicar el comentario.'
  } finally {
    enviandoComentario.value = false
  }
}

const reaccionar = async (comentario, reaccion) => {
  try {
    await tiendaService.reaccionarComentario(comentario.idComentario, reaccion, visitanteKey)
    const res = await tiendaService.comentariosProducto(producto.value.idProducto)
    comentarios.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo guardar la reacción.'
  }
}

const responderComentarioDesdeProducto = async (comentario) => {
  const texto = String(respuestaAdminTexto.value[comentario.idComentario] || '').trim()
  if (!texto) {
    error.value = 'Escribe una respuesta para el cliente.'
    return
  }
  try {
    respondiendoAdmin.value[comentario.idComentario] = true
    await tiendaService.responderComentarioAdmin(comentario.idComentario, texto)
    respuestaAdminTexto.value[comentario.idComentario] = ''
    mensaje.value = comentario.respuestaAdmin ? 'Respuesta actualizada.' : 'Respuesta publicada.'
    const res = await tiendaService.comentariosProducto(producto.value.idProducto)
    comentarios.value = Array.isArray(res.data) ? res.data : []
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo responder el comentario.'
  } finally {
    respondiendoAdmin.value[comentario.idComentario] = false
  }
}

const prepararEdicionRespuesta = (comentario) => {
  respuestaAdminTexto.value[comentario.idComentario] = comentario.respuestaAdmin || ''
}

const valorar = async (estrellas) => {
  if (!autenticado.value) {
    router.push({ name: 'Login', query: { redirect: route.fullPath, mensaje: 'Inicia sesión para valorar productos.' } })
    return
  }

  try {
    await tiendaService.valorarProducto(producto.value.idProducto, estrellas)
    miValoracion.value = estrellas
    mensaje.value = 'Valoración guardada.'
    await cargar()
  } catch (e) {
    error.value = e?.response?.data?.mensaje || 'No se pudo guardar la valoración.'
  }
}

const avatarEsImagen = (avatar) => {
  const a = String(avatar || '')
  return a.startsWith('http') || a.startsWith('/uploads') || a.startsWith('data:image')
}

const urlAvatar = (avatar) => {
  const a = String(avatar || '')
  if (a.startsWith('/uploads')) return `http://localhost:8080${a}`
  return a
}

onMounted(cargar)
</script>

<template>
  <div class="detalle-producto-page">
    <div v-if="cargando" class="container py-5 text-center">
      <div class="spinner-border text-success"></div>
      <p class="mt-2">Cargando producto...</p>
    </div>

    <div v-else-if="error && !producto" class="container py-5">
      <div class="alert alert-danger">{{ error }}</div>
    </div>

    <div class="container py-5" v-else-if="producto">
      <div v-if="mensaje" class="alert alert-success shadow-sm">{{ mensaje }}</div>
      <div v-if="error" class="alert alert-danger shadow-sm">{{ error }}</div>

      <div class="row g-5 align-items-start">
        <div class="col-lg-6">
          <div class="media-card">
            <img :src="imagenPrincipal" class="img-fluid rounded-4" :alt="producto.nombre" />
          </div>

          <div v-if="imagenes.length > 1" class="thumbs-row">
            <button
              v-for="(img, index) in imagenes"
              :key="img"
              type="button"
              :class="{ active: imagenActiva === index }"
              @click="imagenActiva = index"
            >
              <img :src="img" alt="Miniatura producto" />
            </button>
          </div>
        </div>

        <div class="col-lg-6">
          <span class="badge bg-success-subtle text-success mb-3">Tienda solidaria</span>

          <h1 class="fw-bold mb-3">{{ producto.nombre }}</h1>

          <div class="rating-resumen mb-3">
            <span class="stars-readonly">
              <span v-for="n in 5" :key="n">{{ n <= estrellasRedondeadas ? '★' : '☆' }}</span>
            </span>
            <strong>{{ mediaEstrellas.toFixed(1) }}</strong>
            <span>({{ producto.totalValoraciones || 0 }} valoraciones)</span>
          </div>

          <p class="lead text-muted mb-4">{{ producto.descripcion }}</p>

          <section v-if="especificacionesLista.length" class="specs-card mb-4">
            <h2>Especificaciones</h2>
            <ul>
              <li v-for="spec in especificacionesLista" :key="spec">{{ spec }}</li>
            </ul>
          </section>

          <div class="fs-1 fw-bold text-success mb-4">{{ Number(producto.precio).toFixed(2) }}€</div>

          <div class="mb-4 cantidad-row">
            <label class="form-label fw-bold">Cantidad</label>
            <input v-model.number="cantidad" type="number" min="1" class="form-control" />
            <div class="fs-5">Total: <strong>{{ total }}€</strong></div>
          </div>

          <div class="d-flex flex-wrap gap-2">
            <button class="btn btn-outline-success btn-lg px-4" @click="agregarCarrito">
              Añadir al carrito
            </button>
            <button class="btn btn-success btn-lg px-5" @click="comprar" :disabled="procesando">
              {{ procesando ? 'Procesando...' : 'Comprar ahora' }}
            </button>
          </div>

          <section class="valorar-card mt-4">
            <h2>Califica este producto</h2>
            <p v-if="!autenticado" class="text-muted mb-2">Necesitas iniciar sesión como cliente para valorar con estrellas.</p>
            <div class="stars-input" @mouseleave="hoverValoracion = 0">
              <button
                v-for="n in 5"
                :key="n"
                type="button"
                :disabled="!autenticado"
                @mouseenter="hoverValoracion = n"
                @click="valorar(n)"
              >
                {{ n <= (hoverValoracion || miValoracion) ? '★' : '☆' }}
              </button>
            </div>
            <small v-if="miValoracion">Tu valoración: {{ miValoracion }} estrella{{ miValoracion === 1 ? '' : 's' }}.</small>
          </section>
        </div>
      </div>

      <section class="comentarios-card mt-5">
        <div class="section-head">
          <div>
            <span>Opiniones de clientes</span>
            <h2>Comentarios y reacciones</h2>
          </div>
        </div>

        <div v-if="comentarioError" class="alert alert-warning comentario-alert">
          {{ comentarioError }}
          <RouterLink v-if="!autenticado" :to="{ name: 'Comunidad', hash: '#nombre-visitante' }" class="alert-link ms-1">
            Fijar mi nombre en Comunidad
          </RouterLink>
        </div>

        <div class="nuevo-comentario">
          <textarea
            v-model.trim="comentarioTexto"
            class="form-control"
            rows="3"
            maxlength="1200"
            placeholder="Escribe tu comentario sobre el producto..."
          ></textarea>
          <div class="d-flex justify-content-between align-items-center mt-2 gap-2 flex-wrap">
            <small class="text-muted">
              Se publicará como {{ autenticado ? (authStore.state.nombre || 'Cliente') : (visitanteNombre || 'visitante') }}.
            </small>
            <button class="btn btn-success" :disabled="enviandoComentario" @click="publicarComentario">
              {{ enviandoComentario ? 'Publicando...' : 'Publicar comentario' }}
            </button>
          </div>
        </div>

        <div v-if="comentarios.length === 0" class="empty-comments">
          Todavía no hay comentarios. Sé la primera persona en opinar.
        </div>

        <article v-for="c in comentarios" :key="c.idComentario" class="comentario-item">
          <div class="comment-avatar">
            <img v-if="avatarEsImagen(c.autorAvatar)" :src="urlAvatar(c.autorAvatar)" alt="Avatar" />
            <span v-else>{{ c.autorAvatar || '🐾' }}</span>
          </div>
          <div class="comment-body">
            <div class="comment-head">
              <strong>{{ c.autorNombre }}</strong>
              <small>{{ new Date(c.fecha).toLocaleString('es-ES') }}</small>
            </div>
            <p>{{ c.comentario }}</p>
            <div v-if="c.respuestaAdmin" class="admin-reply-box">
              <strong>Respuesta de Patitas:</strong>
              <p>{{ c.respuestaAdmin }}</p>
              <div class="reply-meta">
                <small v-if="c.fechaRespuestaAdmin">{{ new Date(c.fechaRespuestaAdmin).toLocaleString('es-ES') }}</small>
                <small class="edited-badge">Editado por administración</small>
              </div>
            </div>
            <div v-if="esAdmin" class="admin-inline-answer">
              <textarea
                v-model="respuestaAdminTexto[c.idComentario]"
                class="form-control"
                rows="2"
                maxlength="1200"
                :placeholder="c.respuestaAdmin ? 'Editar o ampliar la respuesta visible al cliente...' : 'Responder al cliente como Patitas...'"
              ></textarea>
              <div class="d-flex gap-2 justify-content-end flex-wrap mt-2">
                <button v-if="c.respuestaAdmin" type="button" class="btn btn-sm btn-outline-primary" @click="prepararEdicionRespuesta(c)">Editar respuesta</button>
                <button type="button" class="btn btn-sm btn-success" :disabled="respondiendoAdmin[c.idComentario]" @click="responderComentarioDesdeProducto(c)">
                  {{ c.respuestaAdmin ? 'Guardar respuesta' : 'Responder' }}
                </button>
              </div>
            </div>
            <div class="comment-reactions">
              <button type="button" @click="reaccionar(c, '👍')">👍 {{ c.likes || 0 }}</button>
              <button type="button" @click="reaccionar(c, '❤️')">❤️ {{ c.corazones || 0 }}</button>
              <button type="button" @click="reaccionar(c, '😂')">😂 {{ c.risas || 0 }}</button>
            </div>
          </div>
        </article>
      </section>
    </div>
  </div>
</template>

<style scoped>
.detalle-producto-page{background:linear-gradient(135deg,#f7fbf8,#eef8f1);min-height:100vh}.media-card{background:white;border-radius:28px;padding:14px;box-shadow:0 18px 45px rgba(15,23,42,.12)}.media-card img{width:100%;max-height:520px;object-fit:cover}.thumbs-row{display:flex;gap:10px;margin-top:14px;overflow-x:auto}.thumbs-row button{width:86px;height:72px;border:2px solid transparent;border-radius:16px;overflow:hidden;padding:0;background:white}.thumbs-row button.active{border-color:#198754}.thumbs-row img{width:100%;height:100%;object-fit:cover}.rating-resumen{display:flex;align-items:center;gap:10px}.stars-readonly{color:#f59e0b;font-size:1.35rem;letter-spacing:.05em}.specs-card,.valorar-card,.comentarios-card{background:white;border-radius:24px;padding:22px;box-shadow:0 14px 35px rgba(15,23,42,.08)}.specs-card h2,.valorar-card h2,.section-head h2{font-weight:950;font-size:1.35rem;margin:0 0 12px}.specs-card li{margin-bottom:8px;color:#374151}.cantidad-row{display:grid;grid-template-columns:120px 120px 1fr;gap:12px;align-items:center}.stars-input button{border:0;background:transparent;color:#f59e0b;font-size:2rem;line-height:1;padding:0 3px}.stars-input button:disabled{opacity:.45}.section-head span{color:#198754;text-transform:uppercase;font-weight:950;font-size:.78rem;letter-spacing:.06em}.comentario-alert{border-radius:16px;font-weight:850}.nuevo-comentario{background:#f8faf9;border:1px solid #dcefe3;border-radius:18px;padding:16px;margin:18px 0}.empty-comments{padding:24px;text-align:center;color:#6b7280}.comentario-item{display:flex;gap:14px;padding:18px 0;border-top:1px solid #e5e7eb}.comment-avatar{width:48px;height:48px;border-radius:50%;background:#dcfce7;display:grid;place-items:center;overflow:hidden;font-size:1.45rem;flex:0 0 auto}.comment-avatar img{width:100%;height:100%;object-fit:cover}.comment-body{flex:1}.comment-head{display:flex;justify-content:space-between;gap:12px;align-items:center}.comment-head strong{font-weight:950;color:#111827}.comment-head small{color:#6b7280}.comment-body p{margin:8px 0 10px;color:#374151}.admin-reply-box{background:#f0fdf4;border:1px solid #bbf7d0;border-radius:16px;padding:12px;margin:10px 0}.admin-reply-box strong{display:block;color:#166534;font-weight:950;margin-bottom:4px}.admin-reply-box p{margin:0 0 4px;color:#14532d}.admin-reply-box small{color:#64748b;font-weight:800}.reply-meta{display:flex;gap:8px;align-items:center;flex-wrap:wrap}.edited-badge{background:#e0f2fe;color:#075985;border:1px solid #bae6fd;border-radius:999px;padding:2px 8px;font-weight:900}.admin-inline-answer{background:#f8fafc;border:1px dashed #b6d7c5;border-radius:16px;padding:12px;margin:10px 0}.admin-inline-answer textarea{resize:vertical}.comment-reactions{display:flex;gap:8px;flex-wrap:wrap}.comment-reactions button{border:1px solid #d7eadf;background:white;border-radius:999px;padding:6px 10px;font-weight:850}.comment-reactions button:hover{background:#dcfce7}@media(max-width:768px){.cantidad-row{grid-template-columns:1fr}.comment-head{align-items:flex-start;flex-direction:column}.comentario-item{align-items:flex-start}}
</style>
