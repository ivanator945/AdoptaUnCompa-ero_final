import api from './api'

export const donacionService = {
  meta() {
    return api.get('/api/donaciones/meta')
  },

  destacadas(limite = 6) {
    return api.get('/api/donaciones/destacadas', {
      params: { limite }
    })
  },

  crear(data) {
    return api.post('/api/donaciones', data)
  },

  donar(cantidad, mensaje = '', metodoPago = 'DONACION_LOCAL', visitante = {}) {
    return this.crear({
      cantidad: Number(cantidad),
      mensaje,
      metodoPago,
      nombreVisitante: visitante.nombreVisitante || visitante.nombre || '',
      emailVisitante: visitante.emailVisitante || visitante.email || ''
    })
  },

  misDonaciones() {
    return api.get('/api/donaciones/mis-donaciones')
  },

  listarMias() {
    return this.misDonaciones()
  },

  reenviarJustificante(idDonacion) {
    return api.post(`/api/donaciones/${Number(idDonacion)}/reenviar-justificante`)
  },

  admin() {
    return api.get('/api/donaciones/admin')
  }
}

export default donacionService
