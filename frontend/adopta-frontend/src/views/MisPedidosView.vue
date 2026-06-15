<script setup>
import { onMounted, ref } from 'vue'
import tiendaService from '@/services/tiendaService'

const pedidos = ref([])
const cargando = ref(true)
const error = ref('')

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''

    const response = await tiendaService.misPedidos()
    pedidos.value = Array.isArray(response.data) ? response.data : []

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola
    error.value = 'No se pudieron cargar tus pedidos.'
  } finally {
    cargando.value = false
  }
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'

  return new Date(fecha).toLocaleString('es-ES')
}

const estadoClase = (estado) => {
  const e = String(estado || '').toUpperCase()

  if (e.includes('CONFIRMADO')) return 'bg-success'
  if (e.includes('PENDIENTE')) return 'bg-warning text-dark'
  if (e.includes('CANCELADO')) return 'bg-danger'

  return 'bg-secondary'
}

onMounted(cargar)
</script>

<template>
  <div class="container py-5">

    <div class="d-flex justify-content-between align-items-center mb-4">
      <div>
        <h1 class="fw-bold text-success">
          Mis Pedidos
        </h1>

        <p class="text-muted mb-0">
          Consulta tus compras solidarias y el detalle de cada pedido.
        </p>
      </div>

      <button
        class="btn btn-outline-success"
        @click="cargar"
      >
        Actualizar
      </button>
    </div>

    <div v-if="cargando" class="text-center my-5">
      <div class="spinner-border text-success"></div>
      <p class="mt-2">Cargando pedidos...</p>
    </div>

    <div v-else-if="error" class="alert alert-danger">
      {{ error }}
    </div>

    <div
      v-else-if="pedidos.length === 0"
      class="alert alert-warning"
    >
      Todavía no has realizado ningún pedido.
    </div>

    <div
      v-for="pedido in pedidos"
      :key="pedido.idPedido"
      class="card pedido-card mb-4 shadow-sm border-0"
    >
      <div class="card-body">

        <div class="d-flex justify-content-between align-items-start mb-3">

          <div>
            <h5 class="fw-bold mb-1">
              Pedido #{{ pedido.idPedido }}
            </h5>

            <div class="text-muted">
              {{ formatearFecha(pedido.fecha) }}
            </div>
          </div>

          <span
            class="badge fs-6"
            :class="estadoClase(pedido.estado)"
          >
            {{ pedido.estado }}
          </span>

        </div>

        <div class="table-responsive">
          <table class="table align-middle">
            <thead>
              <tr>
                <th>Producto</th>
                <th>Cantidad</th>
                <th>Precio</th>
                <th>Subtotal</th>
              </tr>
            </thead>

            <tbody>
              <tr
                v-for="d in pedido.detalles"
                :key="d.idProducto"
              >
                <td>{{ d.nombreProducto }}</td>
                <td>{{ d.cantidad }}</td>
                <td>{{ Number(d.precio).toFixed(2) }} €</td>
                <td>{{ Number(d.subtotal).toFixed(2) }} €</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="text-end fw-bold fs-5 text-success">
          Total: {{ Number(pedido.total).toFixed(2) }} €
        </div>

      </div>
    </div>

  </div>
</template>

<style scoped>
.pedido-card {
  border-radius: 18px;
}
</style>
