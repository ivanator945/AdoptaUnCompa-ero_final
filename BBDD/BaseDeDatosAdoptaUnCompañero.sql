-- ===============================================================
-- BASE DE DATOS: AdoptaUnCompañero
-- Proyecto CFGS DAW 2025/2026
-- Diego Daniel Larrazábal Mendoza e Iván Sánchez Domínguez
-- ===============================================================
CREATE DATABASE IF NOT EXISTS adopta_un_companero;
USE adopta_un_companero;
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
-- Tabla de noticias
CREATE TABLE noticias (
    id_noticia INT AUTO_INCREMENT PRIMARY KEY,
    titulo VARCHAR(200) NOT NULL,
    subtitulo VARCHAR(300),
    contenido TEXT NOT NULL,
    imagen VARCHAR(255),
    autor VARCHAR(100),
    fecha_publicacion DATETIME DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    publicada BOOLEAN DEFAULT TRUE,
    INDEX idx_fecha (fecha_publicacion DESC),
    INDEX idx_publicada (publicada)
);

-- Datos de prueba de ejemplo  
INSERT INTO noticias (titulo, subtitulo, contenido, autor, publicada) VALUES
('Nueva campaña de adopción de primavera',
 '¡10 nuevos animales esperan tu hogar!',
 'Esta semana han llegado al centro 10 nuevos compañeros buscando un hogar amoroso. Entre ellos hay perros, gatos y conejos de todas las edades. Todos están vacunados, desparasitados y con su microchip. Si estás pensando en adoptar, este es un momento perfecto. Acércate al centro en horario de 10:00 a 18:00 de lunes a sábado y conoce a estos peludos esperando una familia.',
 'Centro AdoptaUnCompañero', TRUE),

('Jornada solidaria de puertas abiertas',
 'Te esperamos el próximo sábado',
 'El próximo sábado celebramos una jornada de puertas abiertas en el centro. Habrá actividades para toda la familia: paseos con perros, charlas sobre cuidado animal, demostraciones de adiestramiento positivo y un photocall con los animales más fotogénicos. La entrada es libre y los donativos se destinarán íntegramente a mejorar las instalaciones del centro.',
 'Equipo de voluntarios', TRUE),

('Consejos para nuevos adoptantes',
 'Lo que debes saber antes de adoptar',
 'Adoptar un animal es una decisión que cambia tu vida y la del animal. Antes de dar el paso, es importante reflexionar sobre el tiempo que puedes dedicarle, el espacio del que dispones, los recursos económicos necesarios y el compromiso a largo plazo. Un perro vive entre 10 y 15 años, un gato puede llegar a 20 y un conejo unos 8-10 años. La adopción es para toda la vida.',
 'Veterinaria del centro', TRUE);
-- ===============================================================
-- TABLA ROLES
-- ===============================================================
CREATE TABLE roles (
    id_rol INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE
);

-- ===============================================================
-- TABLA USUARIOS 
-- ===============================================================
CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    telefono VARCHAR(20),
    direccion VARCHAR(255),
    fecha_registro TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_usuarios_email ON usuarios(email);

-- ===============================================================
-- TABLA INTERMEDIA USUARIO-ROLES 
-- ===============================================================
CREATE TABLE usuario_roles (
    id_usuario_rol INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_rol INT NOT NULL,

    CONSTRAINT fk_ur_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
        ON UPDATE CASCADE
        ON DELETE CASCADE,

    CONSTRAINT fk_ur_rol
        FOREIGN KEY (id_rol) REFERENCES roles(id_rol)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    CONSTRAINT uq_usuario_rol UNIQUE (id_usuario, id_rol)
);

