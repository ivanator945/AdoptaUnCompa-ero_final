import api from './api'

const productoService = {
  obtenerProductos() {
    return api.get('/api/productos')
  },

  obtenerProducto(id) {
    return api.get(`/api/productos/${id}`)
  },

  crearProducto(data) {
    return api.post('/api/productos', data)
  },

  actualizarProducto(id, data) {
    return api.put(`/api/productos/${id}`, data)
  },

  eliminarProducto(id) {
    return api.delete(`/api/productos/${id}`)
  },

  // Productos para la tienda nueva
  obtenerProductosTienda() {
    return api.get('/api/tienda/productos')
  }
}

export default productoService