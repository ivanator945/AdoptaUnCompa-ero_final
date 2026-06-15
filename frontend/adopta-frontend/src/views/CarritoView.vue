<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { tiendaService } from '@/services/tiendaService'
import { getTokenSesion } from '@/services/api'

const router = useRouter()
const route = useRoute()

const carrito = ref([])
const cargando = ref(false)
const error = ref('')
const mensaje = ref('')

const usuarioLogeado = computed(() => Boolean(getTokenSesion()))

const cargarCarrito = () => {
  try {
    const raw =
      sessionStorage.getItem('carrito') ||
      sessionStorage.getItem('carrito-pendiente-tienda') ||
      localStorage.getItem('carrito') ||
      localStorage.getItem('adopta-carrito') ||
      '[]'

    const data = JSON.parse(raw)

    carrito.value = Array.isArray(data)
      ? data
      : []
  } catch {
    carrito.value = []
  }
}

const guardarCarrito = () => {
  sessionStorage.setItem('carrito', JSON.stringify(carrito.value))
  sessionStorage.setItem('carrito-pendiente-tienda', JSON.stringify(carrito.value))
}

onMounted(cargarCarrito)

const total = computed(() => {
  return carrito.value.reduce((acc, item) => {
    return acc + Number(item.precio || 0) * Number(item.cantidad || 1)
  }, 0)
})

const totalFormateado = computed(() => {
  return total.value.toLocaleString('es-ES', {
    style: 'currency',
    currency: 'EUR'
  })
})

const cambiarCantidad = (item, cantidad) => {
  const nuevaCantidad = Number(cantidad)

  if (!nuevaCantidad || nuevaCantidad < 1) {
    item.cantidad = 1
  } else if (item.stock && nuevaCantidad > item.stock) {
    item.cantidad = item.stock
  } else {
    item.cantidad = nuevaCantidad
  }

  guardarCarrito()
}

const eliminarItem = (idProducto) => {
  carrito.value = carrito.value.filter((item) => {
    return Number(item.idProducto || item.id) !== Number(idProducto)
  })

  guardarCarrito()
}

const vaciarCarrito = () => {
  const ok = confirm('¿Seguro que quieres vaciar el carrito?')

  if (!ok) return

  carrito.value = []
  guardarCarrito()
}

const irLoginParaComprar = () => {
  guardarCarrito()

  router.push({
    name: 'Login',
    query: {
      redirect: route.fullPath || '/carrito',
      mensaje: 'Debes iniciar sesión para confirmar la compra.'
    }
  })
}

const confirmarPedido = async () => {
  error.value = ''
  mensaje.value = ''

  if (carrito.value.length === 0) {
    error.value = 'El carrito está vacío.'
    alert(error.value)
    return
  }

  if (!usuarioLogeado.value) {
    irLoginParaComprar()
    return
  }

  if (!confirm('¿Confirmar pedido solidario?')) {
    return
  }

  try {
    cargando.value = true

    const items = carrito.value.map((item) => ({
      idProducto: Number(item.idProducto || item.id),
      cantidad: Number(item.cantidad || 1)
    }))

    await tiendaService.crearPedido(items)

    mensaje.value = 'Pedido confirmado correctamente.'
    alert(mensaje.value)

    carrito.value = []
    sessionStorage.removeItem('carrito')
    sessionStorage.removeItem('carrito-pendiente-tienda')
    sessionStorage.removeItem('postLoginIntent')
    localStorage.removeItem('carrito')
    localStorage.removeItem('adopta-carrito')

    router.push('/mis-pedidos')
  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    if (e?.response?.status === 401) {
      irLoginParaComprar()
      return
    }

    error.value =
      e?.response?.data?.mensaje ||
      e?.response?.data?.error ||
      e?.message ||
      'No se pudo confirmar el pedido.'

    alert(error.value)
  } finally {
    cargando.value = false
  }
}

const seguirComprando = () => {
  guardarCarrito()
  router.push('/tienda')
}
</script>

