export const paisesTelefono = [
  { codigo: 'ES', nombre: 'España', prefijo: '+34', ejemplo: '612 345 678' },
  { codigo: 'PT', nombre: 'Portugal', prefijo: '+351', ejemplo: '912 345 678' },
  { codigo: 'FR', nombre: 'Francia', prefijo: '+33', ejemplo: '6 12 34 56 78' },
  { codigo: 'IT', nombre: 'Italia', prefijo: '+39', ejemplo: '312 345 6789' },
  { codigo: 'DE', nombre: 'Alemania', prefijo: '+49', ejemplo: '1512 3456789' },
  { codigo: 'GB', nombre: 'Reino Unido', prefijo: '+44', ejemplo: '7400 123456' },
  { codigo: 'IE', nombre: 'Irlanda', prefijo: '+353', ejemplo: '85 123 4567' },
  { codigo: 'BE', nombre: 'Bélgica', prefijo: '+32', ejemplo: '470 12 34 56' },
  { codigo: 'NL', nombre: 'Países Bajos', prefijo: '+31', ejemplo: '6 12345678' },
  { codigo: 'CH', nombre: 'Suiza', prefijo: '+41', ejemplo: '78 123 45 67' },
  { codigo: 'US', nombre: 'Estados Unidos', prefijo: '+1', ejemplo: '202 555 0145' },
  { codigo: 'MX', nombre: 'México', prefijo: '+52', ejemplo: '55 1234 5678' },
  { codigo: 'AR', nombre: 'Argentina', prefijo: '+54', ejemplo: '9 11 2345 6789' },
  { codigo: 'CO', nombre: 'Colombia', prefijo: '+57', ejemplo: '300 123 4567' },
  { codigo: 'PE', nombre: 'Perú', prefijo: '+51', ejemplo: '912 345 678' },
  { codigo: 'CL', nombre: 'Chile', prefijo: '+56', ejemplo: '9 1234 5678' },
  { codigo: 'EC', nombre: 'Ecuador', prefijo: '+593', ejemplo: '99 123 4567' },
  { codigo: 'VE', nombre: 'Venezuela', prefijo: '+58', ejemplo: '412 1234567' },
  { codigo: 'MA', nombre: 'Marruecos', prefijo: '+212', ejemplo: '612 345678' }
]

export function limpiarNumeroTelefono(valor = '') {
  return String(valor || '')
    .replace(/[^0-9 ]/g, '')
    .replace(/\s+/g, ' ')
    .trim()
}

export function construirTelefono(prefijo, numero) {
  const limpio = limpiarNumeroTelefono(numero)

  if (!limpio) {
    return ''
  }

  return `${prefijo} ${limpio}`.trim()
}

export function separarTelefono(valor = '') {
  const texto = String(valor || '').trim()

  if (!texto) {
    return {
      prefijo: '+34',
      numero: ''
    }
  }

  const pais = paisesTelefono
    .slice()
    .sort((a, b) => b.prefijo.length - a.prefijo.length)
    .find((p) => texto.startsWith(p.prefijo))

  if (!pais) {
    return {
      prefijo: '+34',
      numero: limpiarNumeroTelefono(texto)
    }
  }

  return {
    prefijo: pais.prefijo,
    numero: limpiarNumeroTelefono(texto.slice(pais.prefijo.length))
  }
}
