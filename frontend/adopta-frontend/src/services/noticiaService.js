import api from './api'

function obtenerIdNoticia(valor) {
  if (valor === null || valor === undefined) {
    throw new Error('ID de noticia no válido')
  }

  if (typeof valor === 'object') {
    const id =
      valor.idNoticia ||
      valor.id_noticia ||
      valor.id ||
      valor.noticia?.idNoticia ||
      valor.noticia?.id

    if (!id) {
      throw new Error('El objeto noticia no tiene ID válido')
    }

    return Number(id)
  }

  return Number(valor)
}

export const noticiaService = {
  listarPublicadas() {
    return api.get('/api/noticias')
  },

  listar() {
    return this.listarPublicadas()
  },

  listarTodas() {
    return this.listarPublicadas()
  },

  destacadas(cantidad = 5) {
    return api.get('/api/noticias/destacadas', {
      params: { cantidad }
    })
  },

  listarDestacadas(cantidad = 5) {
    return this.destacadas(cantidad)
  },

  async obtener(idNoticia) {
    const id = obtenerIdNoticia(idNoticia)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de noticia no válido')
    }

    try {
      return await api.get(`/api/noticias/${id}`)
    } catch (e) {
      /*
       * Fallback por si el backend antiguo todavía no tiene detalle.
       */
      const resp = await this.listarPublicadas()
      const lista = Array.isArray(resp.data) ? resp.data : []

      const encontrada = lista.find((n) => {
        return Number(n.idNoticia || n.id_noticia || n.id) === id
      })

      if (!encontrada) {
        throw e
      }

      return {
        data: encontrada
      }
    }
  },

  obtenerPorId(idNoticia) {
    return this.obtener(idNoticia)
  },

  detalle(idNoticia) {
    return this.obtener(idNoticia)
  },

  listarAdmin() {
    return api.get('/api/noticias/admin')
  },

  crear(data) {
    return api.post('/api/noticias', data)
  },

  actualizar(idNoticia, data) {
    const id = obtenerIdNoticia(idNoticia)
    return api.put(`/api/noticias/${id}`, data)
  },

  borrar(idNoticia) {
    const id = obtenerIdNoticia(idNoticia)
    return api.delete(`/api/noticias/${id}`)
  },

  publicar(idNoticia, publicada = true) {
    const id = obtenerIdNoticia(idNoticia)

    return api.put(`/api/noticias/${id}/publicar`, {
      publicada
    })
  },

  destacar(idNoticia, destacada = true) {
    const id = obtenerIdNoticia(idNoticia)

    return api.put(`/api/noticias/${id}/destacar`, {
      destacada
    })
  },

  subirImagen(archivo) {
    if (!archivo) {
      throw new Error('Debes seleccionar una imagen')
    }

    const formData = new FormData()
    formData.append('archivo', archivo)

    return api.post('/api/noticias/upload-imagen', formData)
  }
}

export default noticiaService