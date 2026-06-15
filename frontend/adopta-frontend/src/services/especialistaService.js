import api from './api'

const BASE = '/api/especialistas'

function obtenerId(valor) {
  if (valor === null || valor === undefined) {
    throw new Error('ID de especialista no válido')
  }

  if (typeof valor === 'object') {
    const id =
      valor.idEspecialista ||
      valor.id_especialista ||
      valor.id ||
      valor.especialista?.idEspecialista ||
      valor.especialista?.id

    if (!id) {
      throw new Error('El objeto especialista no tiene ID válido')
    }

    return Number(id)
  }

  return Number(valor)
}

export const especialistaService = {
  listarPublicos() {
    return api.get(BASE)
  },

  listar() {
    return this.listarPublicos()
  },

  obtener(idEspecialista) {
    return api.get(`${BASE}/${obtenerId(idEspecialista)}`)
  },

  listarAdmin() {
    return api.get(`${BASE}/admin`)
  },

  crear(data) {
    return api.post(`${BASE}/admin`, data)
  },

  actualizar(idEspecialista, data) {
    return api.put(`${BASE}/admin/${obtenerId(idEspecialista)}`, data)
  },

  borrar(idEspecialista) {
    return api.delete(`${BASE}/admin/${obtenerId(idEspecialista)}`)
  },

  cambiarVisible(idEspecialista, visible) {
    return api.put(`${BASE}/admin/${obtenerId(idEspecialista)}/visible`, {
      visible: Boolean(visible)
    })
  },

  cambiarActivo(idEspecialista, activo) {
    return api.put(`${BASE}/admin/${obtenerId(idEspecialista)}/activo`, {
      activo: Boolean(activo)
    })
  },

  subirImagen(archivo) {
    if (!archivo) {
      throw new Error('Debes seleccionar una imagen')
    }

    const formData = new FormData()
    formData.append('archivo', archivo)

    return api.post(`${BASE}/admin/upload-imagen`, formData)
  }
}

export default especialistaService
