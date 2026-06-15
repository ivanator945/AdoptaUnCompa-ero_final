<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import tiendaService from '@/services/tiendaService'
import { useCartStore } from '@/stores/cart'
import { getTokenSesion } from '@/services/api'

const router = useRouter()
const route = useRoute()
const cart = useCartStore()

const productos = ref([])
const cargando = ref(true)
const error = ref('')
const busqueda = ref('')
const procesando = ref(false)
const carruselActivo = ref({})

const estaLogeado = computed(() => Boolean(getTokenSesion()))

const imagenPorDefecto = '/uploads/default-producto.jpg'

const normalizarImagen = (valor) => {
  if (!valor) return ''

  const texto = String(valor).trim()

  if (!texto) return ''

  if (
    texto.startsWith('http://') ||
    texto.startsWith('https://') ||
    texto.startsWith('/uploads/') ||
    texto.startsWith('data:image')
  ) {
    return texto
  }

  if (texto.startsWith('uploads/')) {
    return `/${texto}`
  }

  return texto
}

const obtenerImagenesProducto = (producto) => {
  const imagenes = []

  const agregar = (valor) => {
    const img = normalizarImagen(valor)

    if (img && !imagenes.includes(img)) {
      imagenes.push(img)
    }
  }

  agregar(producto?.imagen)

  const raw = producto?.imagenes

  if (Array.isArray(raw)) {
    raw.forEach(agregar)
  } else if (typeof raw === 'string' && raw.trim()) {
    const texto = raw.trim()

    try {
      const parsed = JSON.parse(texto)

      if (Array.isArray(parsed)) {
        parsed.forEach(agregar)
      } else {
        agregar(parsed)
      }
    } catch {
      texto
        .split(/[,;\n]/)
        .map((x) => x.trim())
        .filter(Boolean)
        .forEach(agregar)
    }
  }

  if (imagenes.length === 0) {
    imagenes.push(imagenPorDefecto)
  }

  return imagenes
}

const indiceCarrusel = (producto) => {
  const id = producto?.idProducto || producto?.id || producto?.nombre
  const imagenes = obtenerImagenesProducto(producto)
  const actual = Number(carruselActivo.value[id] || 0)

  if (actual < 0 || actual >= imagenes.length) {
    carruselActivo.value[id] = 0
    return 0
  }

  return actual
}

const imagenActualProducto = (producto) => {
  const imagenes = obtenerImagenesProducto(producto)
  return imagenes[indiceCarrusel(producto)] || imagenPorDefecto
}

const cambiarImagen = (producto, direccion) => {
  const id = producto?.idProducto || producto?.id || producto?.nombre
  const imagenes = obtenerImagenesProducto(producto)

  if (imagenes.length <= 1) return

  const actual = indiceCarrusel(producto)
  const siguiente = (actual + direccion + imagenes.length) % imagenes.length

  carruselActivo.value = {
    ...carruselActivo.value,
    [id]: siguiente
  }
}

const irAImagen = (producto, index) => {
  const id = producto?.idProducto || producto?.id || producto?.nombre

  carruselActivo.value = {
    ...carruselActivo.value,
    [id]: index
  }
}

const guardarCarritoAntesDeLogin = () => {
  try {
    sessionStorage.setItem('carrito-pendiente-tienda', JSON.stringify(cart.state.items || []))
    sessionStorage.setItem('postLoginIntent', 'continuar-pedido')
  } catch {
    // No rompemos el flujo si el navegador bloquea storage
  }
}

const pedirLogin = (mensaje = 'Debes iniciar sesión para continuar.') => {
  guardarCarritoAntesDeLogin()

  router.push({
    name: 'Login',
    query: {
      redirect: route.fullPath || '/tienda',
      mensaje
    }
  })
}

const cargarProductos = async () => {
  try {
    cargando.value = true
    error.value = ''

    const response = await tiendaService.productos()
    productos.value = Array.isArray(response.data) ? response.data : []
  } catch {
    // Log desactivado para no mostrar datos internos en consola
    error.value = 'No se pudieron cargar los productos.'
  } finally {
    cargando.value = false
  }
}

const productosFiltrados = computed(() => {
  const q = busqueda.value.toLowerCase().trim()

  if (!q) return productos.value

  return productos.value.filter((p) =>
    String(p.nombre || '').toLowerCase().includes(q) ||
    String(p.descripcion || '').toLowerCase().includes(q)
  )
})

const agregarCarrito = (producto) => {
  if (!estaLogeado.value) {
    pedirLogin('Debes iniciar sesión para añadir productos al carrito.')
    return
  }

  if (Number(producto.stock) <= 0) {
    alert('Producto sin stock disponible')
    return
  }

  cart.agregar(producto)
}

