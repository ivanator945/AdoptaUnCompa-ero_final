import api from './api'

export const authService = {
  async login(email, password) {
    const response = await api.post('/api/auth/login', {
      email,
      password
    })

    const token =
      response.data?.token ||
      response.data?.jwt ||
      response.data?.accessToken

    if (!token) {
      throw new Error('Token no recibido desde el backend')
    }

    const roles = Array.isArray(response.data?.roles)
      ? response.data.roles
      : []

    const rol =
      response.data?.rol ||
      (roles.includes('ROLE_ADMIN') ? 'ADMIN' : 'CLIENTE')

    const authData = {
      autenticado: true,
      email: response.data?.email || email,
      rol,
      roles,
      token
    }

    sessionStorage.setItem('token', token)
    sessionStorage.setItem('adopta-auth', JSON.stringify(authData))

    localStorage.removeItem('token')
    localStorage.removeItem('adopta-auth')

    return authData
  },

  async logout() {
    sessionStorage.removeItem('token')
    sessionStorage.removeItem('adopta-auth')
    localStorage.removeItem('token')
    localStorage.removeItem('adopta-auth')

    return {
      ok: true
    }
  },

  async registrar(nombre, email, password, telefono, direccion) {
    return api.post('/api/registro', {
      nombre,
      email,
      password,
      telefono,
      direccion
    })
  },

  async miSesion() {
    return api.get('/api/me')
  }
}
