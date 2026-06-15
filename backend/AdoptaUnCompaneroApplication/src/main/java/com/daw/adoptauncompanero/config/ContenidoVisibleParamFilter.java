package com.daw.adoptauncompanero.config;

import java.io.IOException;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Refuerzo para formularios y multipart: los textos visibles enviados en crear,
 * editar o responder también se bloquean si contienen obscenidades o código.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class ContenidoVisibleParamFilter extends OncePerRequestFilter {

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
            "(<\\s*/?\\s*[a-zA-Z][^>]*>)|(<\\s*script)|(javascript\\s*:)|" +
                    "(data\\s*:\\s*text/html)|(on[a-zA-Z]+\\s*=)|(\\{\\{)|(%3c)|(%3e)|" +
                    "(\\b(eval|alert|prompt|confirm)\\s*\\()|" +
                    "(\\b(drop|truncate|alter)\\s+table\\b)|(\\bunion\\s+select\\b)|" +
                    "(\\bselect\\s+.+\\s+from\\b)|(--\\s)|(/\\*)|(\\*/)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.DOTALL
    );

    private static final Set<String> CAMPOS_TECNICOS = Set.of(
            "password", "contrasena", "contraseña", "token", "jwt", "authorization", "refreshtoken",
            "email", "correo", "telefono", "teléfono", "movil", "móvil", "dni", "nif",
            "url", "uri", "link", "imagen", "imagenes", "foto", "avatar", "archivo", "file", "files",
            "adjunto", "base64", "pdf", "documento", "contenttype", "mimetype", "nombrearchivo",
            "id", "idusuario", "idproducto", "idcomentario", "idmensaje", "idespecialista", "idanimal",
            "fecha", "hora", "estado", "rol", "roles", "tipo", "stock", "precio", "cantidad", "total"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (esMutacion(request) && esFormulario(request)) {
            String error = validarParametros(request);
            if (error != null) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write("{\"mensaje\":\"" + escapar(error) + "\",\"error\":\"" + escapar(error) + "\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean esMutacion(HttpServletRequest request) {
        String m = request.getMethod();
        return "POST".equalsIgnoreCase(m) || "PUT".equalsIgnoreCase(m) || "PATCH".equalsIgnoreCase(m);
    }

    private boolean esFormulario(HttpServletRequest request) {
        String ct = String.valueOf(request.getContentType()).toLowerCase(Locale.ROOT);
        return ct.contains("multipart/form-data") || ct.contains("application/x-www-form-urlencoded");
    }

    private String validarParametros(HttpServletRequest request) {
        try {
            for (var entry : request.getParameterMap().entrySet()) {
                String campo = entry.getKey();
                if (ignorarCampo(campo)) continue;
                String[] valores = entry.getValue();
                if (valores == null) continue;
                for (String valor : valores) {
                    String error = validarTexto(campo, valor);
                    if (error != null) return error;
                }
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private static String validarTexto(String campo, String texto) {
        if (texto == null || texto.isBlank()) return null;
        String limpio = texto.trim();
        String normalizado = normalizar(limpio);
        if (PALABRAS_OBSCENAS.matcher(normalizado).find()) {
            return "No se puede guardar: el campo '" + etiqueta(campo) + "' contiene palabras no permitidas. Cámbialo antes de continuar.";
        }
        if (PATRONES_PELIGROSOS.matcher(limpio).find() || PATRONES_PELIGROSOS.matcher(normalizado).find()) {
            return "No se puede guardar: el campo '" + etiqueta(campo) + "' contiene código o caracteres peligrosos. Cámbialo antes de continuar.";
        }
        return null;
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

    private static String normalizar(String texto) {
        return Normalizer.normalize(String.valueOf(texto), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private static String etiqueta(String campo) {
        return campo == null || campo.isBlank() ? "contenido" : campo.replace('_', ' ');
    }

    private static String escapar(String texto) {
        return String.valueOf(texto).replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
