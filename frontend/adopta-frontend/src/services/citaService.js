import api from './api'

const BASE = '/api/citas'

const citaService = {
  async listar() {
    return api.get(BASE)
  },

  async listarMias() {
    return api.get(`${BASE}/mias`)
  },

  async especialistas() {
    return api.get(`${BASE}/especialistas`)
  },

  async listarEspecialistas() {
    return this.especialistas()
  },

  async solicitarVeterinaria(data) {
    return api.post(`${BASE}/cliente`, data)
  },

  async disponibilidadEspecialista(idEspecialista, inicio = '', opciones = {}) {
    const params = new URLSearchParams()
    if (inicio) params.set('inicio', inicio)
    if (opciones.publico) params.set('publico', 'true')
    const query = params.toString() ? `?${params.toString()}` : ''
    return api.get(`${BASE}/especialistas/${idEspecialista}/disponibilidad${query}`)
  },

  async listarMisCitasEspecialista() {
    return api.get(`${BASE}/especialista/mias`)
  },

  async listarBloqueosEspecialista() {
    return api.get(`${BASE}/especialista/bloqueos`)
  },

  async crearBloqueoEspecialista(data) {
    return api.post(`${BASE}/especialista/bloqueos`, data)
  },

  async eliminarBloqueoEspecialista(idBloqueo) {
    return api.delete(`${BASE}/especialista/bloqueos/${idBloqueo}`)
  },

  async desbloquearFranjaEspecialista(data) {
    return api.post(`${BASE}/especialista/bloqueos/desbloquear`, data)
  },

  async cambiarEstadoEspecialista(idCita, estado, observaciones = '', extra = {}) {
    return api.put(`${BASE}/especialista/${idCita}/estado`, { estado, observaciones, ...extra })
  },

  async cancelarCitaCliente(idCita, motivo) {
    return api.put(`${BASE}/mias/${idCita}/cancelar`, { motivo })
  },

  async crear(data) {
    return api.post(BASE, data)
  },

  async actualizar(idCita, data) {
    return api.put(`${BASE}/${idCita}`, data)
  },

  async eliminar(idCita) {
    return api.delete(`${BASE}/${idCita}`)
  },

  async cambiarEstado(idCita, estado) {
    return api.put(`${BASE}/${idCita}`, {
      estado
    })
  },

  async borrar(idCita) {
    return this.eliminar(idCita)
  },

  async listarCitas() {
    return this.listar()
  },

  async crearCita(data) {
    return this.crear(data)
  },

  async actualizarCita(idCita, data) {
    return this.actualizar(idCita, data)
  }
}

export { citaService }
export default citaService
