<script setup>

import { ref, onMounted } from 'vue'
import productService from '@/services/productService'

const productos = ref([])

const producto = ref({
  nombre: '',
  descripcion: '',
  precio: 0,
  stock: 0,
  imagen: '',
  activo: true
})

const editando = ref(false)
const productoId = ref(null)

const cargarProductos = async () => {

  const response = await productService.obtenerTodosAdmin()

  productos.value = response.data
}

const guardar = async () => {

  try {

    if (editando.value) {

      await productService.actualizar(
        productoId.value,
        producto.value
      )

      alert('Producto actualizado')

    } else {

      await productService.crear(producto.value)

      alert('Producto creado')
    }

    resetFormulario()

    await cargarProductos()

  } catch (error) {

    // Log desactivado para no mostrar datos internos en consola

    alert('Error guardando producto')
  }
}

const editar = (p) => {

  producto.value = {
    nombre: p.nombre,
    descripcion: p.descripcion,
    precio: p.precio,
    stock: p.stock,
    imagen: p.imagen,
    activo: p.activo
  }

  productoId.value = p.idProducto

  editando.value = true
}

const eliminar = async (id) => {

  const confirmar = confirm('¿Eliminar producto?')

  if (!confirmar) return

  await productService.eliminar(id)

  await cargarProductos()
}

const resetFormulario = () => {

  producto.value = {
    nombre: '',
    descripcion: '',
    precio: 0,
    stock: 0,
    imagen: '',
    activo: true
  }

  productoId.value = null

  editando.value = false
}

onMounted(() => {
  cargarProductos()
})

</script>
