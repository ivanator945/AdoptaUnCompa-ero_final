package com.daw.adoptauncompanero.servicio.impl;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.adoptauncompanero.dtos.AsistenteAccionDTO;
import com.daw.adoptauncompanero.dtos.AsistenteMensajeRequest;
import com.daw.adoptauncompanero.dtos.AsistenteMensajeResponse;
import com.daw.adoptauncompanero.servicio.interfaces.AsistenteService;
import com.daw.adoptauncompanero.servicio.interfaces.OpenAiChatService;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AsistenteServiceImpl implements AsistenteService {

    private final JdbcTemplate jdbcTemplate;
    private final OpenAiChatService openAiChatService;
    private final ObjectMapper objectMapper;

    public AsistenteServiceImpl(
            JdbcTemplate jdbcTemplate,
            OpenAiChatService openAiChatService,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.openAiChatService = openAiChatService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public AsistenteMensajeResponse procesarMensaje(
            String emailUsuario,
            AsistenteMensajeRequest request
    ) {
        UsuarioContexto usuario = obtenerUsuario(emailUsuario);

        String mensajeUsuario = request.getMensaje() == null
                ? ""
                : request.getMensaje().trim();

        String mensajeNormalizado = normalizar(mensajeUsuario);

        String intencion = detectarIntencion(mensajeNormalizado, usuario.admin());

        Long idConversacion = obtenerOCrearConversacion(
                request.getIdConversacion(),
                usuario.idUsuario(),
                contextoSeguro(request.getContexto(), usuario.admin())
        );

        guardarMensaje(
                idConversacion,
                "USUARIO",
                mensajeUsuario,
                intencion,
                convertirJsonSeguro(Map.of(
                        "usuario", usuario.email(),
                        "intencion", intencion
                ))
        );

        Map<String, Object> contexto = construirContexto(
                usuario,
                intencion
        );

        List<AsistenteAccionDTO> acciones = construirAcciones(
                intencion,
                usuario
        );

        String respuesta;

        if ("fuera_de_alcance".equals(intencion)) {
            respuesta = respuestaFueraDeAlcance(usuario);
        } else if (openAiChatService.disponible()) {
            respuesta = generarConChatGpt(
                    usuario,
                    mensajeUsuario,
                    intencion,
                    contexto
            );
        } else {
            respuesta = generarRespuestaFallback(
                    usuario,
                    intencion,
                    contexto
            );
        }

        guardarMensaje(
                idConversacion,
                "ASISTENTE",
                respuesta,
                intencion,
                convertirJsonSeguro(contexto)
        );

        return new AsistenteMensajeResponse(
                idConversacion,
                respuesta,
                intencion,
                contexto,
                acciones
        );
    }

    // =====================================================
    // CHATGPT REAL CON CONTEXTO SEGURO
    // =====================================================

    private String generarConChatGpt(
            UsuarioContexto usuario,
            String mensajeUsuario,
            String intencion,
            Map<String, Object> contexto
    ) {
        String systemPrompt = """
                Eres Compi, el asistente oficial de Adopta un Compañero.

                Reglas obligatorias:
                - Responde siempre en español.
                - Solo puedes ayudar con la web Adopta un Compañero.
                - Temas permitidos: adopciones, solicitudes, PDFs, documentos firmados, pedidos, donaciones, favoritos, catálogo de animales disponibles y administración si el usuario es ADMIN.
                - No inventes datos.
                - Usa solo el contexto proporcionado por el backend.
                - No reveles datos de otros usuarios.
                - No menciones contraseñas, tokens, claves ni información sensible.
                - Si el usuario pide algo fuera del proyecto, dile amablemente que no estás preparado para eso y recomiéndale opciones disponibles.
                - Si el usuario quiere adoptar, donar, descargar PDF o gestionar algo, guía hacia los botones/rutas disponibles.
                - No ejecutes acciones destructivas directamente. Solo informa y guía.
                - Si el usuario no es admin, no des información administrativa.
                - Si el usuario es admin, puedes ayudar a gestionar solicitudes, animales, documentos, pedidos, donaciones y usuarios.
                """;

        String userPrompt = """
                Usuario autenticado:
                Nombre: %s
                Email: %s
                Es admin: %s

                Intención detectada:
                %s

                Pregunta del usuario:
                %s

                Contexto seguro consultado desde la base de datos:
                %s

                Responde como asistente profesional de la aplicación.
                """.formatted(
                usuario.nombre(),
                usuario.email(),
                usuario.admin(),
                intencion,
                mensajeUsuario,
                convertirJsonSeguro(contexto)
        );

        try {
            return openAiChatService.generarRespuesta(systemPrompt, userPrompt);
        } catch (Exception e) {
            System.err.println("OpenAI falló. Fallback local: " + e.getMessage());
            return generarRespuestaFallback(usuario, intencion, contexto);
        }
    }

    // =====================================================
    // CONTEXTO SEGURO POR USUARIO
    // =====================================================

    private Map<String, Object> construirContexto(
            UsuarioContexto usuario,
            String intencion
    ) {
        Map<String, Object> contexto = new LinkedHashMap<>();

        contexto.put("usuarioActual", Map.of(
                "idUsuario", usuario.idUsuario(),
                "nombre", usuario.nombre(),
                "email", usuario.email(),
                "admin", usuario.admin()
        ));

        contexto.put("resumenPersonal", resumenPersonal(usuario.idUsuario()));

        switch (intencion) {
            case "consultar_pedidos" -> contexto.put(
                    "pedidosDelUsuario",
                    consultarPedidosUsuario(usuario.idUsuario())
            );

            case "consultar_solicitudes" -> contexto.put(
                    "solicitudesDelUsuario",
                    consultarSolicitudesUsuario(usuario.idUsuario())
            );

            case "consultar_documentos" -> contexto.put(
                    "documentosDelUsuario",
                    consultarDocumentosUsuario(usuario.idUsuario())
            );

            case "consultar_donaciones" -> contexto.put(
                    "donacionesDelUsuario",
                    consultarDonacionesUsuario(usuario.idUsuario())
            );

            case "consultar_favoritos" -> contexto.put(
                    "favoritosDelUsuario",
                    consultarFavoritosUsuario(usuario.idUsuario())
            );

            case "consultar_animales" -> contexto.put(
                    "animalesDisponibles",
                    consultarAnimalesDisponibles()
            );

            case "resumen_admin",
                 "admin_solicitudes",
                 "admin_documentos",
                 "admin_donaciones",
                 "admin_pedidos",
                 "admin_animales",
                 "admin_usuarios" -> {
                if (usuario.admin()) {
                    contexto.put("admin", construirContextoAdmin(intencion));
                } else {
                    contexto.put("error", "El usuario no tiene permisos de administrador");
                }
            }

            case "ayuda_general" -> {
                contexto.put("solicitudesRecientes", consultarSolicitudesUsuario(usuario.idUsuario()));
                contexto.put("pedidosRecientes", consultarPedidosUsuario(usuario.idUsuario()));
                contexto.put("documentosRecientes", consultarDocumentosUsuario(usuario.idUsuario()));
                contexto.put("animalesDisponibles", consultarAnimalesDisponibles());
            }

            case "fuera_de_alcance" -> contexto.put(
                    "opcionesDisponibles",
                    List.of(
                            "Consultar solicitudes",
                            "Consultar pedidos",
                            "Consultar PDFs",
                            "Consultar donaciones",
                            "Ver catálogo de animales",
                            "Ver favoritos"
                    )
            );

            default -> contexto.put("info", "Sin contexto específico");
        }

        return contexto;
    }

    private Map<String, Object> resumenPersonal(Integer idUsuario) {
        Map<String, Object> resumen = new LinkedHashMap<>();

        resumen.put("solicitudes", queryInt("""
                SELECT COUNT(*)
                FROM solicitudes_adopcion
                WHERE id_usuario = ?
                """, idUsuario));

        resumen.put("pedidos", queryInt("""
                SELECT COUNT(*)
                FROM pedidos
                WHERE id_usuario = ?
                """, idUsuario));

        resumen.put("donaciones", queryInt("""
                SELECT COUNT(*)
                FROM donaciones
                WHERE id_usuario = ?
                """, idUsuario));

        resumen.put("favoritos", queryInt("""
                SELECT COUNT(*)
                FROM favoritos
                WHERE id_usuario = ?
                """, idUsuario));

        resumen.put("documentosPendientes", queryInt("""
                SELECT COUNT(*)
                FROM solicitudes_adopcion s
                LEFT JOIN documentos_adopcion d ON d.id_solicitud = s.id_solicitud
                WHERE s.id_usuario = ?
                  AND (
                        d.id_documento IS NULL
                        OR d.estado_documento = 'PENDIENTE_FIRMA'
                  )
                """, idUsuario));

        return resumen;
    }

    private List<Map<String, Object>> consultarPedidosUsuario(Integer idUsuario) {
        return jdbcTemplate.queryForList("""
                SELECT id_pedido, fecha, total, estado
                FROM pedidos
                WHERE id_usuario = ?
                ORDER BY fecha DESC
                LIMIT 5
                """, idUsuario);
    }

    private List<Map<String, Object>> consultarSolicitudesUsuario(Integer idUsuario) {
        return jdbcTemplate.queryForList("""
                SELECT
                    s.id_solicitud,
                    s.fecha_solicitud,
                    s.comentarios,
                    a.id_animal,
                    a.nombre AS animal,
                    a.especie,
                    e.nombre AS estado
                FROM solicitudes_adopcion s
                JOIN animales a ON a.id_animal = s.id_animal
                JOIN estados_solicitud e ON e.id_estado = s.id_estado
                WHERE s.id_usuario = ?
                ORDER BY s.fecha_solicitud DESC
                LIMIT 5
                """, idUsuario);
    }

    private List<Map<String, Object>> consultarDocumentosUsuario(Integer idUsuario) {
        return jdbcTemplate.queryForList("""
                SELECT
                    s.id_solicitud,
                    a.nombre AS animal,
                    d.estado_documento,
                    d.fecha_envio,
                    d.fecha_recepcion,
                    d.pdf_original,
                    d.pdf_firmado
                FROM solicitudes_adopcion s
                JOIN animales a ON a.id_animal = s.id_animal
                LEFT JOIN documentos_adopcion d ON d.id_solicitud = s.id_solicitud
                WHERE s.id_usuario = ?
                ORDER BY s.fecha_solicitud DESC
                LIMIT 5
                """, idUsuario);
    }

    private List<Map<String, Object>> consultarDonacionesUsuario(Integer idUsuario) {
        return jdbcTemplate.queryForList("""
                SELECT id_donacion, cantidad, mensaje, fecha, estado, metodo_pago
                FROM donaciones
                WHERE id_usuario = ?
                ORDER BY fecha DESC
                LIMIT 5
                """, idUsuario);
    }

    private List<Map<String, Object>> consultarFavoritosUsuario(Integer idUsuario) {
        return jdbcTemplate.queryForList("""
                SELECT
                    a.id_animal,
                    a.nombre,
                    a.especie,
                    a.edad,
                    a.tamano,
                    a.estado,
                    f.fecha_favorito
                FROM favoritos f
                JOIN animales a ON a.id_animal = f.id_animal
                WHERE f.id_usuario = ?
                ORDER BY f.fecha_favorito DESC
                LIMIT 5
                """, idUsuario);
    }

    private List<Map<String, Object>> consultarAnimalesDisponibles() {
        return jdbcTemplate.queryForList("""
                SELECT id_animal, nombre, especie, edad, tamano, personalidad, estado
                FROM animales
                WHERE estado = 'DISPONIBLE'
                ORDER BY fecha_alta DESC
                LIMIT 8
                """);
    }

    // =====================================================
    // CONTEXTO ADMIN
    // =====================================================

    private Map<String, Object> construirContextoAdmin(String intencion) {
        Map<String, Object> admin = new LinkedHashMap<>();

        admin.put("resumen", resumenAdmin());

        switch (intencion) {
            case "admin_solicitudes" -> admin.put("solicitudesRecientes", jdbcTemplate.queryForList("""
                    SELECT
                        s.id_solicitud,
                        s.fecha_solicitud,
                        u.nombre AS usuario,
                        u.email,
                        a.nombre AS animal,
                        e.nombre AS estado
                    FROM solicitudes_adopcion s
                    JOIN usuarios u ON u.id_usuario = s.id_usuario
                    JOIN animales a ON a.id_animal = s.id_animal
                    JOIN estados_solicitud e ON e.id_estado = s.id_estado
                    ORDER BY s.fecha_solicitud DESC
                    LIMIT 10
                    """));

            case "admin_documentos" -> admin.put("documentos", jdbcTemplate.queryForList("""
                    SELECT
                        d.id_documento,
                        d.id_solicitud,
                        u.nombre AS usuario,
                        u.email,
                        a.nombre AS animal,
                        d.estado_documento,
                        d.fecha_envio,
                        d.fecha_recepcion
                    FROM documentos_adopcion d
                    JOIN solicitudes_adopcion s ON s.id_solicitud = d.id_solicitud
                    JOIN usuarios u ON u.id_usuario = s.id_usuario
                    JOIN animales a ON a.id_animal = s.id_animal
                    ORDER BY d.fecha_envio DESC
                    LIMIT 10
                    """));

            case "admin_donaciones" -> admin.put("donacionesRecientes", jdbcTemplate.queryForList("""
                    SELECT
                        d.id_donacion,
                        d.cantidad,
                        d.fecha,
                        d.estado,
                        d.metodo_pago,
                        u.nombre AS usuario,
                        u.email
                    FROM donaciones d
                    JOIN usuarios u ON u.id_usuario = d.id_usuario
                    ORDER BY d.fecha DESC
                    LIMIT 10
                    """));

            case "admin_pedidos" -> admin.put("pedidosRecientes", jdbcTemplate.queryForList("""
                    SELECT
                        p.id_pedido,
                        p.fecha,
                        p.total,
                        p.estado,
                        u.nombre AS usuario,
                        u.email
                    FROM pedidos p
                    JOIN usuarios u ON u.id_usuario = p.id_usuario
                    ORDER BY p.fecha DESC
                    LIMIT 10
                    """));

            case "admin_animales" -> admin.put("animales", jdbcTemplate.queryForList("""
                    SELECT id_animal, nombre, especie, edad, estado
                    FROM animales
                    ORDER BY fecha_alta DESC
                    LIMIT 10
                    """));

            case "admin_usuarios" -> admin.put("usuariosRecientes", jdbcTemplate.queryForList("""
                    SELECT id_usuario, nombre, email, telefono, fecha_registro
                    FROM usuarios
                    ORDER BY fecha_registro DESC
                    LIMIT 10
                    """));

            default -> {
                admin.put("solicitudesPendientes", queryInt("""
                        SELECT COUNT(*)
                        FROM solicitudes_adopcion s
                        JOIN estados_solicitud e ON e.id_estado = s.id_estado
                        WHERE e.nombre = 'EN_REVISION'
                        """));

                admin.put("documentosPendientes", queryInt("""
                        SELECT COUNT(*)
                        FROM documentos_adopcion
                        WHERE estado_documento = 'PENDIENTE_FIRMA'
                        """));
            }
        }

        return admin;
    }

    private Map<String, Object> resumenAdmin() {
        Map<String, Object> resumen = new LinkedHashMap<>();

        resumen.put("usuarios", queryInt("SELECT COUNT(*) FROM usuarios"));
        resumen.put("animales", queryInt("SELECT COUNT(*) FROM animales"));
        resumen.put("solicitudes", queryInt("SELECT COUNT(*) FROM solicitudes_adopcion"));
        resumen.put("pedidos", queryInt("SELECT COUNT(*) FROM pedidos"));
        resumen.put("donaciones", queryInt("SELECT COUNT(*) FROM donaciones"));
        resumen.put("documentos", queryInt("SELECT COUNT(*) FROM documentos_adopcion"));

        resumen.put("solicitudesEnRevision", queryInt("""
                SELECT COUNT(*)
                FROM solicitudes_adopcion s
                JOIN estados_solicitud e ON e.id_estado = s.id_estado
                WHERE e.nombre = 'EN_REVISION'
                """));

        resumen.put("animalesDisponibles", queryInt("""
                SELECT COUNT(*)
                FROM animales
                WHERE estado = 'DISPONIBLE'
                """));

        return resumen;
    }

    // =====================================================
    // ACCIONES CLICABLES
    // =====================================================

    private List<AsistenteAccionDTO> construirAcciones(
            String intencion,
            UsuarioContexto usuario
    ) {
        List<AsistenteAccionDTO> acciones = new ArrayList<>();

        switch (intencion) {
            case "consultar_pedidos" -> {
                acciones.add(new AsistenteAccionDTO(
                        "VER_PEDIDOS",
                        "Ver mis pedidos",
                        "/mis-pedidos",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "IR_TIENDA",
                        "Ir a la tienda",
                        "/tienda",
                        "GET",
                        null
                ));
            }

            case "consultar_solicitudes" -> {
                acciones.add(new AsistenteAccionDTO(
                        "VER_SOLICITUDES",
                        "Ver mis solicitudes",
                        "/mis-solicitudes",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "VER_CATALOGO",
                        "Ver catálogo",
                        "/catalogo",
                        "GET",
                        null
                ));
            }

            case "consultar_documentos" -> {
                acciones.add(new AsistenteAccionDTO(
                        "SUBIR_PDF",
                        "Subir PDF firmado",
                        "/mis-solicitudes",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "VER_SOLICITUDES",
                        "Ver solicitudes",
                        "/mis-solicitudes",
                        "GET",
                        null
                ));
            }

            case "consultar_donaciones" -> {
                acciones.add(new AsistenteAccionDTO(
                        "VER_DONACIONES",
                        "Ver mis donaciones",
                        "/mis-donaciones",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "DONAR",
                        "Hacer una donación",
                        "/donaciones",
                        "GET",
                        null
                ));
            }

            case "consultar_favoritos" -> {
                acciones.add(new AsistenteAccionDTO(
                        "VER_FAVORITOS",
                        "Ver favoritos",
                        "/favoritos",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "VER_CATALOGO",
                        "Ver catálogo",
                        "/catalogo",
                        "GET",
                        null
                ));
            }

            case "consultar_animales" -> {
                acciones.add(new AsistenteAccionDTO(
                        "VER_CATALOGO",
                        "Ver catálogo",
                        "/catalogo",
                        "GET",
                        null
                ));
            }

            case "resumen_admin",
                 "admin_solicitudes",
                 "admin_documentos",
                 "admin_donaciones",
                 "admin_pedidos",
                 "admin_animales",
                 "admin_usuarios" -> {
                if (usuario.admin()) {
                    acciones.add(new AsistenteAccionDTO(
                            "ADMIN_SOLICITUDES",
                            "Gestionar solicitudes",
                            "/admin/solicitudes",
                            "GET",
                            null
                    ));

                    acciones.add(new AsistenteAccionDTO(
                            "ADMIN_DOCUMENTOS",
                            "Ver documentos",
                            "/admin/documentos-solicitudes",
                            "GET",
                            null
                    ));

                    acciones.add(new AsistenteAccionDTO(
                            "ADMIN_ANIMALES",
                            "Gestionar animales",
                            "/admin/animales",
                            "GET",
                            null
                    ));

                    acciones.add(new AsistenteAccionDTO(
                            "ADMIN_DONACIONES",
                            "Ver donaciones",
                            "/admin/donaciones",
                            "GET",
                            null
                    ));

                    acciones.add(new AsistenteAccionDTO(
                            "ADMIN_PEDIDOS",
                            "Ver pedidos",
                            "/admin/pedidos",
                            "GET",
                            null
                    ));
                }
            }

            case "fuera_de_alcance" -> {
                acciones.add(new AsistenteAccionDTO(
                        "VER_SOLICITUDES",
                        "Consultar solicitudes",
                        "/mis-solicitudes",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "VER_PEDIDOS",
                        "Consultar pedidos",
                        "/mis-pedidos",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "VER_CATALOGO",
                        "Ver catálogo",
                        "/catalogo",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "DONAR",
                        "Hacer donación",
                        "/donaciones",
                        "GET",
                        null
                ));
            }

            default -> {
                acciones.add(new AsistenteAccionDTO(
                        "AREA_PERSONAL",
                        "Mi área personal",
                        "/area-personal",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "VER_CATALOGO",
                        "Ver catálogo",
                        "/catalogo",
                        "GET",
                        null
                ));

                acciones.add(new AsistenteAccionDTO(
                        "DONAR",
                        "Donar",
                        "/donaciones",
                        "GET",
                        null
                ));
            }
        }

        return acciones;
    }

    // =====================================================
    // FALLBACK PROFESIONAL
    // =====================================================

    private String generarRespuestaFallback(
            UsuarioContexto usuario,
            String intencion,
            Map<String, Object> contexto
    ) {
        return switch (intencion) {
            case "consultar_pedidos" ->
                    "He consultado tus pedidos. Puedes abrir el historial para ver estado, fecha y total.";

            case "consultar_solicitudes" ->
                    "He consultado tus solicitudes de adopción. Puedes ver el estado de cada solicitud desde tu área personal.";

            case "consultar_documentos" ->
                    "He consultado tus documentos. Si tienes un PDF pendiente, puedes subirlo firmado desde tus solicitudes.";

            case "consultar_donaciones" ->
                    "He consultado tus donaciones. También puedes hacer una nueva donación al refugio.";

            case "consultar_favoritos" ->
                    "He consultado tus favoritos. Puedes verlos o buscar más animales disponibles.";

            case "consultar_animales" ->
                    "He consultado los animales disponibles. Puedes abrir el catálogo para ver sus fichas.";

            case "resumen_admin",
                 "admin_solicitudes",
                 "admin_documentos",
                 "admin_donaciones",
                 "admin_pedidos",
                 "admin_animales",
                 "admin_usuarios" ->
                    usuario.admin()
                            ? "He consultado el panel administrativo. Puedes gestionar solicitudes, documentos, animales, pedidos y donaciones desde los botones."
                            : "No tienes permisos de administrador.";

            case "fuera_de_alcance" ->
                    respuestaFueraDeAlcance(usuario);

            default ->
                    "Hola " + usuario.nombre() + ", puedo ayudarte con solicitudes, PDFs, pedidos, donaciones, favoritos y catálogo de animales disponibles.";
        };
    }

    private String respuestaFueraDeAlcance(UsuarioContexto usuario) {
        if (usuario.admin()) {
            return """
                    No estoy preparado para responder esa consulta fuera de Adopta un Compañero.

                    Pero puedo ayudarte como administrador con:
                    • gestionar solicitudes;
                    • revisar documentos PDF enviados y firmados;
                    • controlar donaciones;
                    • revisar pedidos;
                    • gestionar animales;
                    • ver resumen del sistema.

                    Puedes elegir una opción de los botones.
                    """;
        }

        return """
                No estoy preparado para responder esa consulta porque está fuera de Adopta un Compañero.

                Pero sí puedo ayudarte con:
                • tus solicitudes de adopción;
                • tus documentos PDF;
                • tus pedidos;
                • tus donaciones;
                • tus favoritos;
                • catálogo de animales disponibles.

                Te dejo algunas opciones para continuar.
                """;
    }

    // =====================================================
    // CONVERSACIONES AISLADAS POR USUARIO
    // =====================================================

    private Long obtenerOCrearConversacion(
            Long idConversacion,
            Integer idUsuario,
            String contexto
    ) {
        if (idConversacion != null && existeConversacionDeUsuario(idConversacion, idUsuario)) {
            return idConversacion;
        }

        String contextoFinal =
                contexto == null || contexto.isBlank()
                        ? "GENERAL"
                        : contexto.toUpperCase();

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO asistente_conversaciones
                    (id_usuario, titulo, contexto, cerrada)
                    VALUES (?, ?, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);

            ps.setInt(1, idUsuario);
            ps.setString(2, "Asistente personal");
            ps.setString(3, contextoFinal);

            return ps;
        }, keyHolder);

        return keyHolder.getKey().longValue();
    }

    private boolean existeConversacionDeUsuario(Long idConversacion, Integer idUsuario) {
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM asistente_conversaciones
                WHERE id_conversacion = ?
                  AND id_usuario = ?
                """, Integer.class, idConversacion, idUsuario);

        return total != null && total > 0;
    }

    private void guardarMensaje(
            Long idConversacion,
            String rol,
            String mensaje,
            String intencion,
            String datosContexto
    ) {
        jdbcTemplate.update("""
                INSERT INTO asistente_mensajes
                (id_conversacion, rol, mensaje, intencion_detectada, datos_contexto)
                VALUES (?, ?, ?, ?, ?)
                """,
                idConversacion,
                rol,
                mensaje,
                intencion,
                datosContexto
        );

        jdbcTemplate.update("""
                UPDATE asistente_conversaciones
                SET fecha_actualizacion = CURRENT_TIMESTAMP
                WHERE id_conversacion = ?
                """,
                idConversacion
        );
    }

    // =====================================================
    // USUARIO
    // =====================================================

    private UsuarioContexto obtenerUsuario(String email) {
        UsuarioContexto usuario = jdbcTemplate.queryForObject("""
                SELECT id_usuario, nombre, email
                FROM usuarios
                WHERE email = ?
                """,
                (rs, rowNum) -> new UsuarioContexto(
                        rs.getInt("id_usuario"),
                        rs.getString("nombre"),
                        rs.getString("email"),
                        false
                ),
                email
        );

        boolean admin = esAdmin(usuario.idUsuario());

        return new UsuarioContexto(
                usuario.idUsuario(),
                usuario.nombre(),
                usuario.email(),
                admin
        );
    }

    private boolean esAdmin(Integer idUsuario) {
        Integer total = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM usuario_roles ur
                JOIN roles r ON r.id_rol = ur.id_rol
                WHERE ur.id_usuario = ?
                  AND r.nombre = 'ADMIN'
                """, Integer.class, idUsuario);

        return total != null && total > 0;
    }

    // =====================================================
    // INTENCIONES
    // =====================================================

    private String detectarIntencion(String mensaje, boolean admin) {
        if (mensaje.isBlank()) {
            return "ayuda_general";
        }

        if (admin && contieneAlguna(mensaje, "admin", "administrador", "resumen", "panel", "estadistica", "estadisticas")) {
            return "resumen_admin";
        }

        if (admin && contieneAlguna(mensaje, "gestionar solicitudes", "solicitudes admin", "revisar solicitudes")) {
            return "admin_solicitudes";
        }

        if (admin && contieneAlguna(mensaje, "documentos admin", "pdfs firmados", "firmados recibidos", "documentos recibidos")) {
            return "admin_documentos";
        }

        if (admin && contieneAlguna(mensaje, "donaciones admin", "ver donaciones", "recaudacion", "recaudación")) {
            return "admin_donaciones";
        }

        if (admin && contieneAlguna(mensaje, "pedidos admin", "ver pedidos", "gestionar pedidos")) {
            return "admin_pedidos";
        }

        if (admin && contieneAlguna(mensaje, "animales admin", "gestionar animales", "crear animal", "editar animal")) {
            return "admin_animales";
        }

        if (admin && contieneAlguna(mensaje, "usuarios", "clientes", "registrados")) {
            return "admin_usuarios";
        }

        if (contieneAlguna(mensaje, "pedido", "pedidos", "compra", "compras", "tienda")) {
            return "consultar_pedidos";
        }

        if (contieneAlguna(mensaje, "solicitud", "solicitudes", "adopcion", "adoptar", "adopción")) {
            return "consultar_solicitudes";
        }

        if (contieneAlguna(mensaje, "pdf", "firmado", "firma", "documento", "documentos")) {
            return "consultar_documentos";
        }

        if (contieneAlguna(mensaje, "donacion", "donación", "donar", "donaciones")) {
            return "consultar_donaciones";
        }

        if (contieneAlguna(mensaje, "favorito", "favoritos", "guardado", "guardados")) {
            return "consultar_favoritos";
        }

        if (contieneAlguna(mensaje, "animal", "animales", "perro", "gato", "conejo", "mascota", "catalogo", "catálogo")) {
            return "consultar_animales";
        }

        if (contieneAlguna(mensaje, "hola", "ayuda", "que puedes", "qué puedes", "compi", "asistente")) {
            return "ayuda_general";
        }

        return "fuera_de_alcance";
    }

    private String contextoSeguro(String contexto, boolean admin) {
        if (contexto == null || contexto.isBlank()) {
            return admin ? "ADMIN" : "USUARIO";
        }

        String normalizado = contexto.toUpperCase();

        if (normalizado.contains("ADMIN") && !admin) {
            return "USUARIO";
        }

        return normalizado;
    }

    private String normalizar(String texto) {
        return texto == null
                ? ""
                : texto.toLowerCase()
                        .replace("á", "a")
                        .replace("é", "e")
                        .replace("í", "i")
                        .replace("ó", "o")
                        .replace("ú", "u")
                        .replace("ñ", "n");
    }

    private boolean contieneAlguna(String texto, String... palabras) {
        String textoNormalizado = normalizar(texto);

        for (String palabra : palabras) {
            if (textoNormalizado.contains(normalizar(palabra))) {
                return true;
            }
        }

        return false;
    }

    private Integer queryInt(String sql, Object... args) {
        Integer result = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return result == null ? 0 : result;
    }

    private String convertirJsonSeguro(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private record UsuarioContexto(
            Integer idUsuario,
            String nombre,
            String email,
            boolean admin
    ) {
    }
}