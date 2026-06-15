<script setup>

import { useCartStore } from '@/stores/cart'
import api from '@/services/api'
import { useRouter } from 'vue-router'

const cart = useCartStore()
const router = useRouter()

const pagar = async () => {

  try {

    const payload = {
      productos: cart.items.map(i => ({
        idProducto: i.id,
        cantidad: i.cantidad
      })),
      direccionEnvio: 'Calle prueba',
      metodoPago: 'TARJETA'
    }

    await api.post('/pedidos', payload)

    alert('Pago realizado correctamente')

    cart.vaciarCarrito()

    router.push('/mis-pedidos')

  } catch (error) {
    // Log desactivado para no mostrar datos internos en consola
    alert('Error en el pago')
  }
}
</script>

<template>

  <div>

    <h1>Checkout</h1>

    <div
      v-for="item in cart.items"
      :key="item.id"
    >

      <h3>{{ item.nombre }}</h3>

      <p>Cantidad: {{ item.cantidad }}</p>

      <p>{{ item.precio }} €</p>

    </div>

    <h2>Total: {{ cart.total.toFixed(2) }} €</h2>

    <button @click="pagar">
      Simular pago
    </button>

  </div>

</template>
