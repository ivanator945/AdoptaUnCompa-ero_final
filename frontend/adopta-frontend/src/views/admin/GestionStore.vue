<script setup>
import { computed, onMounted, ref } from 'vue'
import api from '@/services/api'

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

const productos = ref([])
const cargando = ref(false)
const guardando = ref(false)
const borrando = ref(null)
const error = ref('')
const mensaje = ref('')
const comentariosAdmin = ref([])
const cargandoComentarios = ref(false)
const borrandoComentario = ref(null)
const respondiendoComentario = ref(null)
const borrandoRespuestaComentario = ref(null)
const editandoRespuestaComentario = ref(null)
const respuestasAdmin = ref({})
const productoOpinionesSeleccionadoId = ref(null)
const busquedaOpiniones = ref('')
const filtroOpinionesEstrellas = ref('todas')

const busqueda = ref('')
const filtroEstado = ref('todos')
const filtroStock = ref('todos')

const stockAlerta = ref(5)
const carruselActivo = ref({})

const editando = ref(false)
const productoEditando = ref(null)

const productoBase = () => ({
  nombre: '',
  precio: 0,
  descripcion: '',
  especificaciones: '',
  imagen: '',
  imagenes: '',
  stock: 0,
  activo: true
})

const nuevoProducto = ref(productoBase())

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.message ||
    fallback
  )
}

const normalizarProducto = (p) => {
  const imagenes = obtenerImagenes(p)

  return {
    ...p,
    idProducto: p.idProducto || p.id_producto || p.id,
    nombre: p.nombre || '',
    descripcion: p.descripcion || '',
    especificaciones: p.especificaciones || '',
    precio: Number(p.precio || 0),
    stock: Number(p.stock || 0),
    activo: p.activo !== false,
    imagen: p.imagen || imagenes[0] || '',
    imagenes: p.imagenes || '',
    imagenesLista: imagenes,
    mediaEstrellas: Number(p.mediaEstrellas || 0),
    totalValoraciones: Number(p.totalValoraciones || 0)
  }
}

const obtenerImagenes = (producto) => {
  const lista = []

  const agregar = (valor) => {
    const texto = String(valor || '').trim()

    if (texto && !lista.includes(texto)) {
      lista.push(texto)
    }
  }

  agregar(producto?.imagen)

  const raw = producto?.imagenes

  if (raw) {
    try {
      const parsed = JSON.parse(raw)

      if (Array.isArray(parsed)) {
        parsed.forEach(agregar)
      }
    } catch {
      String(raw)
        .split(/\n|,/)
        .map((x) => x.trim())
        .filter(Boolean)
        .forEach(agregar)
    }
  }

  return lista
}

const serializarImagenes = (producto) => {
  const lista = obtenerImagenes(producto)

  return JSON.stringify(lista)
}

const imagenActual = (producto) => {
  const lista = producto.imagenesLista?.length
    ? producto.imagenesLista
    : obtenerImagenes(producto)

  if (!lista.length) {
    return 'https://images.unsplash.com/photo-1583337130417-3346a1be7dee?auto=format&fit=crop&w=900&q=80'
  }

  const index = carruselActivo.value[producto.idProducto] || 0

  return lista[index] || lista[0]
}

const cambiarImagenCarrusel = (producto, direccion) => {
  const lista = producto.imagenesLista?.length
    ? producto.imagenesLista
    : obtenerImagenes(producto)

  if (lista.length <= 1) {
    return
  }

  const actual = carruselActivo.value[producto.idProducto] || 0
  let siguiente = actual + direccion

  if (siguiente < 0) {
    siguiente = lista.length - 1
  }

  if (siguiente >= lista.length) {
    siguiente = 0
  }

  carruselActivo.value = {
    ...carruselActivo.value,
    [producto.idProducto]: siguiente
  }
}

const estadoStock = (producto) => {
  const stock = Number(producto.stock || 0)

  if (stock <= 0) {
    return {
      clase: 'agotado',
      texto: 'Agotado',
      alerta: 'Sin stock'
    }
  }

  if (stock <= Number(stockAlerta.value || 5)) {
    return {
      clase: 'poco',
      texto: 'Quedan pocos',
      alerta: `Quedan ${stock} unidades`
    }
  }

  return {
    clase: 'ok',
    texto: 'Stock correcto',
    alerta: `${stock} unidades`
  }
}


const cargarComentariosAdmin = async () => {
  try {
    cargandoComentarios.value = true
    const res = await api.get('/api/tienda/admin/comentarios')
    comentariosAdmin.value = Array.isArray(res.data) ? res.data : []
    if (!productoOpinionesSeleccionadoId.value && productosOpinionesFiltrados.value.length) {
      productoOpinionesSeleccionadoId.value = productosOpinionesFiltrados.value[0].idProducto
    }
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudieron cargar los comentarios de productos.')
  } finally {
    cargandoComentarios.value = false
  }
}

const refrescarOpinionesAdmin = async () => {
  await Promise.all([cargarProductos(), cargarComentariosAdmin()])
}

const eliminarComentarioAdmin = async (comentario) => {
  if (!comentario?.idComentario) return
  if (!confirm(`¿Eliminar el comentario de ${comentario.autorNombre || 'cliente'}?`)) return

  try {
    borrandoComentario.value = comentario.idComentario
    await api.delete(`/api/tienda/admin/comentarios/${Number(comentario.idComentario)}`)
    mensaje.value = 'Comentario eliminado correctamente.'
    await refrescarOpinionesAdmin()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo eliminar el comentario.')
  } finally {
    borrandoComentario.value = null
  }
}

const editarRespuestaAdmin = (comentario) => {
  if (!comentario?.idComentario) return
  editandoRespuestaComentario.value = comentario.idComentario
  respuestasAdmin.value = {
    ...respuestasAdmin.value,
    [comentario.idComentario]: comentario.respuestaAdmin || ''
  }
}

const cancelarEdicionRespuesta = (comentario) => {
  if (!comentario?.idComentario) return
  editandoRespuestaComentario.value = null
  respuestasAdmin.value = { ...respuestasAdmin.value, [comentario.idComentario]: '' }
}

const guardarRespuestaAdmin = async (comentario) => {
  if (!comentario?.idComentario) return
  const texto = String(respuestasAdmin.value[comentario.idComentario] || '').trim()
  if (!texto) {
    error.value = editandoRespuestaComentario.value === comentario.idComentario
      ? 'Escribe el contenido actualizado de la respuesta.'
      : 'Escribe una respuesta para el comentario.'
    return
  }

  const editando = editandoRespuestaComentario.value === comentario.idComentario
  const respuestaActual = String(comentario.respuestaAdmin || '').trim()
  const respuestaFinal = editando || !respuestaActual
    ? texto
    : `${respuestaActual}\n\n${texto}`

  try {
    respondiendoComentario.value = comentario.idComentario
    await api.put(`/api/tienda/admin/comentarios/${Number(comentario.idComentario)}/respuesta`, { respuesta: respuestaFinal })
    mensaje.value = editando ? 'Respuesta editada correctamente.' : 'Respuesta publicada correctamente.'
    respuestasAdmin.value = { ...respuestasAdmin.value, [comentario.idComentario]: '' }
    editandoRespuestaComentario.value = null
    await refrescarOpinionesAdmin()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo responder el comentario.')
  } finally {
    respondiendoComentario.value = null
  }
}

