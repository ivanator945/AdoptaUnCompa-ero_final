import api from './api'

function obtenerIdAnimal(valor) {
  if (valor === null || valor === undefined) {
    throw new Error('ID de animal no válido')
  }

  if (typeof valor === 'object') {
    const id =
      valor.idAnimal ||
      valor.id_animal ||
      valor.id ||
      valor.animal?.idAnimal ||
      valor.animal?.id

    if (!id) {
      throw new Error('El objeto animal no tiene idAnimal')
    }

    return Number(id)
  }

  return Number(valor)
}

export const animalService = {
  /**
   * Compatible con dos formas de uso:
   * - listarPaginado({ page, size, sort })
   * - listarPaginado(page, size, sort)
   */
  listarPaginado(pageOrParams = {}, size = 8, sort = 'idAnimal') {
    let params

    if (typeof pageOrParams === 'object' && pageOrParams !== null) {
      params = pageOrParams
    } else {
      params = {
        page: Number(pageOrParams || 0),
        size: Number(size || 8),
        sort
      }
    }

    return api.get('/api/animales', {
      params
    })
  },

  listar(params = {}) {
    return this.listarPaginado(params)
  },

  listarTodos(params = {}) {
    return this.listarPaginado(params)
  },

  listarEspecies() {
    return api.get('/api/animales/especies')
  },

  buscar(params = {}) {
    return api.get('/api/animales/buscar', {
      params
    })
  },

  buscarConFiltros(params = {}) {
    return this.buscar(params)
  },

  obtener(idAnimal) {
    const id = obtenerIdAnimal(idAnimal)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de animal no válido')
    }

    return api.get(`/api/animales/${id}`)
  },

  obtenerPorId(idAnimal) {
    return this.obtener(idAnimal)
  },

  detalle(idAnimal) {
    return this.obtener(idAnimal)
  },

  insertar(data) {
    return api.post('/api/animales', data)
  },

  crear(data) {
    return this.insertar(data)
  },

  actualizar(idAnimal, data) {
    const id = obtenerIdAnimal(idAnimal)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de animal no válido')
    }

    return api.put(`/api/animales/${id}`, data)
  },

  editar(idAnimal, data) {
    return this.actualizar(idAnimal, data)
  },

  borrar(idAnimal) {
    const id = obtenerIdAnimal(idAnimal)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de animal no válido')
    }

    return api.delete(`/api/animales/${id}`)
  },

  eliminar(idAnimal) {
    return this.borrar(idAnimal)
  },

  listarImagenes(idAnimal) {
    const id = obtenerIdAnimal(idAnimal)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de animal no válido')
    }

    return api.get(`/api/animales/${id}/imagenes`)
  },

  subirImagenes(idAnimal, archivos) {
    const id = obtenerIdAnimal(idAnimal)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de animal no válido')
    }

    const lista = Array.isArray(archivos) ? archivos : Array.from(archivos || [])

    if (lista.length === 0) {
      throw new Error('Debes seleccionar al menos una imagen')
    }

    const formData = new FormData()

    lista.forEach((archivo) => {
      formData.append('archivos', archivo)
    })

    return api.post(`/api/animales/${id}/imagenes`, formData)
  },

  subirImagen(idAnimal, archivo) {
    return this.subirImagenes(idAnimal, [archivo])
  },

  borrarImagen(idImagen) {
    if (!idImagen || Number.isNaN(Number(idImagen))) {
      throw new Error('ID de imagen no válido')
    }

    return api.delete(`/api/animales/imagenes/${Number(idImagen)}`)
  }
}

export default animalService