const confirmarPedido = async () => {
  if (cart.state.items.length === 0) {
    alert('Tu carrito está vacío')
    return
  }

  if (!estaLogeado.value) {
    pedirLogin('Debes iniciar sesión para confirmar la compra.')
    return
  }

  if (!confirm('¿Confirmar pedido solidario?')) {
    return
  }

  try {
    procesando.value = true

    const items = cart.state.items.map((i) => ({
      idProducto: Number(i.idProducto || i.id),
      cantidad: Number(i.cantidad || 1)
    }))

    const response = await tiendaService.crearPedido(items)

    alert(response.data?.mensaje || 'Pedido creado correctamente')

    cart.vaciar()
    sessionStorage.removeItem('carrito-pendiente-tienda')
    sessionStorage.removeItem('postLoginIntent')

    await cargarProductos()

    router.push('/mis-pedidos')
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    if (e?.response?.status === 401) {
      pedirLogin('Tu sesión ha expirado. Inicia sesión para confirmar la compra.')
      return
    }

    alert(e.response?.data?.mensaje || 'No se pudo crear el pedido')
  } finally {
    procesando.value = false
  }
}

onMounted(() => {
  cargarProductos()

  try {
    if (estaLogeado.value && sessionStorage.getItem('postLoginIntent') === 'continuar-pedido') {
      sessionStorage.removeItem('postLoginIntent')
    }
  } catch {
    // No hacemos nada
  }
})
</script>

<template>
  <div class="container py-5">

    <div class="hero-tienda mb-4">
      <div>
        <h1 class="fw-bold mb-2">
          Tienda Solidaria
        </h1>

        <p class="mb-0">
          Compra productos solidarios y ayuda al refugio. Cada pedido descuenta stock y queda guardado en tu historial.
        </p>
      </div>
    </div>

    <div
      v-if="!estaLogeado"
      class="alert alert-warning shadow-sm"
    >
      Puedes ver la tienda, pero para añadir productos o confirmar una compra debes iniciar sesión.
    </div>

    <div class="row g-4">

      <div class="col-lg-8">

        <div class="d-flex gap-2 mb-4">
          <input
            v-model="busqueda"
            class="form-control form-control-lg"
            placeholder="Buscar producto solidario..."
          />

          <button
            class="btn btn-outline-success"
            @click="cargarProductos"
          >
            Actualizar
          </button>
        </div>

        <div v-if="cargando" class="text-center my-5">
          <div class="spinner-border text-success"></div>
          <p class="mt-2">Cargando productos...</p>
        </div>

        <div v-else-if="error" class="alert alert-danger">
          {{ error }}
        </div>

        <div v-else class="row g-4">
          <div
            v-for="p in productosFiltrados"
            :key="p.idProducto"
            class="col-md-6"
          >
            <div class="card producto-card h-100 shadow-sm border-0">

              <div class="producto-carousel">
                <img
                  :src="imagenActualProducto(p)"
                  class="producto-img"
                  :alt="p.nombre"
                />

                <span
                  class="badge stock-badge"
                  :class="Number(p.stock) > 0 ? 'bg-success' : 'bg-danger'"
                >
                  Stock: {{ p.stock }}
                </span>

                <template v-if="obtenerImagenesProducto(p).length > 1">
                  <button
                    type="button"
                    class="carousel-btn carousel-btn-prev"
                    aria-label="Imagen anterior"
                    @click.stop="cambiarImagen(p, -1)"
                  >
                    ‹
                  </button>

                  <button
                    type="button"
                    class="carousel-btn carousel-btn-next"
                    aria-label="Imagen siguiente"
                    @click.stop="cambiarImagen(p, 1)"
                  >
                    ›
                  </button>

                  <div class="carousel-counter">
                    {{ indiceCarrusel(p) + 1 }}/{{ obtenerImagenesProducto(p).length }}
                  </div>

                  <div class="carousel-dots">
                    <button
                      v-for="(_, index) in obtenerImagenesProducto(p)"
                      :key="index"
                      type="button"
                      class="carousel-dot"
                      :class="{ active: indiceCarrusel(p) === index }"
                      :aria-label="`Ver imagen ${index + 1}`"
                      @click.stop="irAImagen(p, index)"
                    ></button>
                  </div>
                </template>
              </div>

              <div class="card-body d-flex flex-column">

                <div class="d-flex justify-content-between align-items-start mb-2">
                  <h5 class="fw-bold">
                    {{ p.nombre }}
                  </h5>
                </div>

                <p class="text-muted flex-grow-1">
                  {{ p.descripcion }}
                </p>

                <div class="d-flex justify-content-between align-items-center mt-3">
                  <strong class="fs-4 text-success">
                    {{ Number(p.precio).toFixed(2) }} €
                  </strong>

                  <div class="d-flex gap-2">
                    <button
                      class="btn btn-outline-success"
                      @click="router.push(`/producto/${p.idProducto || p.id}`)"
                    >
                      Ver detalle
                    </button>

                    <button
                      class="btn btn-success"
                      :disabled="Number(p.stock) <= 0"
                      @click="agregarCarrito(p)"
                    >
                      {{ estaLogeado ? 'Añadir' : 'Iniciar sesión' }}
                    </button>
                  </div>
                </div>

              </div>

            </div>
          </div>
        </div>

      </div>

      <div class="col-lg-4">
        <div class="card carrito-card shadow-sm border-0">
          <div class="card-body">

            <h4 class="fw-bold mb-3">
              Mi carrito
            </h4>

            <div
              v-if="cart.state.items.length === 0"
              class="text-muted"
            >
              Todavía no has añadido productos.
            </div>

            <div
              v-for="item in cart.state.items"
              :key="item.idProducto"
              class="carrito-item"
            >
              <div>
                <strong>{{ item.nombre }}</strong>
                <div class="small text-muted">
                  {{ Number(item.precio).toFixed(2) }} € / ud.
                </div>
              </div>

              <div class="d-flex align-items-center gap-2">
                <button
                  class="btn btn-sm btn-outline-secondary"
                  @click="cart.decrementar(item.idProducto)"
                >
                  -
                </button>

                <span>{{ item.cantidad }}</span>

                <button
                  class="btn btn-sm btn-outline-secondary"
                  @click="cart.incrementar(item.idProducto)"
                >
                  +
                </button>
              </div>
            </div>

            <hr />

            <div class="d-flex justify-content-between fs-5 fw-bold">
              <span>Total</span>
              <span>{{ cart.total().toFixed(2) }} €</span>
            </div>

            <button
              class="btn btn-success w-100 mt-3"
              :disabled="cart.state.items.length === 0 || procesando"
              @click="confirmarPedido"
            >
              {{
                procesando
                  ? 'Procesando...'
                  : estaLogeado
                    ? 'Confirmar pedido'
                    : 'Iniciar sesión para comprar'
              }}
            </button>

            <button
              class="btn btn-outline-danger w-100 mt-2"
              :disabled="cart.state.items.length === 0"
              @click="cart.vaciar"
            >
              Vaciar carrito
            </button>

            <button
              class="btn btn-outline-success w-100 mt-2"
              @click="router.push('/carrito')"
            >
              Ver carrito completo
            </button>

          </div>
        </div>
      </div>

    </div>

  </div>
