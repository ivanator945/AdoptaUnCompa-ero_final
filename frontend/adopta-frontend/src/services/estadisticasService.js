import api from './api'

const estadisticasService = {
  dashboard() {
    return api.get('/api/estadisticas/dashboard')
  }
}

export default estadisticasService