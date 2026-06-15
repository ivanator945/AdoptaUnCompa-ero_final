import api from './api'

export const asistenteService = {
  async enviarMensaje(mensaje, idConversacion = null, contexto = 'GENERAL') {
    return api.post('/api/asistente/mensaje', {
      idConversacion,
      mensaje,
      contexto
    })
  }
}