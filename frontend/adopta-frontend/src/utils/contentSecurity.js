const PALABRAS_OBSCENAS = [
  'puta', 'puto', 'putas', 'putos', 'mierda', 'gilipollas', 'imbecil', 'imbécil',
  'idiota', 'subnormal', 'cabron', 'cabrón', 'cabrona', 'zorra', 'maricon', 'maricón',
  'retrasado', 'retrasada', 'tonto', 'tonta', 'coño', 'joder', 'polla', 'pendejo', 'pendeja',
  'culero', 'culera', 'hijoputa', 'hijo de puta'
]

const CAMPOS_TECNICOS = [
  'password', 'contrasena', 'contraseña', 'token', 'jwt', 'authorization', 'refreshToken',
  'email', 'correo', 'telefono', 'teléfono', 'movil', 'móvil', 'dni', 'nif',
  'url', 'uri', 'link', 'imagen', 'imagenes', 'foto', 'avatar', 'archivo', 'file', 'files',
  'adjunto', 'base64', 'pdf', 'documento', 'contentType', 'mimeType', 'nombreArchivo',
  'id', 'idUsuario', 'idProducto', 'idComentario', 'idMensaje', 'idEspecialista', 'idAnimal',
  'fecha', 'hora', 'estado', 'rol', 'roles', 'tipo', 'stock', 'precio', 'cantidad', 'total'
]

const normalizar = (value = '') => String(value)
  .normalize('NFD')
  .replace(/[\u0300-\u036f]/g, '')
  .toLowerCase()

const campoTecnico = (campo = '') => {
  const raw = String(campo || '')
  const c = normalizar(raw).replace(/[^a-z0-9]/g, '')

  if (!c) return true
  if (CAMPOS_TECNICOS.includes(raw) || CAMPOS_TECNICOS.includes(c)) return true

  return c.includes('password') ||
    c.includes('token') ||
    c.includes('email') ||
    c.includes('telefono') ||
    c.includes('imagen') ||
    c.includes('foto') ||
    c.includes('avatar') ||
    c.includes('archivo') ||
    c.includes('base64') ||
    c.endsWith('url') ||
    c.includes('pdf') ||
    c.startsWith('id')
}

const patronesPeligrosos = [
  /<\s*\/?\s*[a-zA-Z][^>]*>/i,
  /<\s*script/i,
  /javascript\s*:/i,
  /data\s*:\s*text\/html/i,
  /on[a-zA-Z]+\s*=/i,
  /\{\{/,
  /%3c|%3e/i,
  /\b(eval|alert|prompt|confirm)\s*\(/i,
  /\b(drop|truncate|alter)\s+table\b/i,
  /\bunion\s+select\b/i,
  /\bselect\s+.+\s+from\b/i,
  /--\s|\/\*|\*\//
]

const palabraRegex = (palabra) => new RegExp(`(^|[^\\p{L}])${palabra.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}([^\\p{L}]|$)`, 'iu')

const validarTexto = (texto, campo) => {
  if (texto == null || String(texto).trim() === '') return null

  const original = String(texto)
  const norm = normalizar(original)

  if (PALABRAS_OBSCENAS.some((p) => palabraRegex(normalizar(p)).test(norm))) {
    return `No se puede guardar: el campo "${campo || 'contenido'}" contiene palabras no permitidas. Cámbialo antes de continuar.`
  }

  if (patronesPeligrosos.some((re) => re.test(original) || re.test(norm))) {
    return `No se puede guardar: el campo "${campo || 'contenido'}" contiene código o caracteres peligrosos. Cámbialo antes de continuar.`
  }

  return null
}

const recorrer = (valor, campo = 'contenido', visitados = new WeakSet()) => {
  if (valor == null) return null

  if (typeof valor === 'string') {
    return validarTexto(valor, campo)
  }

  if (typeof valor === 'number' || typeof valor === 'boolean') return null

  if (typeof File !== 'undefined' && valor instanceof File) return null
  if (typeof Blob !== 'undefined' && valor instanceof Blob) return null
  if (typeof FormData !== 'undefined' && valor instanceof FormData) {
    for (const [key, item] of valor.entries()) {
      if (campoTecnico(key)) continue
      if (typeof File !== 'undefined' && item instanceof File) continue
      if (typeof Blob !== 'undefined' && item instanceof Blob) continue
      const error = recorrer(item, key, visitados)
      if (error) return error
    }
    return null
  }

  if (Array.isArray(valor)) {
    for (const item of valor) {
      const error = recorrer(item, campo, visitados)
      if (error) return error
    }
    return null
  }

  if (typeof valor === 'object') {
    if (visitados.has(valor)) return null
    visitados.add(valor)

    for (const [key, item] of Object.entries(valor)) {
      if (campoTecnico(key)) continue
      const error = recorrer(item, key, visitados)
      if (error) return error
    }
  }

  return null
}

export function validarContenidoVisible(payload) {
  return recorrer(payload)
}

export function crearErrorContenidoSeguro(mensaje) {
  const error = new Error(mensaje)
  error.mensajeSeguro = mensaje
  error.response = {
    status: 400,
    data: {
      mensaje,
      error: mensaje,
      message: mensaje
    }
  }
  return error
}
