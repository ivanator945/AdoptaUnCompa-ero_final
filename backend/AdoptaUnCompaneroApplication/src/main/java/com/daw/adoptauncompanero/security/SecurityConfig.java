package com.daw.adoptauncompanero.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final DetallesUsuarioService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthFilter;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;

    public SecurityConfig(
            DetallesUsuarioService userDetailsService,
            JwtAuthenticationFilter jwtAuthFilter,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint
    ) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthFilter = jwtAuthFilter;
        this.jwtAuthenticationEntryPoint = jwtAuthenticationEntryPoint;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();

        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());

        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http
    ) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                /*
                 * Usa el CorsConfig que ya tienes en:
                 * com.daw.adoptauncompanero.config.CorsConfig
                 */
                .cors(cors -> {})

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .exceptionHandling(ex ->
                        ex.authenticationEntryPoint(jwtAuthenticationEntryPoint)
                )

                .authorizeHttpRequests(auth -> auth

                        // =====================================================
                        // PREFLIGHT CORS
                        // =====================================================
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // =====================================================
                        // AUTH PUBLICO
                        // =====================================================
                        .requestMatchers(
                                "/",
                                "/home",
                                "/login",
                                "/registro",
                                "/api/auth/login",
                                "/api/auth/**",
                                "/chat/**",
                                "/chat-ws/**"
                        ).permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/registro").permitAll()

                        // =====================================================
                        // ARCHIVOS PUBLICOS
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()

                        // =====================================================
                        // ANIMALES PUBLICOS EN GET
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/animales").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/animales/").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/animales/**").permitAll()

                        // =====================================================
                        // IMAGENES PUBLICAS EN GET
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/imagenes-animales/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/imagenes/**").permitAll()

                        // =====================================================
                        // ESPECIALISTAS PUBLICOS / ADMIN
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/especialistas/admin")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/especialistas/admin/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/especialistas/admin/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/especialistas/admin/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/especialistas").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/especialistas/").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/especialistas/*").permitAll()

                        // =====================================================
                        // NOTICIAS
                        // Admin protegido, detalle publico.
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/noticias/admin")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/noticias").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/noticias/").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/noticias/destacadas").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/noticias/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/noticias/**").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/noticias/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/noticias/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/noticias/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/noticias/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // PRODUCTOS / STORE
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/productos/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tienda/productos").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tienda/productos/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tienda/productos/*/comentarios").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tienda/productos/comentarios/*/reacciones").permitAll()


                        .requestMatchers(HttpMethod.POST, "/api/productos/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/productos/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/productos/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // ANIMALES ADMIN
                        // =====================================================
                        .requestMatchers(HttpMethod.POST, "/api/animales/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/animales/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/animales/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/animales/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // IMAGENES ADMIN
                        // =====================================================
                        .requestMatchers(HttpMethod.POST, "/api/imagenes-animales/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/imagenes-animales/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/imagenes/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.DELETE, "/api/imagenes/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // TIENDA / PEDIDOS
                        // =====================================================
                        .requestMatchers(HttpMethod.POST, "/api/tienda/pedidos")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/tienda/mis-pedidos")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/tienda/pedidos/mios")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/tienda/pedidos/admin")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/tienda/pedidos/*/estado")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers("/api/tienda/admin/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // CITAS
                        // =====================================================
                        .requestMatchers("/api/citas/**")
                        .authenticated()

                        // =====================================================
                        // SOLICITUDES ADOPCION
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/solicitudes/mias")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/solicitudes/*/historial")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/solicitudes/*/pdf")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST, "/api/solicitudes")
                        .authenticated()

                        .requestMatchers(HttpMethod.DELETE, "/api/solicitudes/*")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST, "/api/solicitudes/*/pdf-firmado")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/solicitudes")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/solicitudes/*/estado")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/solicitudes/*/enviar-pdf")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/solicitudes/documentos/enviados")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/solicitudes/documentos/recibidos")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/solicitudes/*/pdf-firmado")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // USUARIOS ADMIN
                        // =====================================================
                        .requestMatchers("/api/usuarios/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // ESTADISTICAS ADMIN
                        // =====================================================
                        .requestMatchers("/api/estadisticas/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // DONACIONES
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/donaciones/meta")
                        .permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/donaciones/destacadas")
                        .permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/donaciones/admin")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // Crear donaciones es publico: clientes y visitantes pueden donar.
                        // Si el cliente envia JWT, se asocia a su usuario; si no, se guarda como visitante con email.
                        .requestMatchers(HttpMethod.POST, "/api/donaciones")
                        .permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/donaciones/por-email")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/donaciones/mis-donaciones")
                        .authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/donaciones/mias")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST, "/api/donaciones/*/reenviar-justificante")
                        .authenticated()


                        // =====================================================
                        // COMUNIDAD / FORO
                        // =====================================================
                        .requestMatchers(HttpMethod.GET, "/api/foro/general").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/foro/general").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/foro/upload").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/foro/visitantes/validar").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/foro/mensajes/*/reportar").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/foro/mensajes/*/votar").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/foro/mensajes/*/reaccion").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/foro/mensajes/*").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/api/foro/mensajes/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/foro/soporte").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/foro/soporte").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/foro/me").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/api/foro/perfil").authenticated()

                        .requestMatchers(HttpMethod.GET, "/api/foro/usuarios").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/foro/privado/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/foro/privado/**").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/foro/privado/**").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/foro/privado/**").authenticated()

                        .requestMatchers("/api/foro/admin/**")
                        .hasAnyAuthority("ROLE_ADMIN", "ADMIN")

                        // =====================================================
                        // FAVORITOS
                        // =====================================================
                        .requestMatchers("/api/citas/especialista/**")
                        .hasAnyAuthority("ROLE_ESPECIALISTA", "ESPECIALISTA", "ROLE_ADMIN", "ADMIN")

                        .requestMatchers("/api/favoritos/**")
                        .authenticated()

                        // =====================================================
                        // ASISTENTE IA
                        // =====================================================
                        .requestMatchers("/api/asistente/**")
                        .authenticated()

                        // =====================================================
                        // SESION / USUARIO ACTUAL
                        // =====================================================
                        .requestMatchers("/api/me")
                        .authenticated()

                        // =====================================================
                        // RESTO API
                        // =====================================================
                        .requestMatchers("/api/**")
                        .authenticated()

                        .anyRequest()
                        .authenticated()
                )

                .formLogin(form -> form.disable())
                .logout(logout -> logout.disable());

        http.authenticationProvider(authenticationProvider());

        http.addFilterBefore(
                jwtAuthFilter,
                UsernamePasswordAuthenticationFilter.class
        );

        return http.build();
    }
}