# Mejoras de estabilidad aplicadas

Este paquete mantiene todas las funcionalidades existentes y añade una capa ligera de estabilización:

- Endpoint `/api/health` para comprobar backend y conexión con base de datos.
- Respuestas de error homogéneas para que el frontend muestre mensajes claros sin trazas internas.
- Logs JWT sensibles movidos a `debug`, evitando ruido y datos internos en consola normal.
- Timeouts de API en frontend para que las pantallas no queden colgadas si el backend tarda.
- `VITE_API_BASE_URL` soportado en frontend para cambiar backend sin tocar código.

## Checklist rápido después de arrancar

1. Backend: abrir `http://localhost:8080/api/health`.
2. Frontend: abrir `http://localhost:5173`.
3. Probar login admin, cliente y especialista.
4. Probar Comunidad: general, privado y soporte.
5. Probar solicitud de adopción: cuestionario, aceptación manual, PDF firmado e historial.
6. Probar citas: especialista visible/oculto, reserva, cancelación y calendario.
7. Probar Store: detalle, comentario, valoración y respuesta admin.