const eliminarRespuestaAdmin = async (comentario) => {
  if (!comentario?.idComentario) return
  if (!confirm('¿Eliminar la respuesta del administrador?')) return

  try {
    borrandoRespuestaComentario.value = comentario.idComentario
    await api.delete(`/api/tienda/admin/comentarios/${Number(comentario.idComentario)}/respuesta`)
    mensaje.value = 'Respuesta eliminada correctamente.'
    respuestasAdmin.value = { ...respuestasAdmin.value, [comentario.idComentario]: '' }
    if (editandoRespuestaComentario.value === comentario.idComentario) {
      editandoRespuestaComentario.value = null
    }
    await refrescarOpinionesAdmin()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo eliminar la respuesta.')
  } finally {
    borrandoRespuestaComentario.value = null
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

const cargarProductos = async () => {
  try {
    cargando.value = true
    error.value = ''
    mensaje.value = ''

    const [res, ratingsRes] = await Promise.all([
      api.get('/api/productos/admin').catch(() => api.get('/api/productos')),
      api.get('/api/tienda/productos').catch(() => ({ data: [] }))
    ])

    const ratings = new Map(
      (Array.isArray(ratingsRes.data) ? ratingsRes.data : []).map((p) => [
        Number(p.idProducto || p.id_producto || p.id),
        p
      ])
    )

    productos.value = Array.isArray(res.data)
      ? res.data.filter(Boolean).map((p) => normalizarProducto({
          ...p,
          mediaEstrellas: ratings.get(Number(p.idProducto || p.id_producto || p.id))?.mediaEstrellas ?? p.mediaEstrellas,
          totalValoraciones: ratings.get(Number(p.idProducto || p.id_producto || p.id))?.totalValoraciones ?? p.totalValoraciones
        }))
      : []

    if (!productoOpinionesSeleccionadoId.value && productos.value.length) {
      productoOpinionesSeleccionadoId.value = Number(productos.value[0].idProducto)
    }
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudieron cargar los productos.')
  } finally {
    cargando.value = false
  }
}

onMounted(async () => {
  await Promise.all([cargarProductos(), cargarComentariosAdmin()])
})

const productosFiltrados = computed(() => {
  const q = busqueda.value.trim().toLowerCase()

  return productos.value.filter((p) => {
    const coincideTexto =
      !q ||
      p.nombre.toLowerCase().includes(q) ||
      p.descripcion.toLowerCase().includes(q) ||
      String(p.idProducto).includes(q)

    const coincideEstado =
      filtroEstado.value === 'todos' ||
      (filtroEstado.value === 'visibles' && p.activo) ||
      (filtroEstado.value === 'ocultos' && !p.activo)

    const stock = Number(p.stock || 0)
    const limite = Number(stockAlerta.value || 5)

    const coincideStock =
      filtroStock.value === 'todos' ||
      (filtroStock.value === 'agotados' && stock <= 0) ||
      (filtroStock.value === 'pocos' && stock > 0 && stock <= limite) ||
      (filtroStock.value === 'correctos' && stock > limite)

    return coincideTexto && coincideEstado && coincideStock
  })
})


const comentariosPorProducto = computed(() => {
  return comentariosAdmin.value.reduce((acc, c) => {
    const id = Number(c.idProducto || 0)
    if (!id) return acc
    if (!acc[id]) acc[id] = []
    acc[id].push(c)
    return acc
  }, {})
})

const statsOpinionesProducto = computed(() => {
  const stats = {}

  comentariosAdmin.value.forEach((c) => {
    const id = Number(c.idProducto || 0)
    if (!id) return
    if (!stats[id]) {
      stats[id] = {
        comentarios: 0,
        mediaEstrellas: Number(c.mediaEstrellas || 0),
        totalValoraciones: Number(c.totalValoraciones || 0)
      }
    }
    stats[id].comentarios += 1
    if (Number(c.mediaEstrellas || 0) > 0) stats[id].mediaEstrellas = Number(c.mediaEstrellas || 0)
    if (Number(c.totalValoraciones || 0) > 0) stats[id].totalValoraciones = Number(c.totalValoraciones || 0)
  })

  productos.value.forEach((p) => {
    const id = Number(p.idProducto || 0)
    if (!id) return
    if (!stats[id]) stats[id] = { comentarios: 0, mediaEstrellas: Number(p.mediaEstrellas || 0), totalValoraciones: Number(p.totalValoraciones || 0) }
  })

  return stats
})

const productosOpiniones = computed(() => {
  return productos.value.map((p) => {
    const stats = statsOpinionesProducto.value[Number(p.idProducto)] || {}
    return {
      ...p,
      comentariosCount: Number(stats.comentarios || 0),
      mediaEstrellas: Number(stats.mediaEstrellas || p.mediaEstrellas || 0),
      totalValoraciones: Number(stats.totalValoraciones || p.totalValoraciones || 0)
    }
  })
})

const productosOpinionesFiltrados = computed(() => {
  const q = busquedaOpiniones.value.trim().toLowerCase()
  return productosOpiniones.value.filter((p) => {
    const coincideNombre = !q || p.nombre.toLowerCase().includes(q) || String(p.idProducto).includes(q)
    const media = Number(p.mediaEstrellas || 0)
    const coincideEstrellas = filtroOpinionesEstrellas.value === 'todas' ||
      (filtroOpinionesEstrellas.value === 'sin' && media === 0) ||
      (filtroOpinionesEstrellas.value !== 'sin' && Math.round(media) === Number(filtroOpinionesEstrellas.value))
    return coincideNombre && coincideEstrellas
  })
})

const productoOpinionesSeleccionado = computed(() => {
  return productosOpiniones.value.find((p) => Number(p.idProducto) === Number(productoOpinionesSeleccionadoId.value)) || productosOpinionesFiltrados.value[0] || null
})

const comentariosProductoSeleccionado = computed(() => {
  const id = Number(productoOpinionesSeleccionado.value?.idProducto || 0)
  return id ? (comentariosPorProducto.value[id] || []) : []
})

const seleccionarProductoOpiniones = (producto) => {
  productoOpinionesSeleccionadoId.value = Number(producto.idProducto)
}

const estrellasTexto = (valor) => {
  const media = Number(valor || 0)
  const redondeada = Math.round(media)
  return `${'★'.repeat(redondeada)}${'☆'.repeat(Math.max(0, 5 - redondeada))}`
}

const totalProductos = computed(() => productos.value.length)
const totalVisibles = computed(() => productos.value.filter((p) => p.activo).length)
const totalOcultos = computed(() => productos.value.filter((p) => !p.activo).length)
const totalAgotados = computed(() => productos.value.filter((p) => Number(p.stock || 0) <= 0).length)
const totalPocoStock = computed(() => {
  const limite = Number(stockAlerta.value || 5)

  return productos.value.filter((p) => {
    const stock = Number(p.stock || 0)
    return stock > 0 && stock <= limite
  }).length
})

const valorInventario = computed(() => {
  return productos.value.reduce((acc, p) => {
    return acc + Number(p.precio || 0) * Number(p.stock || 0)
  }, 0)
})

const formatearEuros = (valor) => {
  return Number(valor || 0).toLocaleString('es-ES', {
    style: 'currency',
    currency: 'EUR'
  })
}

const validarProducto = (producto) => {
  if (!producto.nombre.trim()) {
    return 'El nombre del producto es obligatorio.'
  }

  if (producto.nombre.trim().length < 3) {
    return 'El nombre debe tener al menos 3 caracteres.'
  }

  if (Number(producto.precio) < 0) {
    return 'El precio no puede ser negativo.'
  }

  if (Number(producto.stock) < 0) {
    return 'El stock no puede ser negativo.'
  }

  return null
}

const prepararPayload = (producto) => {
  const imagenesLista = obtenerImagenes(producto)
  const imagenPrincipal = producto.imagen || imagenesLista[0] || ''

  return {
    ...producto,
    nombre: producto.nombre.trim(),
    descripcion: String(producto.descripcion || '').trim(),
    especificaciones: String(producto.especificaciones || '').trim(),
    precio: Number(producto.precio || 0),
    stock: Number(producto.stock || 0),
    activo: Boolean(producto.activo),
    imagen: imagenPrincipal,
    imagenes: JSON.stringify(imagenesLista)
  }
}

const agregarProducto = async () => {
  error.value = ''
  mensaje.value = ''

  const err = validarProducto(nuevoProducto.value)

  if (err) {
    error.value = err
    alert(err)
    return
  }

  try {
    guardando.value = true

    await api.post('/api/productos', prepararPayload(nuevoProducto.value))

    nuevoProducto.value = productoBase()
    mensaje.value = 'Producto añadido correctamente.'

    await cargarProductos()
    alert(mensaje.value)
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo añadir el producto.')
    alert(error.value)
  } finally {
    guardando.value = false
  }
}

const eliminarProducto = async (id) => {
  if (!confirm('¿Seguro que quieres eliminar este producto?')) {
    return
  }

  try {
    borrando.value = id
    error.value = ''
    mensaje.value = ''

    await api.delete(`/api/productos/${id}`)

    mensaje.value = 'Producto eliminado correctamente.'
    await cargarProductos()
    alert(mensaje.value)
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo eliminar el producto.')
    alert(error.value)
  } finally {
    borrando.value = null
  }
}

const editarProducto = (producto) => {
  editando.value = true

  productoEditando.value = {
    ...producto,
    imagenes: serializarImagenes(producto)
  }
}

const cerrarEdicion = () => {
  editando.value = false
  productoEditando.value = null
}

const guardarEdicion = async () => {
  error.value = ''
  mensaje.value = ''

  const err = validarProducto(productoEditando.value)

  if (err) {
    error.value = err
    alert(err)
    return
  }

  try {
    guardando.value = true

    await api.put(
      `/api/productos/${productoEditando.value.idProducto}`,
      prepararPayload(productoEditando.value)
    )

    cerrarEdicion()
    mensaje.value = 'Producto actualizado correctamente.'

    await cargarProductos()
    alert(mensaje.value)
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo actualizar el producto.')
    alert(error.value)
  } finally {
    guardando.value = false
  }
}

const toggleVisible = async (producto) => {
  try {
    await api.put(`/api/productos/${producto.idProducto}/visibilidad`, {})
    await cargarProductos()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo cambiar la visibilidad.')
    alert(error.value)
  }
}

const ajustarStock = async (producto, cambio) => {
  const nuevoStock = Math.max(0, Number(producto.stock || 0) + cambio)

  try {
    const payload = prepararPayload({
      ...producto,
      stock: nuevoStock
    })

    await api.put(`/api/productos/${producto.idProducto}`, payload)
    await cargarProductos()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo actualizar el stock.')
    alert(error.value)
  }
}

const leerArchivoComoDataUrl = (file) => {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()

    reader.onload = () => resolve(reader.result)
    reader.onerror = () => reject(new Error('No se pudo leer la imagen'))

    reader.readAsDataURL(file)
  })
}