</template>

<style scoped>
.hero-tienda {
  background: linear-gradient(135deg, #198754, #43b581);
  color: white;
  border-radius: 18px;
  padding: 35px;
}

.producto-card {
  border-radius: 18px;
  overflow: hidden;
  transition: 0.2s;
}

.producto-card:hover {
  transform: translateY(-4px);
}

.producto-carousel {
  position: relative;
  width: 100%;
  height: 220px;
  overflow: hidden;
  background: #eef7f1;
}

.producto-img {
  width: 100%;
  height: 220px;
  object-fit: cover;
  display: block;
}

.stock-badge {
  position: absolute;
  top: 14px;
  right: 14px;
  z-index: 2;
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.18);
}

.carousel-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.9);
  color: #198754;
  font-size: 1.8rem;
  line-height: 1;
  font-weight: 900;
  display: grid;
  place-items: center;
  z-index: 3;
  box-shadow: 0 8px 18px rgba(15, 23, 42, 0.2);
}

.carousel-btn:hover {
  background: #198754;
  color: white;
}

.carousel-btn-prev {
  left: 12px;
}

.carousel-btn-next {
  right: 12px;
}

.carousel-counter {
  position: absolute;
  left: 14px;
  top: 14px;
  z-index: 2;
  background: rgba(15, 23, 42, 0.72);
  color: white;
  border-radius: 999px;
  padding: 5px 10px;
  font-size: 0.78rem;
  font-weight: 900;
}

.carousel-dots {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 12px;
  display: flex;
  justify-content: center;
  gap: 7px;
  z-index: 3;
}

.carousel-dot {
  width: 9px;
  height: 9px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.72);
  padding: 0;
}

.carousel-dot.active {
  width: 22px;
  border-radius: 999px;
  background: #198754;
}

.carrito-card {
  position: sticky;
  top: 90px;
  border-radius: 18px;
  max-height: calc(100vh - 130px);
  overflow-y: auto;
  margin-bottom: 40px;
  z-index: 1;
}

.carrito-card .card-body {
  padding-bottom: 24px;
}

.carrito-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #eee;
}

.carrito-item:last-child {
  border-bottom: none;
}

@media (max-width: 991px) {
  .carrito-card {
    position: static;
    max-height: none;
    overflow: visible;
    margin-bottom: 0;
  }
}

@media (max-width: 768px) {
  .hero-tienda {
    padding: 25px;
  }

  .producto-carousel,
  .producto-img {
    height: 190px;
  }

  .carrito-item {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