-- ===============================================================
-- TABLA ANIMALES 
-- ===============================================================
CREATE TABLE animales (
    id_animal INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    especie VARCHAR(50) NOT NULL,
    edad INT,
    tamano VARCHAR(50),
    personalidad TEXT,
    necesidades_especiales TEXT,
    estado_sanitario TEXT,
    estado ENUM('DISPONIBLE', 'RESERVADO', 'ADOPTADO') NOT NULL DEFAULT 'DISPONIBLE',
    fecha_alta TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_animales_especie ON animales(especie);
CREATE INDEX idx_animales_estado ON animales(estado);

-- ===============================================================
-- TABLA IMÁGENES DE ANIMALES 
-- ===============================================================
CREATE TABLE imagenes_animales (
    id_imagen INT AUTO_INCREMENT PRIMARY KEY,
    url_imagen VARCHAR(255) NOT NULL,
    id_animal INT NOT NULL,

    CONSTRAINT fk_imagenes_animales
        FOREIGN KEY (id_animal) REFERENCES animales(id_animal)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX idx_imagenes_animal ON imagenes_animales(id_animal);

-- ===============================================================
-- TABLA ESTADOS DE SOLICITUD 
-- ===============================================================
CREATE TABLE estados_solicitud (
    id_estado INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE
);

-- ===============================================================
-- TABLA SOLICITUDES DE ADOPCIÓN 
-- ===============================================================
CREATE TABLE solicitudes_adopcion (
    id_solicitud INT AUTO_INCREMENT PRIMARY KEY,
    fecha_solicitud TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    comentarios TEXT,
    id_usuario INT NOT NULL,
    id_animal INT NOT NULL,
    id_estado INT NOT NULL,

    CONSTRAINT fk_solicitudes_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT fk_solicitudes_animal
        FOREIGN KEY (id_animal) REFERENCES animales(id_animal)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,

    CONSTRAINT fk_solicitudes_estado
        FOREIGN KEY (id_estado) REFERENCES estados_solicitud(id_estado)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

CREATE INDEX idx_solicitudes_usuario ON solicitudes_adopcion(id_usuario);
CREATE INDEX idx_solicitudes_animal ON solicitudes_adopcion(id_animal);
CREATE INDEX idx_solicitudes_estado ON solicitudes_adopcion(id_estado);

CREATE UNIQUE INDEX uq_usuario_animal ON solicitudes_adopcion(id_usuario, id_animal);

-- ===============================================================
-- TABLA HISTORIAL DE ESTADOS 
-- ===============================================================
CREATE TABLE historial_estados_solicitud (
    id_historial INT AUTO_INCREMENT PRIMARY KEY,
    id_solicitud INT NOT NULL,
    estado_anterior INT,
    estado_nuevo INT NOT NULL,
    fecha_cambio TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    comentario_admin VARCHAR(255),

    CONSTRAINT fk_historial_solicitud
        FOREIGN KEY (id_solicitud) REFERENCES solicitudes_adopcion(id_solicitud)
        ON UPDATE CASCADE
        ON DELETE CASCADE,

    CONSTRAINT fk_historial_estado_anterior
        FOREIGN KEY (estado_anterior) REFERENCES estados_solicitud(id_estado)
        ON UPDATE CASCADE
        ON DELETE SET NULL,

    CONSTRAINT fk_historial_estado_nuevo
        FOREIGN KEY (estado_nuevo) REFERENCES estados_solicitud(id_estado)
        ON UPDATE CASCADE
        ON DELETE RESTRICT
);

CREATE INDEX idx_historial_solicitud ON historial_estados_solicitud(id_solicitud);

-- ===============================================================
-- TABLA FAVORITOS 
-- ===============================================================
CREATE TABLE favoritos (
    id_usuario INT NOT NULL,
    id_animal INT NOT NULL,
    fecha_favorito TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_usuario, id_animal),

    CONSTRAINT fk_favoritos_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
        ON UPDATE CASCADE
        ON DELETE CASCADE,

    CONSTRAINT fk_favoritos_animal
        FOREIGN KEY (id_animal) REFERENCES animales(id_animal)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

-- ===============================================================
-- TABLA CITAS DE ADOPCIÓN
-- ===============================================================
CREATE TABLE citas_adopcion (
    id_cita INT AUTO_INCREMENT PRIMARY KEY,
    fecha_cita DATETIME NOT NULL,
    observaciones TEXT,
    id_solicitud INT NOT NULL,

    CONSTRAINT fk_citas_solicitud
        FOREIGN KEY (id_solicitud) REFERENCES solicitudes_adopcion(id_solicitud)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX idx_citas_fecha ON citas_adopcion(fecha_cita);

-- ===============================================================
-- TABLA NOTIFICACIONES
-- ===============================================================
CREATE TABLE notificaciones (
    id_notificacion INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_solicitud INT,
    tipo ENUM('EMAIL') NOT NULL DEFAULT 'EMAIL',
    asunto VARCHAR(150) NOT NULL,
    mensaje TEXT NOT NULL,
    enviado TINYINT(1) NOT NULL DEFAULT 0,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_envio TIMESTAMP NULL,

    CONSTRAINT fk_notificaciones_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
        ON UPDATE CASCADE
        ON DELETE CASCADE,

    CONSTRAINT fk_notificaciones_solicitud
        FOREIGN KEY (id_solicitud) REFERENCES solicitudes_adopcion(id_solicitud)
        ON UPDATE CASCADE
        ON DELETE SET NULL
);

CREATE INDEX idx_notificaciones_usuario ON notificaciones(id_usuario);
CREATE INDEX idx_notificaciones_enviado ON notificaciones(enviado);


-- ===============================================================
-- ===============================================================
-- DATOS INICIALES
-- ===============================================================
-- ===============================================================


INSERT INTO roles (nombre) VALUES
('CLIENTE'),
('ADMIN');


INSERT INTO estados_solicitud (nombre) VALUES
('EN_REVISION'),
('APROBADA'),
('RECHAZADA'),
('EN_PROCESO'),
('FINALIZADA');

-- ===============================================================
-- USUARIOS DE PRUEBA
-- ===============================================================
INSERT INTO usuarios (nombre, email, password, telefono, direccion) VALUES
('Admin Centro',
 'admin@adopta.com',
 '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6',
 '923111222',
 'Paseo de Canalejas 139, Salamanca'),

('Diego Larrazábal',
 'diego@adopta.com',
 '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6',
 '600111222',
 'C/ Toro 25, Salamanca'),

('Iván Sánchez',
 'ivan@adopta.com',
 '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6',
 '600333444',
 'Plaza Mayor 1, Salamanca'),

('ivancito',
 'ivansanchezdominguez1@gmail.com',
 '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6',
 '600555666',
 'C/ Zamora 12, Salamanca');


INSERT INTO usuario_roles (id_usuario, id_rol) VALUES
(1, 2),  -- Admin → ADMIN
(2, 1),  -- Diego → CLIENTE
(3, 1),  -- Iván  → CLIENTE
(4, 1);  -- María → CLIENTE

-- ===============================================================
-- ANIMALES DE PRUEBA
-- ===============================================================
INSERT INTO animales (nombre, especie, edad, tamano, personalidad, necesidades_especiales, estado_sanitario, estado) VALUES
('Luna',     'Perro', 3, 'Mediano', 'Cariñosa, sociable y juguetona. Le encantan los niños.',  'Ninguna',                              'Vacunada y desparasitada',         'DISPONIBLE'),
('Simba',    'Gato',  2, 'Pequeño', 'Tranquilo y muy mimoso. Se lleva bien con otros gatos.',  'Dieta especial bajo en grasas',        'Vacunado y esterilizado',          'DISPONIBLE'),
('Rocky',    'Perro', 5, 'Grande',  'Muy enérgico, necesita ejercicio diario.',                'Necesita un jardín o paseos largos',   'Sano. Castrado.',                  'DISPONIBLE'),
('Mía',      'Gato',  1, 'Pequeño', 'Curiosa, juguetona y muy cariñosa.',                       'Ninguna',                              'Vacunada',                          'DISPONIBLE'),
('Toby',     'Perro', 7, 'Pequeño', 'Adulto tranquilo, ideal para personas mayores.',           'Revisión cardíaca cada 6 meses',       'Tratamiento crónico controlado',   'RESERVADO'),
('Coco',     'Conejo',2, 'Pequeño', 'Tímido al principio, después muy cariñoso.',               'Heno fresco a diario',                 'Sano',                              'DISPONIBLE'),
('Bella',    'Perro', 4, 'Mediano', 'Obediente, ideal para familias.',                          'Ninguna',                              'Vacunada y desparasitada',         'ADOPTADO'),
('Whiskers', 'Gato',  6, 'Mediano', 'Independiente pero cariñoso con quien le gana confianza.', 'Ninguna',                              'Vacunado',                          'DISPONIBLE');

-- ===============================================================
-- SOLICITUDES DE ADOPCIÓN DE PRUEBA
-- ===============================================================

INSERT INTO solicitudes_adopcion (comentarios, id_usuario, id_animal, id_estado) VALUES
('Tengo experiencia con perros mayores. Vivo en un piso tranquilo.', 2, 5, 1);

INSERT INTO solicitudes_adopcion (comentarios, id_usuario, id_animal, id_estado) VALUES
('Me encantaría tener una gata pequeña en casa.', 3, 4, 2);

INSERT INTO solicitudes_adopcion (comentarios, id_usuario, id_animal, id_estado) VALUES
('Familia con dos niños y jardín, busco perro tranquilo.', 4, 7, 5);

-- ===============================================================
-- HISTORIAL DE ESTADOS DE PRUEBA
-- ===============================================================

INSERT INTO historial_estados_solicitud (id_solicitud, estado_anterior, estado_nuevo, comentario_admin) VALUES
(1, NULL, 1, 'Solicitud creada');

-- Solicitud 2 (Iván/Mía): EN_REVISION → APROBADA
INSERT INTO historial_estados_solicitud (id_solicitud, estado_anterior, estado_nuevo, comentario_admin) VALUES
(2, NULL, 1, 'Solicitud creada'),
(2, 1, 2,    'Aprobada tras revisión del centro');

-- Solicitud 3 (María/Bella): EN_REVISION → APROBADA → EN_PROCESO → FINALIZADA
INSERT INTO historial_estados_solicitud (id_solicitud, estado_anterior, estado_nuevo, comentario_admin) VALUES
(3, NULL, 1, 'Solicitud creada'),
(3, 1, 2,    'Aprobada por el centro'),
(3, 2, 4,    'Cita programada para entrega'),
(3, 4, 5,    'Adopción completada con éxito');

-- ===============================================================
-- FAVORITOS DE PRUEBA 
-- ===============================================================
INSERT INTO favoritos (id_usuario, id_animal) VALUES
(2, 1),  -- Diego: Luna
(2, 4),  -- Diego: Mía
(3, 2),  -- Iván:  Simba
(4, 3);  -- María: Rocky

-- ===============================================================
-- CITAS DE PRUEBA 
-- ===============================================================
INSERT INTO citas_adopcion (fecha_cita, observaciones, id_solicitud) VALUES
('2026-05-15 10:30:00', 'Primera visita al centro para conocer a Mía.', 2),
('2026-05-20 17:00:00', 'Entrega definitiva de Bella a la familia.',     3);

-- ===============================================================
-- NOTIFICACIONES DE PRUEBA
-- ===============================================================
INSERT INTO notificaciones (id_usuario, id_solicitud, asunto, mensaje, enviado, fecha_envio) VALUES
(3, 2,
 'Tu solicitud ha sido aprobada',
 'Hola Iván, tu solicitud para adoptar a Mía ha sido APROBADA. Pronto te contactaremos para la cita.',
 1, NOW()),

(4, 3,
 'Adopción finalizada',
 'Hola María, la adopción de Bella se ha completado con éxito. ¡Gracias por confiar en nosotros!',
 1, NOW());
 CREATE TABLE productos (
    id_producto BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    precio DECIMAL(10,2) NOT NULL,
    stock INT DEFAULT 0,
    imagen VARCHAR(500),
    activo BOOLEAN DEFAULT TRUE
);

CREATE INDEX idx_productos_nombre ON productos(nombre);
CREATE INDEX idx_productos_activo ON productos(activo);

-- ===============================================================
-- PRODUCTOS DE PRUEBA
-- ===============================================================
INSERT INTO productos (nombre, descripcion, precio, stock, imagen, activo) VALUES
(
'Collar Solidario Azul',
'Collar ajustable para perros medianos y grandes. Todos los beneficios ayudan al refugio.',
12.99,
25,
'https://images.unsplash.com/photo-1517849845537-4d257902454a',
TRUE
),
(
'Camiseta Adopta Un Compañero',
'Camiseta solidaria 100% algodón con logo oficial del refugio.',
19.95,
40,
'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab',
TRUE
),
(
'Comedero Antideslizante',
'Comedero resistente para perros y gatos.',
8.50,
30,
'https://images.unsplash.com/photo-1583511655857-d19b40a7a54e',
TRUE
),
(
'Juguete Mordedor',
'Juguete resistente para perros activos.',
6.99,
50,
'https://images.unsplash.com/photo-1548199973-03cce0bbc87b',
TRUE
),
(
'Rascador para Gatos',
'Rascador compacto ideal para gatos pequeños y medianos.',
24.99,
15,
'https://images.unsplash.com/photo-1519052537078-e6302a4968d4',
TRUE
);
-- ===============================================================
-- TABLA DONACIONES (CORREGIDA)
-- ===============================================================

CREATE TABLE donaciones (

    id_donacion BIGINT AUTO_INCREMENT PRIMARY KEY,

    cantidad DECIMAL(10,2) NOT NULL,

    mensaje TEXT,

    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    estado VARCHAR(50) DEFAULT 'COMPLETADA',

    metodo_pago VARCHAR(100),

    referencia_pago VARCHAR(255),

    id_usuario INT NOT NULL,

    CONSTRAINT fk_donaciones_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario)
        ON DELETE CASCADE
);

-- ===============================================================
-- TABLA PEDIDOS (CORREGIDA)
-- ===============================================================

CREATE TABLE pedidos (

    id_pedido BIGINT AUTO_INCREMENT PRIMARY KEY,

    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    total DECIMAL(10,2) NOT NULL DEFAULT 0,

    estado VARCHAR(50) DEFAULT 'PENDIENTE',

    id_usuario INT NOT NULL,

    CONSTRAINT fk_pedidos_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario)
        ON DELETE CASCADE
);

-- ===============================================================
-- TABLA DETALLE PEDIDOS
-- ===============================================================

CREATE TABLE pedido_detalles (

    id_detalle BIGINT AUTO_INCREMENT PRIMARY KEY,

    cantidad INT NOT NULL,

    precio DECIMAL(10,2) NOT NULL,

    id_pedido BIGINT NOT NULL,

    id_producto BIGINT NOT NULL,

    CONSTRAINT fk_detalle_pedido
        FOREIGN KEY (id_pedido)
        REFERENCES pedidos(id_pedido)
        ON DELETE CASCADE,

    CONSTRAINT fk_detalle_producto
        FOREIGN KEY (id_producto)
        REFERENCES productos(id_producto)
        ON DELETE CASCADE
);

CREATE TABLE documentos_adopcion (

    id_documento BIGINT AUTO_INCREMENT PRIMARY KEY,

    id_solicitud INT NOT NULL,

    pdf_original VARCHAR(500),

    pdf_firmado VARCHAR(500),

    fecha_envio TIMESTAMP NULL,

    fecha_recepcion TIMESTAMP NULL,

    estado_documento ENUM(
        'PENDIENTE_FIRMA',
        'FIRMADO_RECIBIDO',
        'APROBADO',
        'RECHAZADO'
    ) DEFAULT 'PENDIENTE_FIRMA',

    FOREIGN KEY (id_solicitud)
        REFERENCES solicitudes_adopcion(id_solicitud)
        ON DELETE CASCADE
);
INSERT INTO estados_solicitud(nombre)
VALUES
('PDF_ENVIADO'),
('PDF_RECIBIDO');
-- ===============================================================
-- ÍNDICES
-- ===============================================================

CREATE INDEX idx_donaciones_usuario
ON donaciones(id_usuario);

CREATE INDEX idx_pedidos_usuario
ON pedidos(id_usuario);

CREATE INDEX idx_detalles_pedido
ON pedido_detalles(id_pedido);

CREATE INDEX idx_detalles_producto
ON pedido_detalles(id_producto);

-- ===============================================================
-- AMPLIACIÓN: DOCUMENTOS PDF DE ADOPCIÓN + ASISTENTE IA
-- Añadido sin eliminar la estructura original.
-- ===============================================================

-- ===============================================================
-- CAMPOS EXTRA EN SOLICITUDES DE ADOPCIÓN
-- Necesarios para guardar si se envió el PDF, cuándo se envió,
-- ruta del PDF firmado y fecha de recepción.
-- ===============================================================

ALTER TABLE solicitudes_adopcion
ADD COLUMN pdf_enviado TINYINT(1) NOT NULL DEFAULT 0;

ALTER TABLE solicitudes_adopcion
ADD COLUMN fecha_envio_pdf DATETIME NULL;

ALTER TABLE solicitudes_adopcion
ADD COLUMN ruta_pdf_firmado VARCHAR(500) NULL;

ALTER TABLE solicitudes_adopcion
ADD COLUMN fecha_subida_pdf_firmado DATETIME NULL;

CREATE INDEX idx_solicitudes_pdf_enviado
ON solicitudes_adopcion(pdf_enviado);

CREATE INDEX idx_solicitudes_fecha_envio_pdf
ON solicitudes_adopcion(fecha_envio_pdf);

CREATE INDEX idx_solicitudes_fecha_pdf_firmado
ON solicitudes_adopcion(fecha_subida_pdf_firmado);

-- ===============================================================
-- AMPLIACIÓN DOCUMENTOS DE ADOPCIÓN
-- La tabla documentos_adopcion ya existe en tu script original.
-- Aquí solo añadimos campos útiles para trazabilidad.
-- ===============================================================

ALTER TABLE documentos_adopcion
ADD COLUMN nombre_archivo_original VARCHAR(255) NULL;

ALTER TABLE documentos_adopcion
ADD COLUMN nombre_archivo_firmado VARCHAR(255) NULL;

ALTER TABLE documentos_adopcion
ADD COLUMN email_destino VARCHAR(150) NULL;

ALTER TABLE documentos_adopcion
ADD COLUMN enviado_por VARCHAR(150) NULL;

ALTER TABLE documentos_adopcion
ADD COLUMN recibido_por VARCHAR(150) NULL;

ALTER TABLE documentos_adopcion
ADD COLUMN observaciones_admin TEXT NULL;

ALTER TABLE documentos_adopcion
ADD COLUMN fecha_actualizacion TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP;

CREATE INDEX idx_documentos_solicitud
ON documentos_adopcion(id_solicitud);

CREATE INDEX idx_documentos_estado
ON documentos_adopcion(estado_documento);

CREATE INDEX idx_documentos_fecha_envio
ON documentos_adopcion(fecha_envio);

CREATE INDEX idx_documentos_fecha_recepcion
ON documentos_adopcion(fecha_recepcion);

-- ===============================================================
-- ASISTENTE IA - CONVERSACIONES
-- El asistente podrá ayudar al usuario con pedidos, solicitudes,
-- donaciones, documentos, favoritos y dudas generales.
-- ===============================================================

CREATE TABLE asistente_conversaciones (
    id_conversacion BIGINT AUTO_INCREMENT PRIMARY KEY,

    id_usuario INT NOT NULL,

    titulo VARCHAR(200) DEFAULT 'Nueva conversación',

    contexto VARCHAR(100) DEFAULT 'GENERAL',
    -- GENERAL, PEDIDOS, SOLICITUDES, DONACIONES, DOCUMENTOS, SOPORTE, ADMIN

    cerrada TINYINT(1) DEFAULT 0,

    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    fecha_actualizacion TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_asistente_conversacion_usuario
        FOREIGN KEY (id_usuario)
        REFERENCES usuarios(id_usuario)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX idx_asistente_conv_usuario
ON asistente_conversaciones(id_usuario);

CREATE INDEX idx_asistente_conv_contexto
ON asistente_conversaciones(contexto);

CREATE INDEX idx_asistente_conv_fecha
ON asistente_conversaciones(fecha_actualizacion);

-- ===============================================================
-- ASISTENTE IA - MENSAJES
-- Guarda conversación completa tipo ChatGPT.
-- ===============================================================

CREATE TABLE asistente_mensajes (
    id_mensaje BIGINT AUTO_INCREMENT PRIMARY KEY,

    id_conversacion BIGINT NOT NULL,

    rol ENUM('USUARIO', 'ASISTENTE', 'SISTEMA', 'ADMIN') NOT NULL,

    mensaje TEXT NOT NULL,

    intencion_detectada VARCHAR(100),
    -- consultar_pedido, consultar_solicitud, descargar_pdf, subir_firmado,
    -- donar, favoritos, ayuda_general, contacto_admin, etc.

    datos_contexto JSON NULL,

    fecha_mensaje TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_asistente_mensaje_conversacion
        FOREIGN KEY (id_conversacion)
        REFERENCES asistente_conversaciones(id_conversacion)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX idx_asistente_msg_conversacion
ON asistente_mensajes(id_conversacion);

CREATE INDEX idx_asistente_msg_fecha
ON asistente_mensajes(fecha_mensaje);

CREATE INDEX idx_asistente_msg_intencion
ON asistente_mensajes(intencion_detectada);

-- ===============================================================
-- ASISTENTE IA - ACCIONES RECOMENDADAS
-- Sirve para que la IA pueda proponer botones al frontend:
-- "Ver pedido", "Descargar PDF", "Subir firmado", etc.
-- ===============================================================

CREATE TABLE asistente_acciones (
    id_accion BIGINT AUTO_INCREMENT PRIMARY KEY,

    id_mensaje BIGINT NOT NULL,

    tipo_accion VARCHAR(100) NOT NULL,
    -- VER_PEDIDO, VER_SOLICITUD, DESCARGAR_PDF, SUBIR_PDF_FIRMADO,
    -- VER_DONACIONES, CONTACTAR_ADMIN, VER_FAVORITOS

    texto_boton VARCHAR(150) NOT NULL,

    endpoint_sugerido VARCHAR(255),

    metodo_http VARCHAR(10) DEFAULT 'GET',

    payload JSON NULL,

    ejecutada TINYINT(1) DEFAULT 0,

    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_asistente_accion_mensaje
        FOREIGN KEY (id_mensaje)
        REFERENCES asistente_mensajes(id_mensaje)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX idx_asistente_acciones_mensaje
ON asistente_acciones(id_mensaje);

CREATE INDEX idx_asistente_acciones_tipo
ON asistente_acciones(tipo_accion);

-- ===============================================================
-- ASISTENTE IA - FEEDBACK
-- Para saber si la respuesta ayudó o no.
-- ===============================================================

CREATE TABLE asistente_feedback (
    id_feedback BIGINT AUTO_INCREMENT PRIMARY KEY,

    id_mensaje BIGINT NOT NULL,

    util TINYINT(1),

    comentario TEXT,

    fecha_feedback TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_asistente_feedback_mensaje
        FOREIGN KEY (id_mensaje)
        REFERENCES asistente_mensajes(id_mensaje)
        ON UPDATE CASCADE
        ON DELETE CASCADE
);

CREATE INDEX idx_asistente_feedback_mensaje
ON asistente_feedback(id_mensaje);

-- ===============================================================
-- ASISTENTE IA - CONFIGURACIÓN
-- Permite activar/desactivar IA, modo admin, tono, etc.
-- ===============================================================

CREATE TABLE asistente_configuracion (
    id_config BIGINT AUTO_INCREMENT PRIMARY KEY,

    clave VARCHAR(100) NOT NULL UNIQUE,

    valor TEXT NOT NULL,

    descripcion VARCHAR(255),

    fecha_actualizacion TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO asistente_configuracion (clave, valor, descripcion) VALUES
(
    'asistente_activo',
    'true',
    'Activa o desactiva el asistente personal de la aplicación'
),
(
    'asistente_nombre',
    'Compi',
    'Nombre visible del asistente IA'
),
(
    'asistente_tono',
    'amable, claro, cercano y profesional',
    'Tono de comunicación del asistente'
),
(
    'asistente_puede_ver_pedidos',
    'true',
    'Permite al asistente consultar pedidos del usuario autenticado'
),
(
    'asistente_puede_ver_solicitudes',
    'true',
    'Permite al asistente consultar solicitudes de adopción del usuario autenticado'
),
(
    'asistente_puede_ver_donaciones',
    'true',
    'Permite al asistente consultar historial de donaciones'
),
(
    'asistente_puede_ver_documentos',
    'true',
    'Permite al asistente consultar estado de documentos PDF de adopción'
),
(
    'asistente_puede_escalar_a_admin',
    'true',
    'Permite al asistente recomendar contactar con administración si no puede resolver una duda'
);

-- ===============================================================
-- NOTIFICACIONES EXTRA PARA IA / DOCUMENTOS
-- ===============================================================

ALTER TABLE notificaciones
ADD COLUMN leida TINYINT(1) NOT NULL DEFAULT 0;

ALTER TABLE notificaciones
ADD COLUMN canal VARCHAR(50) DEFAULT 'EMAIL';

ALTER TABLE notificaciones
ADD COLUMN prioridad VARCHAR(50) DEFAULT 'NORMAL';

CREATE INDEX idx_notificaciones_leida
ON notificaciones(leida);

CREATE INDEX idx_notificaciones_prioridad
ON notificaciones(prioridad);

-- ===============================================================
-- FIN DE AMPLIACIÓN DOCUMENTOS + ASISTENTE IA
-- ===============================================================



-- ===============================================================
-- AMPLIACION FINAL: ESPECIALISTAS / VETERINARIOS / COMUNIDAD PERFIL
-- Añadido sin eliminar datos existentes.
-- Contraseña de prueba igual que el resto de usuarios iniciales.
-- ===============================================================

INSERT IGNORE INTO roles (nombre) VALUES ('ESPECIALISTA');

ALTER TABLE usuarios ADD COLUMN foto_perfil VARCHAR(600) NULL;
ALTER TABLE usuarios ADD COLUMN nombre_publico VARCHAR(100) NULL;
ALTER TABLE usuarios ADD COLUMN biografia VARCHAR(255) NULL;

CREATE TABLE IF NOT EXISTS especialistas_cita (
    id_especialista INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NULL,
    nombre VARCHAR(150) NOT NULL,
    especialidad VARCHAR(120) NOT NULL,
    tipo VARCHAR(60) NOT NULL DEFAULT 'VETERINARIO',
    email VARCHAR(190) NULL,
    telefono VARCHAR(50) NULL,
    descripcion TEXT NULL,
    imagen VARCHAR(600) NULL,
    resumen VARCHAR(500) NULL,
    historia TEXT NULL,
    experiencia VARCHAR(255) NULL,
    formacion VARCHAR(255) NULL,
    horario VARCHAR(255) NULL,
    servicios TEXT NULL,
    activo TINYINT(1) NOT NULL DEFAULT 1,
    visible TINYINT(1) NOT NULL DEFAULT 1,
    orden INT NOT NULL DEFAULT 0,
    INDEX idx_especialistas_tipo (tipo),
    INDEX idx_especialistas_email (email),
    INDEX idx_especialistas_usuario (id_usuario)
);

ALTER TABLE especialistas_cita ADD COLUMN id_usuario INT NULL;
ALTER TABLE especialistas_cita ADD COLUMN imagen VARCHAR(600) NULL;
ALTER TABLE especialistas_cita ADD COLUMN resumen VARCHAR(500) NULL;
ALTER TABLE especialistas_cita ADD COLUMN historia TEXT NULL;
ALTER TABLE especialistas_cita ADD COLUMN experiencia VARCHAR(255) NULL;
ALTER TABLE especialistas_cita ADD COLUMN formacion VARCHAR(255) NULL;
ALTER TABLE especialistas_cita ADD COLUMN horario VARCHAR(255) NULL;
ALTER TABLE especialistas_cita ADD COLUMN servicios TEXT NULL;
ALTER TABLE especialistas_cita ADD COLUMN visible TINYINT(1) NOT NULL DEFAULT 1;
ALTER TABLE especialistas_cita ADD COLUMN orden INT NOT NULL DEFAULT 0;

INSERT IGNORE INTO usuarios (nombre, email, password, telefono, direccion, foto_perfil, nombre_publico, biografia) VALUES
('Dra. Laura Martín', 'veterinaria@adopta.com', '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6', '923300101', 'Centro AdoptaUnCompañero', '/img/avatar-gato.svg', 'Dra. Laura Martín', 'Veterinaria general del centro.'),
('Dr. Sergio Pérez', 'etologia@adopta.com', '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6', '923300102', 'Centro AdoptaUnCompañero', '/img/avatar-perro.svg', 'Dr. Sergio Pérez', 'Especialista en etología y comportamiento animal.'),
('Dra. Ana Ruiz', 'nutricion@adopta.com', '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6', '923300103', 'Centro AdoptaUnCompañero', '/img/avatar-conejo.svg', 'Dra. Ana Ruiz', 'Especialista en nutrición animal.'),
('Dra. Marta Gómez', 'felina@adopta.com', '$2a$12$ADsrcfWYwiZnhSE8fvf9ZeoqOUiYAivBNLN4pP6u/p9ZQnb37rsa6', '923300104', 'Centro AdoptaUnCompañero', '/img/avatar-gato.svg', 'Dra. Marta Gómez', 'Veterinaria especializada en gatos.');

INSERT IGNORE INTO usuario_roles (id_usuario, id_rol)
SELECT u.id_usuario, r.id_rol
FROM usuarios u
JOIN roles r ON r.nombre = 'ESPECIALISTA'
WHERE u.email IN ('veterinaria@adopta.com','etologia@adopta.com','nutricion@adopta.com','felina@adopta.com');

INSERT IGNORE INTO especialistas_cita (nombre, especialidad, tipo, email, telefono, descripcion, imagen, resumen, historia, experiencia, formacion, horario, servicios, activo, visible, orden)
VALUES
('Dra. Laura Martín', 'Veterinaria general', 'VETERINARIO', 'veterinaria@adopta.com', '923300101', 'Revisiones generales, vacunas, prevención y orientación clínica básica.', '/img/avatar-gato.svg', 'Veterinaria general para revisiones, vacunas y orientación clínica.', 'Profesional con experiencia en medicina preventiva y atención primaria de animales de compañía.', 'Medicina preventiva y atención primaria', 'Graduada en Veterinaria', 'Lunes a viernes de 10:00 a 14:00', 'Revisiones, vacunas, prevención, orientación clínica', 1, 1, 1),
('Dr. Sergio Pérez', 'Etología y comportamiento', 'ESPECIALISTA', 'etologia@adopta.com', '923300102', 'Especialista en conducta, adaptación al hogar, ansiedad y socialización.', '/img/avatar-perro.svg', 'Especialista en comportamiento y adaptación al hogar.', 'Ayuda a familias adoptantes con adaptación, ansiedad, socialización y problemas de conducta.', 'Etología y modificación de conducta', 'Máster en Etología Clínica', 'Martes y jueves de 16:00 a 20:00', 'Conducta, ansiedad, socialización, adaptación', 1, 1, 2),
('Dra. Ana Ruiz', 'Nutrición animal', 'ESPECIALISTA', 'nutricion@adopta.com', '923300103', 'Asesoramiento sobre alimentación, peso, dietas y cuidados nutricionales.', '/img/avatar-conejo.svg', 'Especialista en nutrición, control de peso y dietas.', 'Diseña pautas alimentarias adaptadas a cada animal, edad y estado de salud.', 'Nutrición animal y dietética', 'Especialización en nutrición clínica', 'Lunes y miércoles de 16:00 a 19:00', 'Dietas, peso, alimentación, intolerancias', 1, 1, 3),
('Dra. Marta Gómez', 'Veterinaria felina', 'VETERINARIO', 'felina@adopta.com', '923300104', 'Atención especializada para gatos, revisiones y cuidados preventivos.', '/img/avatar-gato.svg', 'Veterinaria especializada en gatos.', 'Profesional centrada en bienestar felino, medicina preventiva y manejo respetuoso del gato.', 'Medicina felina', 'Especialización en clínica felina', 'Viernes de 10:00 a 14:00', 'Revisiones felinas, prevención, bienestar, vacunas', 1, 1, 4);

UPDATE especialistas_cita e
JOIN usuarios u ON LOWER(u.email) = LOWER(e.email)
SET e.id_usuario = u.id_usuario;

ALTER TABLE citas_adopcion MODIFY id_solicitud INT NULL;
ALTER TABLE citas_adopcion ADD COLUMN tipo_cita VARCHAR(60) NOT NULL DEFAULT 'ADOPCION';
ALTER TABLE citas_adopcion ADD COLUMN id_usuario_directo INT NULL;
ALTER TABLE citas_adopcion ADD COLUMN id_especialista INT NULL;
ALTER TABLE citas_adopcion ADD COLUMN nombre_mascota VARCHAR(150) NULL;
ALTER TABLE citas_adopcion ADD COLUMN especie_mascota VARCHAR(80) NULL;
ALTER TABLE citas_adopcion ADD COLUMN edad_mascota VARCHAR(50) NULL;
ALTER TABLE citas_adopcion ADD COLUMN sexo_mascota VARCHAR(50) NULL;
ALTER TABLE citas_adopcion ADD COLUMN peso_mascota VARCHAR(50) NULL;
ALTER TABLE citas_adopcion ADD COLUMN motivo_consulta VARCHAR(190) NULL;
ALTER TABLE citas_adopcion ADD COLUMN sintomas TEXT NULL;
ALTER TABLE citas_adopcion ADD COLUMN historial_medico TEXT NULL;
ALTER TABLE citas_adopcion ADD COLUMN preferencia_horaria VARCHAR(120) NULL;
ALTER TABLE citas_adopcion ADD COLUMN lugar VARCHAR(255) NULL;
ALTER TABLE citas_adopcion ADD COLUMN estado VARCHAR(50) NOT NULL DEFAULT 'SOLICITADA';
ALTER TABLE citas_adopcion ADD COLUMN pdf_cita VARCHAR(500) NULL;
ALTER TABLE citas_adopcion ADD COLUMN email_cita_enviado TINYINT(1) NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS citas_especialista_bloqueos (
    id_bloqueo BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_especialista INT NOT NULL,
    inicio DATETIME NOT NULL,
    fin DATETIME NOT NULL,
    motivo VARCHAR(255) NULL,
    fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_bloqueo_especialista (id_especialista, inicio, fin)
);

CREATE TABLE IF NOT EXISTS foro_perfiles (
    id_usuario INT PRIMARY KEY,
    nombre_publico VARCHAR(80) NULL,
    foto_perfil VARCHAR(600) NULL,
    biografia VARCHAR(255) NULL,
    actualizado TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO foro_perfiles (id_usuario, nombre_publico, foto_perfil, biografia)
SELECT id_usuario, nombre_publico, foto_perfil, biografia
FROM usuarios
WHERE email IN ('veterinaria@adopta.com','etologia@adopta.com','nutricion@adopta.com','felina@adopta.com')
ON DUPLICATE KEY UPDATE
    nombre_publico = VALUES(nombre_publico),
    foto_perfil = VALUES(foto_perfil),
    biografia = VALUES(biografia);

CREATE TABLE IF NOT EXISTS foro_mensajes (
    id_mensaje BIGINT AUTO_INCREMENT PRIMARY KEY,
    sala VARCHAR(30) NOT NULL DEFAULT 'GENERAL',
    id_usuario INT NULL,
    usuario_nombre VARCHAR(190) NULL,
    usuario_email VARCHAR(190) NULL,
    alias_visitante VARCHAR(80) NULL,
    id_destinatario INT NULL,
    destinatario_nombre VARCHAR(190) NULL,
    soporte_key VARCHAR(120) NULL,
    soporte_etiqueta VARCHAR(80) NULL,
    soporte_estado VARCHAR(30) NULL,
    mensaje TEXT NULL,
    tipo VARCHAR(30) NOT NULL DEFAULT 'TEXTO',
    adjunto_url VARCHAR(600) NULL,
    adjunto_nombre VARCHAR(255) NULL,
    encuesta_json TEXT NULL,
    reacciones_json TEXT NULL,
    editado BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_editado TIMESTAMP NULL,
    oculto BOOLEAN NOT NULL DEFAULT FALSE,
    reportado BOOLEAN NOT NULL DEFAULT FALSE,
    reportes INT NOT NULL DEFAULT 0,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_foro_sala_fecha (sala, fecha)
);

CREATE TABLE IF NOT EXISTS foro_solicitudes_privado (
    id_solicitud BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_solicitante INT NOT NULL,
    id_destinatario INT NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta TIMESTAMP NULL,
    UNIQUE KEY uk_foro_solicitud_pareja (id_solicitante, id_destinatario)
);

CREATE TABLE IF NOT EXISTS foro_bloqueos (
    id_bloqueo BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_bloqueador INT NOT NULL,
    id_bloqueado INT NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_foro_bloqueo (id_bloqueador, id_bloqueado)
);
