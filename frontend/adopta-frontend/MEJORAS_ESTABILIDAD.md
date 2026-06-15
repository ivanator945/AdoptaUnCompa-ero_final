# Mejoras de estabilidad aplicadas

- La API usa `VITE_API_BASE_URL` si existe; por defecto sigue usando `http://localhost:8080`.
- Se añadió timeout de 15 segundos a las peticiones para evitar pantallas bloqueadas.
- Los errores de red y timeout se normalizan en `error.mensajeSeguro`.
- Se mantiene la validación de contenido visible antes de crear/editar/responder.

Ejemplo `.env` opcional:

```env
VITE_API_BASE_URL=http://localhost:8080
```
