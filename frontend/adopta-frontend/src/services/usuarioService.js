import api from './api'

const BASE = '/api/usuarios'

const usuarioService = {
  async actualizarMisDatos(nombre, telefono, direccion) {
    return api.put('/api/me', { nombre, telefono, direccion })
  },

  async actualizarDatos(idUsuario, nombre, telefono, direccion) {
    return this.actualizarMisDatos(nombre, telefono, direccion)
  },

  listar() { return api.get(BASE) },
  detalle(idUsuario) { return api.get(`${BASE}/${Number(idUsuario)}`) },
  crearEspecialista(data) { return api.post(`${BASE}/especialistas`, data) },
  editarEspecialista(idUsuario, data) { return api.put(`${BASE}/especialistas/${Number(idUsuario)}`, data) },
  eliminar(idUsuario) { return api.delete(`${BASE}/${Number(idUsuario)}`) },
  borrar(idUsuario) { return this.eliminar(idUsuario) },
  listarUsuarios() { return this.listar() },
  eliminarUsuario(idUsuario) { return this.eliminar(idUsuario) }
}

export { usuarioService }
export default usuarioService