const agregarImagenAProducto = async (producto, dataUrl) => {
  const lista = obtenerImagenes(producto)
  lista.push(dataUrl)

  producto.imagen = producto.imagen || dataUrl
  producto.imagenes = JSON.stringify(lista)

  if (producto.imagenesLista) {
    producto.imagenesLista = lista
  }
}

const subirImagenesNuevo = async (event) => {
  const files = Array.from(event.target.files || [])

  for (const file of files) {
    if (!file.type.startsWith('image/')) {
      alert('Solo se permiten imágenes.')
      continue
    }

    if (file.size > 3 * 1024 * 1024) {
      alert(`La imagen ${file.name} supera los 3MB.`)
      continue
    }

    const dataUrl = await leerArchivoComoDataUrl(file)
    await agregarImagenAProducto(nuevoProducto.value, dataUrl)
  }

  event.target.value = ''
}

const subirImagenesEdicion = async (event) => {
  if (!productoEditando.value) {
    return
  }

  const files = Array.from(event.target.files || [])

  for (const file of files) {
    if (!file.type.startsWith('image/')) {
      alert('Solo se permiten imágenes.')
      continue
    }

    if (file.size > 3 * 1024 * 1024) {
      alert(`La imagen ${file.name} supera los 3MB.`)
      continue
    }

    const dataUrl = await leerArchivoComoDataUrl(file)
    await agregarImagenAProducto(productoEditando.value, dataUrl)
  }

  event.target.value = ''
}


const soltarImagenesNuevo = async (event) => {
  await subirImagenesNuevo({ target: { files: event.dataTransfer?.files || [], value: '' } })
}

const soltarImagenesEdicion = async (event) => {
  await subirImagenesEdicion({ target: { files: event.dataTransfer?.files || [], value: '' } })
}

const agregarUrlImagen = (producto) => {
  const url = prompt('Pega la URL de la imagen:')

  if (!url || !url.trim()) {
    return
  }

  agregarImagenAProducto(producto, url.trim())
}

const quitarImagen = (producto, imagen) => {
  const lista = obtenerImagenes(producto).filter((img) => img !== imagen)

  producto.imagenes = JSON.stringify(lista)
  producto.imagen = lista[0] || ''

  if (producto.imagenesLista) {
    producto.imagenesLista = lista
  }
}

