import api from './api'

function obtenerIdSolicitud(valor) {
  if (valor === null || valor === undefined) {
    throw new Error('ID de solicitud no válido')
  }

  if (typeof valor === 'object') {
    const id =
      valor.idSolicitud ||
      valor.id_solicitud ||
      valor.id ||
      valor.solicitud?.idSolicitud ||
      valor.solicitud?.id

    if (!id) {
      // Log desactivado para no mostrar datos internos en consola
      throw new Error('El objeto solicitud no tiene idSolicitud')
    }

    return id
  }

  return valor
}

function obtenerIdAnimalSolicitud(solicitud) {
  return (
    solicitud?.idAnimal ||
    solicitud?.id_animal ||
    solicitud?.animal?.idAnimal ||
    solicitud?.animal?.id ||
    solicitud?.idAnimalSolicitado ||
    null
  )
}

function obtenerEstadoSolicitud(solicitud) {
  return String(
    solicitud?.estado ||
    solicitud?.nombreEstado ||
    solicitud?.estadoSolicitud ||
    solicitud?.estado?.nombre ||
    ''
  ).toUpperCase()
}

function esSolicitudActiva(solicitud) {
  /*
   * Flujo profesional de adopción: si el cliente ya tuvo una solicitud para
   * este animal, aunque acabara rechazada/cancelada/finalizada, no debe volver
   * a abrir el mismo proceso. Debe probar con otro animal.
   */
  return Boolean(solicitud)
}

function crearErrorDuplicada(solicitudExistente = null) {
  const error = new Error(
    'Ya existe una solicitud anterior para este animal. Si fue rechazada o cancelada, debes probar con otro animal.'
  )

  error.codigo = 'SOLICITUD_DUPLICADA'
  error.solicitud = solicitudExistente
  error.response = {
    status: 409,
    data: {
      ok: false,
      codigo: 'SOLICITUD_DUPLICADA',
      mensaje:
        'Ya existe una solicitud anterior para este animal. Revisa el historial o prueba con otro animal.',
      solicitud: solicitudExistente
    }
  }

  return error
}

export const solicitudService = {
  async iniciar(idAnimal, comentarios = '') {
    const id = Number(idAnimal)

    if (!id || Number.isNaN(id)) {
      throw new Error('ID de animal no válido')
    }

    /*
     * Comprobación previa en frontend:
     * evita llamada duplicada si el usuario ya tiene solicitud activa.
     * El backend también debe seguir bloqueándolo por seguridad.
     */
    const duplicada = await this.comprobarDuplicada(id)

    if (duplicada.existe) {
      throw crearErrorDuplicada(duplicada.solicitud)
    }

    return api.post('/api/solicitudes', {
      idAnimal: id,
      comentarios
    })
  },

  async comprobarDuplicada(idAnimal) {
    try {
      const id = Number(idAnimal)
      const resp = await this.listarMisSolicitudes()

      const solicitudes = Array.isArray(resp.data)
        ? resp.data
        : []

      const solicitud = solicitudes.find((s) => {
        const idAnimalSolicitud = Number(obtenerIdAnimalSolicitud(s))

        return (
          idAnimalSolicitud === id &&
          esSolicitudActiva(s)
        )
      })

      return {
        existe: Boolean(solicitud),
        solicitud: solicitud || null
      }
    } catch (e) {
      /*
       * Si falla la comprobación previa, NO bloqueamos aquí.
       * Dejamos que el backend decida.
       */
      return {
        existe: false,
        solicitud: null
      }
    }
  },

  async listarMisSolicitudes() {
    return api.get('/api/solicitudes/mias')
  },

  async listarMias() {
    return this.listarMisSolicitudes()
  },

  async historial(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.get(`/api/solicitudes/${id}/historial`)
  },

  async cancelar(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.delete(`/api/solicitudes/${id}`)
  },

  async listarAdmin() {
    return api.get('/api/solicitudes')
  },

  async listarTodas() {
    return this.listarAdmin()
  },

  async cambiarEstado(idSolicitud, idEstadoNuevo, comentarioAdmin = '') {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.put(`/api/solicitudes/${id}/estado`, {
      idEstadoNuevo,
      comentarioAdmin
    })
  },

  async descargarPdf(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.get(`/api/solicitudes/${id}/pdf`, {
      responseType: 'blob'
    })
  },

  async enviarPdf(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.post(`/api/solicitudes/${id}/enviar-pdf`)
  },

  async enviarCuestionario(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.post(`/api/solicitudes/${id}/cuestionario/enviar`)
  },

  async obtenerCuestionario(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.get(`/api/solicitudes/${id}/cuestionario`)
  },

  async obtenerResultadoCuestionario(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.get(`/api/solicitudes/${id}/cuestionario/admin`)
  },

  async responderCuestionario(idSolicitud, respuestas) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.post(`/api/solicitudes/${id}/cuestionario/responder`, { respuestas })
  },

  async generarPdf(idSolicitud) {
    return this.enviarPdf(idSolicitud)
  },

  async subirPdfFirmado(idSolicitud, archivo) {
    const id = obtenerIdSolicitud(idSolicitud)

    if (!archivo) {
      throw new Error('Debes seleccionar un archivo PDF')
    }

    const formData = new FormData()
    formData.append('archivo', archivo)

    return api.post(`/api/solicitudes/${id}/pdf-firmado`, formData)
  },

  async documentosEnviados() {
    return api.get('/api/solicitudes/documentos/enviados')
  },

  async documentosRecibidos() {
    return api.get('/api/solicitudes/documentos/recibidos')
  },

  async descargarPdfFirmado(idSolicitud) {
    const id = obtenerIdSolicitud(idSolicitud)

    return api.get(`/api/solicitudes/${id}/pdf-firmado`, {
      responseType: 'blob'
    })
  }
}

export default solicitudService
