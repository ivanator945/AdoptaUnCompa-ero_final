package com.daw.adoptauncompanero.config;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.text.Normalizer;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Barrera global para contenido visible enviado por la API.
 *
 * Importante: no censura ni modifica el texto. Si detecta palabras obscenas,
 * HTML/script o patrones típicos de inyección, bloquea la operación con 400 para
 * obligar al usuario/admin a corregir el contenido antes de guardar, crear,
 * editar o responder.
 */
@ControllerAdvice
public class ContenidoVisibleSecurityAdvice extends RequestBodyAdviceAdapter {

    private static final Pattern PALABRAS_OBSCENAS = Pattern.compile(
            "(^|[^\\p{L}])(" +
                    "puta|puto|putas|putos|mierda|gilipollas|imbecil|imbécil|" +
                    "idiota|subnormal|cabron|cabrón|cabrona|zorra|maricon|maricón|" +
                    "retrasado|retrasada|tonto|tonta|coño|joder|polla|pendejo|pendeja|" +
                    "cabrone?s|culero|culera|hijoputa|hijo de puta" +
                    ")([^\\p{L}]|$)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Pattern PATRONES_PELIGROSOS = Pattern.compile(
            "(<\\s*/?\\s*[a-zA-Z][^>]*>)|" +
            "(<\\s*script)|" +
            "(javascript\\s*:)|" +
            "(data\\s*:\\s*text/html)|" +
            "(on[a-zA-Z]+\\s*=)|" +
            "(\\{\\{)|" +
            "(%3c)|(%3e)|" +
            "(\\b(eval|alert|prompt|confirm)\\s*\\()|" +
            "(\\b(drop|truncate|alter)\\s+table\\b)|" +
            "(\\bunion\\s+select\\b)|" +
            "(\\bselect\\s+.+\\s+from\\b)|" +
            "(--\\s)|(/\\*)|(\\*/)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL
    );

    private static final Set<String> CAMPOS_TECNICOS = Set.of(
            "password", "contrasena", "contraseña", "token", "jwt", "authorization", "refreshToken",
            "email", "correo", "telefono", "teléfono", "movil", "móvil", "dni", "nif",
            "url", "uri", "link", "imagen", "imagenes", "foto", "avatar", "archivo", "file", "files",
            "adjunto", "base64", "pdf", "documento", "contentType", "mimeType", "nombreArchivo",
            "id", "idUsuario", "idProducto", "idComentario", "idMensaje", "idEspecialista", "idAnimal",
            "fecha", "hora", "estado", "rol", "roles", "tipo", "stock", "precio", "cantidad", "total"
    );

    @Override
    public boolean supports(MethodParameter methodParameter, Type targetType,
            Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage inputMessage, MethodParameter parameter,
            Type targetType, Class<? extends HttpMessageConverter<?>> converterType) {
        if (rutaForoConCensuraPorRol()) {
            return body;
        }
        validarObjeto(body, "contenido", new IdentityHashMap<>());
        return body;
    }

    /**
     * Los chats de clientes/visitantes se censuran en su controlador, pero los
     * perfiles profesionales (admin, veterinario y especialista) se bloquean allí
     * antes de guardar. Saltamos aquí solo esas rutas para poder distinguir roles.
     */
    private boolean rutaForoConCensuraPorRol() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null || attrs.getRequest() == null) return false;
            String method = String.valueOf(attrs.getRequest().getMethod()).toUpperCase(Locale.ROOT);
            String path = String.valueOf(attrs.getRequest().getRequestURI());
            if (!("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method))) return false;

            return path.equals("/api/foro/general")
                    || path.equals("/api/foro/soporte")
                    || path.matches("/api/foro/privado/\\d+")
                    || path.matches("/api/foro/mensajes/\\d+");
        } catch (Exception e) {
            return false;
        }
    }

    private void validarObjeto(Object value, String campo, IdentityHashMap<Object, Boolean> visitados) {
        if (value == null) return;

        if (value instanceof CharSequence texto) {
            validarTextoVisible(campo, texto.toString());
            return;
        }

        if (value instanceof Number || value instanceof Boolean || value instanceof Enum<?>) return;

        Class<?> clazz = value.getClass();

        if (clazz.isArray()) {
            int length = Array.getLength(value);
            for (int i = 0; i < length; i++) {
                validarObjeto(Array.get(value, i), campo, visitados);
            }
            return;
        }

        if (value instanceof Collection<?> collection) {
            for (Object item : collection) validarObjeto(item, campo, visitados);
            return;
        }

        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (ignorarCampo(key)) continue;
                validarObjeto(entry.getValue(), key, visitados);
            }
            return;
        }

        if (clazz.getName().startsWith("java.") || clazz.getName().startsWith("org.springframework.")) return;
        if (visitados.containsKey(value)) return;
        visitados.put(value, Boolean.TRUE);

        Class<?> actual = clazz;
        while (actual != null && actual != Object.class) {
            for (Field field : actual.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())) continue;
                if (ignorarCampo(field.getName())) continue;
                try {
                    field.setAccessible(true);
                    validarObjeto(field.get(value), field.getName(), visitados);
                } catch (Exception ignored) {
                    // Si no se puede leer un campo interno, no interrumpimos la petición.
                }
            }
            actual = actual.getSuperclass();
        }
    }

    private static boolean ignorarCampo(String campo) {
        String c = normalizar(campo).replaceAll("[^a-z0-9]", "");
        if (c.isBlank()) return true;
        if (CAMPOS_TECNICOS.contains(campo) || CAMPOS_TECNICOS.contains(c)) return true;
        return c.contains("password") || c.contains("token") || c.contains("email") ||
                c.contains("telefono") || c.contains("imagen") || c.contains("foto") ||
                c.contains("avatar") || c.contains("archivo") || c.contains("base64") ||
                c.endsWith("url") || c.contains("pdf") || c.startsWith("id");
    }

    private static void validarTextoVisible(String campo, String texto) {
        if (texto == null || texto.isBlank()) return;
        String limpio = texto.trim();
        String normalizado = normalizar(limpio);

        if (PALABRAS_OBSCENAS.matcher(normalizado).find()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede guardar: el campo '" + etiqueta(campo) + "' contiene palabras no permitidas. Cámbialo antes de continuar."
            );
        }

        if (PATRONES_PELIGROSOS.matcher(limpio).find() || PATRONES_PELIGROSOS.matcher(normalizado).find()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede guardar: el campo '" + etiqueta(campo) + "' contiene código o caracteres peligrosos. Cámbialo antes de continuar."
            );
        }
    }

    private static String normalizar(String texto) {
        String n = Normalizer.normalize(String.valueOf(texto), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        return n;
    }

    private static String etiqueta(String campo) {
        if (campo == null || campo.isBlank()) return "contenido";
        return campo.replace('_', ' ');
    }
}