const imagenesFormulario = (producto) => {
  return obtenerImagenes(producto)
}
</script>

<template>
  <div class="gestion-store">
    <section class="cabecera">
      <div>
        <span class="kicker">Panel de administración</span>

        <h1>Gestión  de tienda</h1>

        <p>
          Controla catálogo, visibilidad, stock, alertas de bajo inventario e imágenes de productos solidarios.
        </p>
      </div>

      <button
        type="button"
        class="btn btn-light fw-bold"
        @click="cargarProductos"
      >
        Actualizar catálogo
      </button>
    </section>

    <div
      v-if="error"
      class="alert alert-danger shadow-sm"
    >
      {{ error }}
    </div>

    <div
      v-if="mensaje"
      class="alert alert-success shadow-sm"
    >
      {{ mensaje }}
    </div>

    <section class="stats-grid">
      <article class="stat-card">
        <span>Total productos</span>
        <strong>{{ totalProductos }}</strong>
      </article>

      <article class="stat-card">
        <span>Visibles</span>
        <strong>{{ totalVisibles }}</strong>
      </article>

      <article class="stat-card alerta">
        <span>Quedan pocos</span>
        <strong>{{ totalPocoStock }}</strong>
      </article>

      <article class="stat-card peligro">
        <span>Agotados</span>
        <strong>{{ totalAgotados }}</strong>
      </article>

      <article class="stat-card valor">
        <span>Valor inventario</span>
        <strong>{{ formatearEuros(valorInventario) }}</strong>
      </article>
    </section>

    <section
      v-if="totalPocoStock || totalAgotados"
      class="alertas-stock"
    >
      <h2>Alertas de inventario</h2>

      <p>
        Hay productos que necesitan revisión para evitar ventas sin stock o productos agotados en tienda.
      </p>

      <div class="alertas-lista">
        <span
          v-for="p in productos.filter((x) => Number(x.stock || 0) <= Number(stockAlerta || 5))"
          :key="p.idProducto"
          class="alerta-chip"
          :class="Number(p.stock || 0) <= 0 ? 'agotado' : 'poco'"
        >
          {{ p.nombre }} · {{ Number(p.stock || 0) <= 0 ? 'agotado' : `quedan ${p.stock}` }}
        </span>
      </div>
    </section>

    <section class="comentarios-admin-card opiniones-admin-card">
      <div class="section-head opiniones-head">
        <div>
          <span class="kicker">Opiniones tienda</span>
          <h2>Comentarios de productos</h2>
          <p>Gestiona las opiniones tipo Amazon: productos a la izquierda, comentarios y respuestas a la derecha.</p>
        </div>

        <button type="button" class="btn btn-outline-success fw-bold" @click="cargarComentariosAdmin">
          Actualizar opiniones
        </button>
      </div>

      <div class="opiniones-filtros">
        <input
          v-model="busquedaOpiniones"
          class="form-control"
          placeholder="Buscar producto por nombre o ID..."
        />
        <select v-model="filtroOpinionesEstrellas" class="form-select">
          <option value="todas">Todas las estrellas</option>
          <option value="5">5 estrellas</option>
          <option value="4">4 estrellas</option>
          <option value="3">3 estrellas</option>
          <option value="2">2 estrellas</option>
          <option value="1">1 estrella</option>
          <option value="sin">Sin valoraciones</option>
        </select>
      </div>

      <div v-if="cargandoComentarios" class="alert alert-info mb-0">
        Cargando comentarios...
      </div>

      <div v-else class="opiniones-layout-admin">
        <aside class="opiniones-productos-panel">
          <article
            v-for="p in productosOpinionesFiltrados"
            :key="p.idProducto"
            class="opinion-producto-card"
            :class="{ active: Number(productoOpinionesSeleccionado?.idProducto) === Number(p.idProducto) }"
            @click="seleccionarProductoOpiniones(p)"
          >
            <img :src="imagenActual(p)" :alt="p.nombre" />
            <div>
              <h3>{{ p.nombre }}</h3>
              <div class="opinion-producto-stars">
                <span>{{ estrellasTexto(p.mediaEstrellas) }}</span>
                <strong>{{ Number(p.mediaEstrellas || 0).toFixed(1) }}</strong>
              </div>
              <small>{{ p.totalValoraciones || 0 }} valoraciones · {{ p.comentariosCount || 0 }} comentarios</small>
            </div>
          </article>

          <div v-if="productosOpinionesFiltrados.length === 0" class="sin-comentarios-admin">
            No hay productos con esos filtros.
          </div>
        </aside>

        <div class="opiniones-detalle-panel">
          <div v-if="!productoOpinionesSeleccionado" class="sin-comentarios-admin">
            Selecciona un producto para revisar sus opiniones.
          </div>

          <template v-else>
            <div class="opiniones-detalle-head">
              <div>
                <span class="kicker">Producto seleccionado</span>
                <h3>{{ productoOpinionesSeleccionado.nombre }}</h3>
                <p>
                  <span class="stars-admin-inline">{{ estrellasTexto(productoOpinionesSeleccionado.mediaEstrellas) }}</span>
                  {{ Number(productoOpinionesSeleccionado.mediaEstrellas || 0).toFixed(1) }} de media ·
                  {{ productoOpinionesSeleccionado.totalValoraciones || 0 }} valoraciones ·
                  {{ comentariosProductoSeleccionado.length }} comentarios
                </p>
              </div>
            </div>

            <div v-if="comentariosProductoSeleccionado.length === 0" class="sin-comentarios-admin">
              Este producto todavía no tiene comentarios.
            </div>

            <div v-else class="comentarios-admin-lista detalle-comentarios-lista">
              <article v-for="c in comentariosProductoSeleccionado" :key="c.idComentario" class="comentario-admin-item comentario-admin-detalle">
                <div class="comentario-admin-avatar">
                  <img v-if="avatarEsImagen(c.autorAvatar)" :src="urlAvatar(c.autorAvatar)" alt="Avatar" />
                  <span v-else>{{ c.autorAvatar || '🐾' }}</span>
                </div>

                <div class="comentario-admin-body">
                  <div class="comentario-admin-head">
                    <div>
                      <strong>{{ c.autorNombre }}</strong>
                      <small>{{ c.fecha ? new Date(c.fecha).toLocaleString('es-ES') : '' }}</small>
                    </div>
                    <div class="comentario-admin-reacciones">
                      <span>👍 {{ c.likes || 0 }}</span>
                      <span>❤️ {{ c.corazones || 0 }}</span>
                      <span>😂 {{ c.risas || 0 }}</span>
                    </div>
                  </div>

                  <p>{{ c.comentario }}</p>

                  <div v-if="c.respuestaAdmin" class="respuesta-admin-publicada">
                    <div>
                      <strong>Respuesta del administrador</strong>
                      <small v-if="c.fechaRespuestaAdmin">{{ new Date(c.fechaRespuestaAdmin).toLocaleString('es-ES') }}</small><small class="respuesta-editada-badge">Editado</small>
                    </div>
                    <p>{{ c.respuestaAdmin }}</p>
                    <div class="respuesta-admin-botones">
                      <button
                        type="button"
                        class="btn btn-sm btn-outline-success fw-bold"
                        @click="editarRespuestaAdmin(c)"
                      >
                        Editar respuesta
                      </button>
                      <button
                        type="button"
                        class="btn btn-sm btn-outline-danger fw-bold"
                        :disabled="borrandoRespuestaComentario === c.idComentario"
                        @click="eliminarRespuestaAdmin(c)"
                      >
                        {{ borrandoRespuestaComentario === c.idComentario ? 'Quitando...' : 'Quitar respuesta' }}
                      </button>
                    </div>
                  </div>

                  <div class="respuesta-admin-form">
                    <label class="respuesta-admin-label">
                      {{ editandoRespuestaComentario === c.idComentario ? 'Editar respuesta publicada' : (c.respuestaAdmin ? 'Añadir otra respuesta debajo' : 'Responder como administrador') }}
                    </label>
                    <textarea
                      v-model="respuestasAdmin[c.idComentario]"
                      class="form-control"
                      rows="2"
                      maxlength="1200"
                      :placeholder="editandoRespuestaComentario === c.idComentario ? 'Modifica la respuesta actual...' : (c.respuestaAdmin ? 'Escribe otra respuesta para añadirla debajo de la anterior...' : 'Responder como administrador...')"
                    ></textarea>
                    <div class="respuesta-admin-actions">
                      <button
                        type="button"
                        class="btn btn-success btn-sm fw-bold"
                        :disabled="respondiendoComentario === c.idComentario"
                        @click="guardarRespuestaAdmin(c)"
                      >
                        {{ respondiendoComentario === c.idComentario ? 'Guardando...' : (editandoRespuestaComentario === c.idComentario ? 'Guardar edición' : (c.respuestaAdmin ? 'Añadir respuesta' : 'Responder')) }}
                      </button>
                      <button
                        v-if="editandoRespuestaComentario === c.idComentario"
                        type="button"
                        class="btn btn-outline-secondary btn-sm fw-bold"
                        @click="cancelarEdicionRespuesta(c)"
                      >
                        Cancelar edición
                      </button>
                      <button
                        type="button"
                        class="btn-eliminar comentario-delete"
                        :disabled="borrandoComentario === c.idComentario"
                        @click="eliminarComentarioAdmin(c)"
                      >
                        {{ borrandoComentario === c.idComentario ? 'Eliminando...' : 'Eliminar comentario' }}
                      </button>
                    </div>
                  </div>
                </div>
              </article>
            </div>
          </template>
        </div>
      </div>
    </section>

    <section class="formulario-card">
      <div class="section-head">
        <div>
          <span class="kicker">Nuevo producto</span>

          <h2>Añadir producto solidario</h2>
        </div>
      </div>

      <div class="row g-3">
        <div class="col-md-4">
          <label class="form-label">Nombre *</label>
          <input
            v-model="nuevoProducto.nombre"
            class="form-control"
            placeholder="Ej: Collar solidario"
          />
        </div>

        <div class="col-md-2">
          <label class="form-label">Precio</label>
          <input
            v-model.number="nuevoProducto.precio"
            type="number"
            min="0"
            step="0.01"
            class="form-control"
            placeholder="Precio"
          />
        </div>

        <div class="col-md-2">
          <label class="form-label">Stock</label>
          <input
            v-model.number="nuevoProducto.stock"
            type="number"
            min="0"
            class="form-control"
            placeholder="Stock"
          />
        </div>

        <div class="col-md-2">
          <label class="form-label">Alerta bajo stock</label>
          <input
            v-model.number="stockAlerta"
            type="number"
            min="1"
            class="form-control"
          />
        </div>

        <div class="col-md-2">
          <label class="form-label">Estado</label>
          <select
            v-model="nuevoProducto.activo"
            class="form-select"
          >
            <option :value="true">Visible</option>
            <option :value="false">Oculto</option>
          </select>
        </div>

        <div class="col-12">
          <label class="form-label">Descripción</label>
          <textarea
            v-model="nuevoProducto.descripcion"
            class="form-control"
            rows="3"
            placeholder="Descripción del producto"
          ></textarea>
        </div>

        <div class="col-12">
          <label class="form-label">Especificaciones del producto</label>
          <textarea
            v-model="nuevoProducto.especificaciones"
            class="form-control"
            rows="4"
            placeholder="Ej: Material, medidas, peso, cuidados, contenido del paquete..."
          ></textarea>
          <small class="text-muted">Estas especificaciones aparecerán en la vista detalle del producto.</small>
        </div>

        <div class="col-md-6">
          <label class="form-label">Imagen principal por URL</label>
          <input
            v-model="nuevoProducto.imagen"
            class="form-control"
            placeholder="https://..."
          />
        </div>

        <div class="col-md-6">
          <label class="form-label">Añadir imágenes desde el PC</label>
          <label class="drop-zone image-drop-zone" @dragover.prevent @drop.prevent="soltarImagenesNuevo">
            <input
              type="file"
              multiple
              accept="image/png,image/jpeg,image/jpg,image/webp"
              @change="subirImagenesNuevo"
            />
            <span>Arrastra imágenes aquí o haz clic para añadirlas</span>
          </label>
        </div>

        <div class="col-12">
          <div class="imagenes-editor">
            <div class="imagenes-head">
              <strong>Imágenes del producto</strong>

              <button
                type="button"
                class="btn btn-sm btn-outline-success"
                @click="agregarUrlImagen(nuevoProducto)"
              >
                Añadir URL
              </button>
            </div>

            <div
              v-if="imagenesFormulario(nuevoProducto).length === 0"
              class="sin-imagenes"
            >
              Todavía no has añadido imágenes.
            </div>

            <div
              v-else
              class="imagenes-grid"
            >
              <div
                v-for="img in imagenesFormulario(nuevoProducto)"
                :key="img"
                class="imagen-mini"
              >
                <img :src="img" alt="Imagen producto" />

                <button
                  type="button"
                  @click="quitarImagen(nuevoProducto, img)"
                >
                  ×
                </button>
              </div>
            </div>
          </div>
        </div>

        <div class="col-12">
          <button
            class="btn-agregar"
            :disabled="guardando"
            @click="agregarProducto"
          >
            {{ guardando ? 'Guardando...' : 'Añadir producto' }}
          </button>
        </div>
      </div>
    </section>

    <section class="toolbar-admin">
      <input
        v-model="busqueda"
        type="text"
        class="form-control"
        placeholder="Buscar por nombre, descripción o ID..."
      />

      <select
        v-model="filtroEstado"
        class="form-select"
      >
        <option value="todos">Todos</option>
        <option value="visibles">Visibles</option>
        <option value="ocultos">Ocultos</option>
      </select>

      <select
        v-model="filtroStock"
        class="form-select"
      >
        <option value="todos">Todo el stock</option>
        <option value="pocos">Quedan pocos</option>
        <option value="agotados">Agotados</option>
        <option value="correctos">Stock correcto</option>
      </select>
    </section>

    <div
      v-if="cargando"
      class="alert alert-info"
    >
      Cargando productos...
    </div>

    <div
      v-else-if="productosFiltrados.length === 0"
      class="empty-card"
    >
      No hay productos que coincidan con los filtros.
    </div>

    <div
      v-else
      class="grid-productos"
    >
      <article
        v-for="p in productosFiltrados"
        :key="p.idProducto"
        class="producto-card"
        :class="{ advertencia: Number(p.stock || 0) > 0 && Number(p.stock || 0) <= Number(stockAlerta || 5), agotado: Number(p.stock || 0) <= 0 }"
      >
        <div class="producto-media">
          <img
            :src="imagenActual(p)"
            class="producto-img"
            :alt="p.nombre"
          />

          <div
            v-if="p.imagenesLista.length > 1"
            class="carousel-controls"
          >
            <button
              type="button"
              @click="cambiarImagenCarrusel(p, -1)"
            >
              ‹
            </button>

            <span>
              {{ (carruselActivo[p.idProducto] || 0) + 1 }}/{{ p.imagenesLista.length }}
            </span>

            <button
              type="button"
              @click="cambiarImagenCarrusel(p, 1)"
            >
              ›
            </button>
          </div>

          <span
            class="stock-alert"
            :class="estadoStock(p).clase"
          >
            {{ estadoStock(p).texto }}
          </span>
        </div>

        <div class="contenido">
          <div class="producto-title">
            <div>
              <small>ID #{{ p.idProducto }}</small>
              <h3>{{ p.nombre }}</h3>
            </div>

            <span
              class="estado"
              :class="p.activo ? 'activo' : 'oculto'"
            >
              {{ p.activo ? 'Visible' : 'Oculto' }}
            </span>
          </div>

          <p class="descripcion">
            {{ p.descripcion || 'Sin descripción.' }}
          </p>

          <div v-if="p.especificaciones" class="specs-resumen">
            {{ p.especificaciones }}
          </div>

          <div class="precio-stock">
            <span class="precio">{{ formatearEuros(p.precio) }}</span>

            <span
              class="stock"
              :class="estadoStock(p).clase"
            >
              {{ estadoStock(p).alerta }}
            </span>
          </div>

          <div class="stock-actions">
            <button
              type="button"
              class="btn btn-sm btn-outline-secondary"
              @click="ajustarStock(p, -1)"
            >
              -1
            </button>

            <button
              type="button"
              class="btn btn-sm btn-outline-success"
              @click="ajustarStock(p, 1)"
            >
              +1
            </button>

            <button
              type="button"
              class="btn btn-sm btn-outline-success"
              @click="ajustarStock(p, 5)"
            >
              +5
            </button>

            <button
              type="button"
              class="btn btn-sm btn-outline-success"
              @click="ajustarStock(p, 10)"
            >
              +10
            </button>
          </div>

          <div class="acciones">
            <button
              class="btn-editar"
              @click="editarProducto(p)"
            >
              Editar
            </button>

            <button
              class="btn-visibilidad"
              @click="toggleVisible(p)"
            >
              {{ p.activo ? 'Ocultar' : 'Mostrar' }}
            </button>

            <button
              class="btn-eliminar"
              :disabled="borrando === p.idProducto"
              @click="eliminarProducto(p.idProducto)"
            >
              {{ borrando === p.idProducto ? 'Eliminando...' : 'Eliminar' }}
            </button>
          </div>
        </div>
      </article>
    </div>

    <div
      v-if="editando"
      class="modal-fondo"
      @click.self="cerrarEdicion"
    >
      <div class="modal-card">
        <div class="modal-head">
          <div>
            <h3>Editar producto</h3>
            <p>Actualiza datos, stock, visibilidad e imágenes.</p>
          </div>

          <button
            type="button"
            class="btn-close"
            @click="cerrarEdicion"
          ></button>
        </div>

        <div class="row g-3">
          <div class="col-md-8">
            <label class="form-label">Nombre</label>
            <input
              v-model="productoEditando.nombre"
              class="form-control"
            />
          </div>

          <div class="col-md-4">
            <label class="form-label">Estado</label>
            <select
              v-model="productoEditando.activo"
              class="form-select"
            >
              <option :value="true">Visible</option>
              <option :value="false">Oculto</option>
            </select>
          </div>

          <div class="col-md-6">
            <label class="form-label">Precio</label>
            <input
              v-model.number="productoEditando.precio"
              type="number"
              min="0"
              step="0.01"
              class="form-control"
            />
          </div>

          <div class="col-md-6">
            <label class="form-label">Stock</label>
            <input
              v-model.number="productoEditando.stock"
              type="number"
              min="0"
              class="form-control"
            />
          </div>

          <div class="col-12">
            <label class="form-label">Descripción</label>
            <textarea
              v-model="productoEditando.descripcion"
              class="form-control"
              rows="4"
            ></textarea>
          </div>

          <div class="col-12">
            <label class="form-label">Especificaciones del producto</label>
            <textarea
              v-model="productoEditando.especificaciones"
              class="form-control"
              rows="4"
              placeholder="Material, medidas, peso, cuidados, contenido del paquete..."
            ></textarea>
          </div>

          <div class="col-md-6">
            <label class="form-label">Imagen principal</label>
            <input
              v-model="productoEditando.imagen"
              class="form-control"
              placeholder="https://..."
            />
          </div>

          <div class="col-md-6">
            <label class="form-label">Añadir imágenes desde PC</label>
            <label class="drop-zone image-drop-zone" @dragover.prevent @drop.prevent="soltarImagenesEdicion">
              <input
                type="file"
                multiple
                accept="image/png,image/jpeg,image/jpg,image/webp"
                @change="subirImagenesEdicion"
              />
              <span>Arrastra imágenes aquí o haz clic para añadirlas</span>
            </label>
          </div>

          <div class="col-12">
            <div class="imagenes-editor">
              <div class="imagenes-head">
                <strong>Galería / carrusel</strong>

                <button
                  type="button"
                  class="btn btn-sm btn-outline-success"
                  @click="agregarUrlImagen(productoEditando)"
                >
                  Añadir URL
                </button>
              </div>

              <div
                v-if="imagenesFormulario(productoEditando).length === 0"
                class="sin-imagenes"
              >
                Sin imágenes adicionales.
              </div>

              <div
                v-else
                class="imagenes-grid"
              >
                <div
                  v-for="img in imagenesFormulario(productoEditando)"
                  :key="img"
                  class="imagen-mini"
                >
                  <img :src="img" alt="Imagen producto" />

                  <button
                    type="button"
                    @click="quitarImagen(productoEditando, img)"
                  >
                    ×
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div class="modal-botones">
          <button
            class="btn-guardar"
            :disabled="guardando"
            @click="guardarEdicion"
          >
            {{ guardando ? 'Guardando...' : 'Guardar cambios' }}
          </button>

          <button
            class="btn-cancelar"
            @click="cerrarEdicion"
          >
            Cancelar
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gestion-store {
  min-height: 100vh;
  padding: 40px;
  background:
    radial-gradient(circle at top left, rgba(22, 163, 74, 0.13), transparent 28%),
    linear-gradient(135deg, #f4f7fa, #e8f5e9);
}

.cabecera {
  background: linear-gradient(135deg, #15803d, #22c55e);
  color: white;
  border-radius: 28px;
  padding: 34px;
  margin-bottom: 28px;
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  box-shadow: 0 18px 45px rgba(22, 163, 74, 0.24);
}

.kicker {
  display: inline-block;
  font-weight: 950;
  text-transform: uppercase;
  letter-spacing: 0.06em;
  font-size: 0.78rem;
  opacity: 0.9;
  margin-bottom: 8px;
}

.cabecera h1 {
  font-size: clamp(2rem, 4vw, 3.2rem);
  font-weight: 950;
  margin: 0 0 8px;
}

.cabecera p {
  margin: 0;
  max-width: 760px;
  opacity: 0.95;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 14px;
  margin-bottom: 24px;
}

.stat-card {
  background: white;
  border-radius: 22px;
  padding: 20px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.stat-card span {
  display: block;
  color: #667085;
  font-weight: 800;
  font-size: 0.88rem;
}

.stat-card strong {
  display: block;
  color: #15803d;
  font-size: 1.8rem;
  font-weight: 950;
  margin-top: 4px;
}

.stat-card.alerta strong {
  color: #b45309;
}

.stat-card.peligro strong {
  color: #b91c1c;
}

.stat-card.valor strong {
  font-size: 1.2rem;
}

.alertas-stock,
.comentarios-admin-card,
.formulario-card,
.toolbar-admin,
.empty-card {
  background: white;
  border-radius: 24px;
  padding: 24px;
  margin-bottom: 24px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.alertas-stock {
  border-left: 7px solid #f59e0b;
}

.alertas-stock h2,
.comentarios-admin-card h2,
.section-head h2 {
  font-weight: 950;
  color: #111827;
  margin: 0;
}

.alertas-stock p,
.comentarios-admin-card p {
  color: #667085;
}

.alertas-lista {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.alerta-chip {
  border-radius: 999px;
  padding: 8px 12px;
  font-weight: 900;
  font-size: 0.86rem;
}

.alerta-chip.poco {
  background: #fef3c7;
  color: #92400e;
}

.alerta-chip.agotado {
  background: #fee2e2;
  color: #991b1b;
}

.section-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 18px;
}

.btn-agregar {
  width: 100%;
  border: none;
  background: #16a34a;
  color: white;
  padding: 13px;
  border-radius: 14px;
  font-weight: 950;
  cursor: pointer;
}

.btn-agregar:disabled,
button:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.imagenes-editor {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 16px;
}

.imagenes-head {
  display: flex;
  justify-content: space-between;
  gap: 14px;
  align-items: center;
  margin-bottom: 12px;
}

.sin-imagenes {
  color: #667085;
  border: 1px dashed #cbd5d1;
  border-radius: 14px;
  padding: 16px;
  text-align: center;
}

.imagenes-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.imagen-mini {
  position: relative;
  width: 120px;
  height: 88px;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid #e4e7ec;
}

.imagen-mini img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.imagen-mini button {
  position: absolute;
  top: 5px;
  right: 5px;
  width: 26px;
  height: 26px;
  border: none;
  border-radius: 50%;
  background: rgba(185, 28, 28, 0.95);
  color: white;
  font-weight: 950;
}

.toolbar-admin {
  display: grid;
  grid-template-columns: 1fr 180px 210px;
  gap: 12px;
}

.empty-card {
  text-align: center;
  color: #667085;
}

.grid-productos {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(340px, 1fr));
  gap: 24px;
}

.producto-card {
  background: white;
  border-radius: 24px;
  overflow: hidden;
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.08);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  border: 1px solid transparent;
}

.producto-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 22px 46px rgba(15, 23, 42, 0.13);
}

.producto-card.advertencia {
  border-color: #f59e0b;
}

.producto-card.agotado {
  border-color: #dc2626;
}

.producto-media {
  position: relative;
  height: 245px;
  background: #eaf7ef;
}

.producto-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.carousel-controls {
  position: absolute;
  left: 12px;
  bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(15, 23, 42, 0.72);
  color: white;
  border-radius: 999px;
  padding: 6px 9px;
  font-weight: 900;
}

.carousel-controls button {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 50%;
  background: white;
  color: #15803d;
  font-weight: 950;
}

.stock-alert {
  position: absolute;
  right: 12px;
  top: 12px;
  border-radius: 999px;
  padding: 7px 12px;
  font-weight: 950;
  font-size: 0.8rem;
}

.stock-alert.ok {
  background: #dcfce7;
  color: #166534;
}

.stock-alert.poco {
  background: #fef3c7;
  color: #92400e;
}

.stock-alert.agotado {
  background: #fee2e2;
  color: #991b1b;
}

.contenido {
  padding: 20px;
}

.producto-title {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 10px;
}

.producto-title small {
  color: #667085;
  font-weight: 800;
}

.producto-title h3 {
  font-weight: 950;
  color: #111827;
  font-size: 1.25rem;
  margin: 2px 0 0;
}

.descripcion {
  color: #6b7280;
  min-height: 58px;
}

.specs-resumen{background:#f0fdf4;border:1px solid #bbf7d0;border-radius:14px;padding:10px;color:#166534;font-weight:750;margin:12px 0;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden}

.precio-stock {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  margin: 16px 0;
}

.precio {
  font-size: 1.35rem;
  font-weight: 950;
  color: #16a34a;
}

.stock {
  font-weight: 950;
  border-radius: 999px;
  padding: 7px 10px;
  font-size: 0.82rem;
}

.stock.ok {
  background: #dcfce7;
  color: #166534;
}

.stock.poco {
  background: #fef3c7;
  color: #92400e;
}

.stock.agotado {
  background: #fee2e2;
  color: #991b1b;
}

.estado {
  display: inline-block;
  padding: 7px 11px;
  border-radius: 999px;
  font-size: 0.8rem;
  font-weight: 950;
  white-space: nowrap;
}

.activo {
  background: #dcfce7;
  color: #166534;
}

.oculto {
  background: #fee2e2;
  color: #991b1b;
}

.stock-actions,
.acciones {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.stock-actions {
  margin-bottom: 14px;
}

.btn-editar,
.btn-eliminar,
.btn-guardar,
.btn-cancelar,
.btn-visibilidad {
  border: none;
  padding: 10px 14px;
  border-radius: 12px;
  color: white;
  font-weight: 950;
  cursor: pointer;
}

.btn-editar,
.btn-guardar {
  background: #2563eb;
}

.btn-visibilidad {
  background: #4b5563;
}

.btn-eliminar {
  background: #dc2626;
}

.btn-cancelar {
  background: #6b7280;
}

.modal-fondo {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.58);
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 22px;
  z-index: 3000;
}

.modal-card {
  background: white;
  padding: 26px;
  border-radius: 24px;
  width: min(920px, 100%);
  max-height: 92vh;
  overflow-y: auto;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.34);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  margin-bottom: 18px;
}

.modal-head h3 {
  color: #15803d;
  font-weight: 950;
  margin: 0;
}

.modal-head p {
  color: #667085;
  margin: 4px 0 0;
}

.modal-botones {
  display: flex;
  justify-content: end;
  gap: 10px;
  margin-top: 22px;
}

@media (max-width: 1100px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .toolbar-admin {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .gestion-store {
    padding: 22px;
  }

  .cabecera {
    flex-direction: column;
    align-items: flex-start;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }

  .grid-productos {
    grid-template-columns: 1fr;
  }

  .modal-botones {
    flex-direction: column;
  }

  .modal-botones button {
    width: 100%;
  }
}


.sin-comentarios-admin {
  border: 1px dashed #cbd5d1;
  border-radius: 16px;
  padding: 18px;
  color: #667085;
  text-align: center;
  background: #f8faf9;
}

.comentarios-admin-lista {
  display: grid;
  gap: 12px;
}

.comentario-admin-item {
  display: grid;
  grid-template-columns: 52px 1fr auto;
  gap: 14px;
  align-items: flex-start;
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 14px;
  background: #f8faf9;
}

.comentario-admin-avatar {
  width: 52px;
  height: 52px;
  border-radius: 999px;
  background: #dcfce7;
  display: grid;
  place-items: center;
  overflow: hidden;
  font-size: 1.5rem;
}

.comentario-admin-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.comentario-admin-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.comentario-admin-head strong,
.comentario-admin-head small {
  display: block;
}

.comentario-admin-head strong {
  font-weight: 950;
  color: #111827;
}

.comentario-admin-head small,
.comentario-admin-reacciones {
  color: #667085;
  font-weight: 800;
}

.comentario-admin-body p {
  margin: 8px 0;
  color: #374151;
  white-space: pre-wrap;
}

.comentario-admin-reacciones {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.comentario-delete {
  align-self: center;
}

.opiniones-admin-card{border-left:7px solid #16a34a}.opiniones-head{align-items:flex-start}.opiniones-filtros{display:grid;grid-template-columns:1fr 220px;gap:12px;margin-bottom:18px}.opiniones-layout-admin{display:grid;grid-template-columns:minmax(240px,340px) minmax(0,1fr);gap:18px;align-items:start;max-width:100%;overflow:hidden}.opiniones-productos-panel{display:grid;gap:12px;max-height:720px;overflow:auto;padding-right:4px}.opinion-producto-card{display:grid;grid-template-columns:74px 1fr;gap:12px;border:1px solid #e4e7ec;background:#f8faf9;border-radius:18px;padding:12px;cursor:pointer;transition:.15s}.opinion-producto-card:hover,.opinion-producto-card.active{border-color:#16a34a;background:#ecfdf3;box-shadow:0 10px 24px rgba(22,163,74,.12)}.opinion-producto-card img{width:74px;height:74px;border-radius:14px;object-fit:cover;background:#eaf7ef}.opinion-producto-card h3{font-size:1rem;font-weight:950;color:#111827;margin:0 0 4px}.opinion-producto-stars{display:flex;align-items:center;gap:8px;color:#f59e0b;font-weight:950}.opinion-producto-stars strong{color:#111827}.opinion-producto-card small{display:block;color:#667085;font-weight:800;margin-top:3px}.opiniones-detalle-panel{border:1px solid #e4e7ec;border-radius:22px;padding:18px;background:#fbfffd;min-height:360px;min-width:0;overflow:hidden}.opiniones-detalle-head{display:flex;justify-content:space-between;gap:14px;margin-bottom:14px;border-bottom:1px solid #e4e7ec;padding-bottom:14px}.opiniones-detalle-head h3{font-weight:950;color:#111827;margin:2px 0 4px}.opiniones-detalle-head p{margin:0;color:#667085;font-weight:800}.stars-admin-inline{color:#f59e0b;font-weight:950;margin-right:6px}.detalle-comentarios-lista{gap:14px;max-height:540px;overflow-y:auto;overflow-x:hidden;padding-right:6px;scrollbar-gutter:stable}.detalle-comentarios-lista::-webkit-scrollbar{width:9px}.detalle-comentarios-lista::-webkit-scrollbar-thumb{background:#bbf7d0;border-radius:999px}.detalle-comentarios-lista::-webkit-scrollbar-track{background:#f0fdf4;border-radius:999px}.comentario-admin-detalle{grid-template-columns:52px minmax(0,1fr);max-width:100%;overflow:hidden}.respuesta-admin-publicada{background:#f0fdf4;border:1px solid #bbf7d0;border-radius:16px;padding:12px;margin:10px 0}.respuesta-admin-publicada div{display:flex;justify-content:space-between;gap:10px;flex-wrap:wrap}.respuesta-admin-publicada strong{color:#166534;font-weight:950}.respuesta-admin-publicada small{color:#64748b;font-weight:800}.respuesta-admin-publicada p{color:#14532d;margin:6px 0 10px;white-space:pre-line}.respuesta-admin-botones{display:flex;gap:8px;flex-wrap:wrap}.respuesta-admin-label{font-weight:950;color:#166534;font-size:.9rem}.respuesta-admin-form{display:grid;gap:10px;margin-top:12px}.respuesta-admin-actions{display:flex;gap:10px;flex-wrap:wrap;justify-content:flex-end}@media(max-width:992px){.opiniones-layout-admin{grid-template-columns:1fr}.opiniones-filtros{grid-template-columns:1fr}.opiniones-productos-panel{max-height:none}.comentario-admin-detalle{grid-template-columns:1fr}.comentario-admin-avatar{margin-bottom:6px}}


.respuesta-editada-badge{display:inline-block;margin-left:8px;background:#e0f2fe;color:#075985;border:1px solid #bae6fd;border-radius:999px;padding:2px 8px;font-weight:900}.respuesta-editada-badge::before{content:"✎ ";}
.drop-zone{border:2px dashed #bde5ca;background:#f8faf9;border-radius:18px;padding:14px;display:grid;place-items:center;text-align:center;color:#198754;font-weight:900;cursor:pointer;transition:.2s}.drop-zone input{display:none}.drop-zone:hover{background:#eaf7ef;border-color:#198754}.image-drop-zone{min-height:58px}
</style>
