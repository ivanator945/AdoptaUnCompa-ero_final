package com.daw.adoptauncompanero.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final DetallesUsuarioService userDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            DetallesUsuarioService userDetailsService
    ) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    private static final List<String> RUTAS_PUBLICAS_GET = List.of(
            "/api/noticias",
            "/api/animales",
            "/api/imagenes",
            "/api/imagenes-animales",
            "/api/productos",
            "/api/tienda/productos",
            "/api/donaciones/meta",
            "/api/donaciones/destacadas",
            "/api/especialistas",
            "/api/foro/general",
            "/api/foro/me",
            "/api/foro/soporte",
            "/uploads"
    );

    private boolean esRutaPublica(
            HttpServletRequest request
    ) {
        String metodo = request.getMethod();
        String path = request.getServletPath();

        if ("OPTIONS".equalsIgnoreCase(metodo)) {
            return true;
        }

        if (path == null) {
            return false;
        }

        if (
                path.startsWith("/api/auth") ||
                path.startsWith("/chat") ||
                path.startsWith("/chat-ws") ||
                path.equals("/api/registro") ||
                path.equals("/") ||
                path.equals("/home") ||
                path.equals("/login") ||
                path.equals("/registro")
        ) {
            return true;
        }

        if (!"GET".equalsIgnoreCase(metodo)) {
            if ("POST".equalsIgnoreCase(metodo) && (
                    path.equals("/api/foro/general") ||
                    path.equals("/api/foro/upload") ||
                    path.equals("/api/foro/soporte") ||
                    path.equals("/api/foro/visitantes/validar") ||
                    path.matches("/api/foro/mensajes/\\d+/votar") ||
                    path.matches("/api/foro/mensajes/\\d+/reaccion")
            )) {
                return true;
            }
            if ("PUT".equalsIgnoreCase(metodo) && (
                    path.matches("/api/foro/mensajes/\\d+/reportar") ||
                    path.matches("/api/foro/mensajes/\\d+")
            )) {
                return true;
            }
            if ("DELETE".equalsIgnoreCase(metodo) && path.matches("/api/foro/mensajes/\\d+")) {
                return true;
            }
            return false;
        }

        /*
         * /api/noticias/admin NO es público.
         * Debe pasar por el filtro JWT para cargar ROLE_ADMIN.
         */
        if (
                path.equals("/api/noticias/admin") ||
                path.equals("/api/especialistas/admin") ||
                path.startsWith("/api/especialistas/admin/")
        ) {
            return false;
        }

        for (String ruta : RUTAS_PUBLICAS_GET) {
            if (
                    path.equals(ruta) ||
                    path.startsWith(ruta + "/")
            ) {
                return true;
            }
        }

        return false;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getServletPath();
        String metodo = request.getMethod();

        String authHeader = request.getHeader("Authorization");

        /*
         * Las rutas públicas se pueden abrir sin token.
         * Si viene Authorization, lo procesamos para que /api/foro/me, Comunidad
         * y soporte reconozcan al usuario logeado, sin romper visitantes.
         */
        if (esRutaPublica(request) && (authHeader == null || !authHeader.startsWith("Bearer "))) {
            log.debug("JWT ignorado en ruta pública {} {}", metodo, path);

            filterChain.doFilter(request, response);
            return;
        }

        log.debug("JWT filter entrando {} {} authHeader={}", metodo, path, authHeader != null);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        try {
            String email = jwtService.extractUsername(token);

            log.debug("JWT recibido {} {} email={}", metodo, path, email);

            if (
                    email != null &&
                    SecurityContextHolder.getContext().getAuthentication() == null
            ) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(email);

                boolean valido = jwtService.isValid(token, userDetails);

                log.debug("JWT válido: {}", valido);

                if (valido) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,
                                    null,
                                    userDetails.getAuthorities()
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );

                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    log.debug("JWT OK usuario={} roles={} ruta={} {}", email, userDetails.getAuthorities(), metodo, path);
                }
            }

        } catch (Exception e) {
            /*
             * No respondemos 401 desde aquí.
             * Dejamos que Spring Security decida según SecurityConfig.
             */
            log.debug("JWT no autenticado {} {} clase={} motivo={}", metodo, path, e.getClass().getName(), e.getMessage());

            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}