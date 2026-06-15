import api from './api'

export default {
  createPedido(pedido) {
    return api.post('/pedidos', pedido)
  },

  getMisPedidos() {
    return api.get('/pedidos/mis-pedidos')
  }
}