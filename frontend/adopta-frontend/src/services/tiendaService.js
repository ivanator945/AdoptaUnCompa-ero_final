import api from './api'

const BASE = '/api/tienda'

const tiendaService = {
  // =====================================================
  // PRODUCTOS TIENDA
  // =====================================================

  async productos() {
    return api.get(`${BASE}/productos`)
  },

  async obtenerProductos() {
    return this.productos()
  },

  async listarProductos() {
    return this.productos()
  },

  async obtenerProducto(idProducto) {
    return api.get(`${BASE}/productos/${Number(idProducto)}`)
  },

  async detalleProducto(idProducto) {
    return this.obtenerProducto(idProducto)
  },

  async comentariosProducto(idProducto) {
    return api.get(`${BASE}/productos/${Number(idProducto)}/comentarios`)
  },

  async comentarProducto(idProducto, payload) {
    return api.post(`${BASE}/productos/${Number(idProducto)}/comentarios`, payload)
  },

  async reaccionarComentario(idComentario, reaccion, visitanteKey = '') {
    return api.post(`${BASE}/productos/comentarios/${Number(idComentario)}/reacciones`, {
      reaccion,
      visitanteKey
    })
  },

  async valorarProducto(idProducto, estrellas) {
    return api.post(`${BASE}/productos/${Number(idProducto)}/valoracion`, {
      estrellas: Number(estrellas)
    })
  },

  async listarComentariosAdmin() {
    return api.get(`${BASE}/admin/comentarios`)
  },

  async responderComentarioAdmin(idComentario, respuesta) {
    return api.put(`${BASE}/admin/comentarios/${Number(idComentario)}/respuesta`, { respuesta })
  },

  async eliminarRespuestaComentarioAdmin(idComentario) {
    return api.delete(`${BASE}/admin/comentarios/${Number(idComentario)}/respuesta`)
  },

  async eliminarComentarioAdmin(idComentario) {
    return api.delete(`${BASE}/admin/comentarios/${Number(idComentario)}`)
  },

  // =====================================================
  // PEDIDOS CLIENTE
  // =====================================================

  async crearPedido(items) {
    return api.post(`${BASE}/pedidos`, {
      items
    })
  },

  async comprar(items) {
    return this.crearPedido(items)
  },

  async misPedidos() {
    return api.get(`${BASE}/mis-pedidos`)
  },

  async listarMisPedidos() {
    return this.misPedidos()
  },

  // =====================================================
  // COMPATIBILIDAD CON VISTAS ANTIGUAS
  // =====================================================

  async realizarPedido(items) {
    return this.crearPedido(items)
  },

  async confirmarPedido(items) {
    return this.crearPedido(items)
  }
}

export { tiendaService }
export default tiendaService