import { computed, reactive } from 'vue'

function leerAuthStorage() {
  return (
    sessionStorage.getItem('adopta-auth') ||
    localStorage.getItem('adopta-auth') ||
    null
  )
}

function obtenerUsuarioKey() {
  const authData = leerAuthStorage()

  if (!authData) {
    return 'invitado'
  }

  try {
    const parsed = JSON.parse(authData)
    return parsed?.email || parsed?.usuario?.email || parsed?.data?.email || 'invitado'
  } catch {
    return 'invitado'
  }
}

function storageKey() {
  return `adopta-carrito-${obtenerUsuarioKey()}`
}

function cargarItems() {
  try {
    const rawUsuario = sessionStorage.getItem(storageKey()) || localStorage.getItem(storageKey())
    const rawPendiente = sessionStorage.getItem('carrito-pendiente-tienda') || sessionStorage.getItem('carrito')
    const raw = rawUsuario || rawPendiente
    return raw ? JSON.parse(raw) : []
  } catch {
    return []
  }
}

const state = reactive({
  items: cargarItems()
})

function guardar() {
  const data = JSON.stringify(state.items)
  sessionStorage.setItem(storageKey(), data)
  sessionStorage.setItem('carrito-pendiente-tienda', data)
}

function recargarCarritoUsuarioActual() {
  state.items = cargarItems()
}

export function useCartStore() {
  const agregar = (producto) => {
    const idProducto = producto.idProducto || producto.id_producto || producto.id

    if (!idProducto) {
      // Log desactivado para no mostrar datos internos en consola
      return
    }

    const stock = Number(producto.stock || 0)

    if (stock <= 0) {
      alert('Producto sin stock disponible')
      return
    }

    const existente = state.items.find(
      (i) => Number(i.idProducto) === Number(idProducto)
    )

    if (existente) {
      if (existente.cantidad < existente.stock) {
        existente.cantidad++
      } else {
        alert('No hay más stock disponible para este producto')
      }
    } else {
      state.items.push({
        idProducto: Number(idProducto),
        nombre: producto.nombre,
        descripcion: producto.descripcion || '',
        precio: Number(producto.precio || 0),
        imagen: producto.imagen || '/uploads/default-producto.jpg',
        stock,
        cantidad: 1
      })
    }

    guardar()
  }

  const quitar = (idProducto) => {
    state.items = state.items.filter(
      (i) => Number(i.idProducto) !== Number(idProducto)
    )

    guardar()
  }

  const incrementar = (idProducto) => {
    const item = state.items.find(
      (i) => Number(i.idProducto) === Number(idProducto)
    )

    if (!item) return

    if (item.cantidad < item.stock) {
      item.cantidad++
      guardar()
    } else {
      alert('No hay más stock disponible para este producto')
    }
  }

  const decrementar = (idProducto) => {
    const item = state.items.find(
      (i) => Number(i.idProducto) === Number(idProducto)
    )

    if (!item) return

    if (item.cantidad <= 1) {
      quitar(idProducto)
    } else {
      item.cantidad--
      guardar()
    }
  }

  const vaciar = () => {
    state.items = []
    guardar()
    sessionStorage.removeItem('carrito-pendiente-tienda')
    sessionStorage.removeItem('carrito')
  }

  const total = () => {
    return state.items.reduce(
      (acc, item) => acc + Number(item.precio) * Number(item.cantidad),
      0
    )
  }

  const totalItems = () => {
    return state.items.reduce(
      (acc, item) => acc + Number(item.cantidad),
      0
    )
  }

  const estaEnCarrito = (idProducto) => {
    return state.items.some(
      (i) => Number(i.idProducto) === Number(idProducto)
    )
  }

  return {
    state,
    agregar,
    quitar,
    incrementar,
    decrementar,
    vaciar,
    total,
    totalItems,
    estaEnCarrito,
    recargarCarritoUsuarioActual,
    totalItemsComputed: computed(() => totalItems()),
    totalComputed: computed(() => total())
  }
}