<template>
  <div class="carrito-page">
    <div class="container py-5">

      <section class="carrito-hero mb-4">
        <div>
          <span>Tienda solidaria</span>

          <h1>
            Tu carrito
          </h1>

          <p>
            Revisa tus artículos antes de confirmar el pedido. Para finalizar la compra
            necesitas iniciar sesión.
          </p>
        </div>

        <button
          type="button"
          class="btn btn-light fw-bold"
          @click="seguirComprando"
        >
          Seguir comprando
        </button>
      </section>

      <div
        v-if="!usuarioLogeado"
        class="alert alert-warning shadow-sm"
      >
        Para confirmar la compra debes iniciar sesión. No se creará ningún pedido ni se descontará stock hasta que accedas con tu cuenta.
      </div>

      <div
        v-if="error"
        class="alert alert-danger"
      >
        {{ error }}
      </div>

      <div
        v-if="mensaje"
        class="alert alert-success"
      >
        {{ mensaje }}
      </div>

      <div
        v-if="carrito.length === 0"
        class="empty-card"
      >
        <h2>
          Tu carrito está vacío
        </h2>

        <p>
          Añade productos solidarios para apoyar el refugio.
        </p>

        <button
          type="button"
          class="btn btn-success"
          @click="seguirComprando"
        >
          Ir a la tienda
        </button>
      </div>

      <div
        v-else
        class="row g-4"
      >
        <div class="col-lg-8">
          <div class="cart-list">
            <article
              v-for="item in carrito"
              :key="item.idProducto || item.id"
              class="cart-item"
            >
              <img
                :src="item.imagen || 'https://images.unsplash.com/photo-1583511655857-d19b40a7a54e?auto=format&fit=crop&w=500&q=80'"
                :alt="item.nombre"
              />

              <div class="cart-info">
                <h2>
                  {{ item.nombre }}
                </h2>

                <p v-if="item.descripcion">
                  {{ item.descripcion }}
                </p>

                <span>
                  {{ Number(item.precio || 0).toLocaleString('es-ES', {
                    style: 'currency',
                    currency: 'EUR'
                  }) }}
                </span>
              </div>

              <div class="cart-actions">
                <label>
                  Cantidad
                </label>

                <input
                  type="number"
                  min="1"
                  :max="item.stock || 99"
                  :value="item.cantidad || 1"
                  class="form-control"
                  @input="cambiarCantidad(item, $event.target.value)"
                />

                <button
                  type="button"
                  class="btn btn-outline-danger btn-sm"
                  @click="eliminarItem(item.idProducto || item.id)"
                >
                  Eliminar
                </button>
              </div>
            </article>
          </div>
        </div>

        <div class="col-lg-4">
          <aside class="summary-card">
            <h2>
              Resumen
            </h2>

            <div class="summary-row">
              <span>Artículos</span>
              <strong>{{ carrito.length }}</strong>
            </div>

            <div class="summary-row total">
              <span>Total</span>
              <strong>{{ totalFormateado }}</strong>
            </div>

            <button
              type="button"
              class="btn btn-success w-100 btn-lg fw-bold mt-3"
              :disabled="cargando"
              @click="confirmarPedido"
            >
              {{
                cargando
                  ? 'Confirmando...'
                  : usuarioLogeado
                    ? 'Confirmar pedido'
                    : 'Iniciar sesión para comprar'
              }}
            </button>

            <button
              type="button"
              class="btn btn-outline-secondary w-100 mt-2"
              @click="vaciarCarrito"
            >
              Vaciar carrito
            </button>
          </aside>
        </div>
      </div>

    </div>
  </div>
</template>

<style scoped>
.carrito-page {
  min-height: 100vh;
  background: #f6f8f7;
}

.carrito-hero {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 28px;
  padding: 32px;
  display: flex;
  justify-content: space-between;
  gap: 20px;
  align-items: center;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.carrito-hero span {
  font-weight: 900;
  opacity: 0.9;
}

.carrito-hero h1 {
  font-weight: 950;
  margin: 6px 0;
}

.carrito-hero p {
  margin: 0;
  max-width: 720px;
  opacity: 0.95;
}

.empty-card,
.summary-card,
.cart-item {
  background: white;
  border-radius: 24px;
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.08);
}

.empty-card {
  padding: 42px;
  text-align: center;
}

.empty-card h2 {
  color: #198754;
  font-weight: 950;
}

.cart-list {
  display: grid;
  gap: 18px;
}

.cart-item {
  display: grid;
  grid-template-columns: 150px 1fr 150px;
  gap: 18px;
  padding: 18px;
  align-items: center;
}

.cart-item img {
  width: 150px;
  height: 120px;
  object-fit: cover;
  border-radius: 18px;
}

.cart-info h2 {
  font-size: 1.2rem;
  font-weight: 950;
  color: #111827;
}

.cart-info p {
  color: #667085;
  margin-bottom: 6px;
}

.cart-info span {
  color: #198754;
  font-weight: 950;
}

.cart-actions {
  display: grid;
  gap: 8px;
}

.cart-actions label {
  font-size: 0.85rem;
  color: #667085;
  font-weight: 800;
}

.summary-card {
  position: sticky;
  top: 90px;
  padding: 24px;
}

.summary-card h2 {
  color: #198754;
  font-weight: 950;
  margin-bottom: 18px;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid #edf0f2;
}

.summary-row.total {
  font-size: 1.2rem;
  color: #198754;
  border-bottom: none;
}

@media (max-width: 992px) {
  .carrito-hero {
    flex-direction: column;
    align-items: flex-start;
  }

  .cart-item {
    grid-template-columns: 1fr;
  }

  .cart-item img {
    width: 100%;
    height: 220px;
  }

  .summary-card {
    position: static;
  }
}
</style>
