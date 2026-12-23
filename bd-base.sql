-- =====================================================================
-- Sistema de Cine · esquema y semilla
-- Corre desde cero sobre una base vacía llamada "cine":
--   createdb -U postgres cine
--   psql -U postgres -d cine -f bd-base.sql
-- Se puede volver a ejecutar: borra las tablas y las crea de nuevo.
-- =====================================================================

DROP TABLE IF EXISTS reserva_detalle CASCADE;
DROP TABLE IF EXISTS reserva CASCADE;
DROP TABLE IF EXISTS pelicula CASCADE;
DROP TABLE IF EXISTS director CASCADE;
DROP TABLE IF EXISTS cliente CASCADE;
DROP TABLE IF EXISTS usuario CASCADE;

-- ---------------------------------------------------------------------
-- director: directores de cine. Se usa en el select del formulario de
-- películas y en el listado (nombre del director junto a cada película).
-- ---------------------------------------------------------------------
CREATE TABLE director (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre        VARCHAR(120) NOT NULL,
    nacionalidad  VARCHAR(60)  NOT NULL,
    creado_en     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_director_nombre UNIQUE (nombre),
    CONSTRAINT ck_director_nombre CHECK (length(trim(nombre)) >= 2)
);

-- ---------------------------------------------------------------------
-- pelicula: entidad principal (CRUD completo) de la cartelera.
-- codigo: 13 dígitos con dígito de control (formato EAN-13).
-- boletos_*: boletos a la venta y cuántos quedan libres.
-- origen indica quién la registró: el propio cine o la Distribuidora
-- Nacional de Cine (sistema externo, por SOAP).
-- ---------------------------------------------------------------------
CREATE TABLE pelicula (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo               VARCHAR(13)   NOT NULL,
    titulo               VARCHAR(200)  NOT NULL,
    director_id          BIGINT        NOT NULL REFERENCES director (id),
    anio_estreno         SMALLINT      NOT NULL,
    genero               VARCHAR(20)   NOT NULL,
    precio_entrada       NUMERIC(10,2) NOT NULL,
    boletos_total        INTEGER       NOT NULL,
    boletos_disponibles  INTEGER       NOT NULL,
    origen               VARCHAR(15)   NOT NULL DEFAULT 'CINE',
    creado_en            TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_pelicula_codigo     UNIQUE (codigo),
    CONSTRAINT ck_pelicula_codigo     CHECK (codigo ~ '^[0-9]{13}$'),
    CONSTRAINT ck_pelicula_titulo     CHECK (length(trim(titulo)) >= 2),
    CONSTRAINT ck_pelicula_anio       CHECK (anio_estreno BETWEEN 1888 AND 2100),
    CONSTRAINT ck_pelicula_genero     CHECK (genero IN ('ACCION', 'COMEDIA', 'DRAMA', 'TERROR', 'ROMANCE',
                                                        'CIENCIA_FICCION', 'ANIMACION', 'DOCUMENTAL')),
    CONSTRAINT ck_pelicula_precio     CHECK (precio_entrada >= 0),
    CONSTRAINT ck_pelicula_total      CHECK (boletos_total BETWEEN 0 AND 1000),
    CONSTRAINT ck_pelicula_disponible CHECK (boletos_disponibles BETWEEN 0 AND boletos_total),
    CONSTRAINT ck_pelicula_origen     CHECK (origen IN ('CINE', 'DISTRIBUIDORA'))
);

-- Búsqueda por título sin distinguir mayúsculas (filtro del listado).
CREATE INDEX ix_pelicula_titulo ON pelicula (lower(titulo));
-- Las FK no crean índice solas en PostgreSQL: acelera el JOIN con director.
CREATE INDEX ix_pelicula_director ON pelicula (director_id);

-- ---------------------------------------------------------------------
-- cliente: personas que reservan boletos.
-- ---------------------------------------------------------------------
CREATE TABLE cliente (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cedula          VARCHAR(10)  NOT NULL,
    nombre          VARCHAR(80)  NOT NULL,
    apellido        VARCHAR(80)  NOT NULL,
    correo          VARCHAR(120) NOT NULL,
    telefono        VARCHAR(10),
    fecha_registro  DATE         NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT uq_cliente_cedula   UNIQUE (cedula),
    CONSTRAINT uq_cliente_correo   UNIQUE (correo),
    CONSTRAINT ck_cliente_cedula   CHECK (cedula ~ '^[0-9]{10}$'),
    CONSTRAINT ck_cliente_correo   CHECK (correo ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'),
    CONSTRAINT ck_cliente_telefono CHECK (telefono IS NULL OR telefono ~ '^0[0-9]{8,9}$')
);

-- ---------------------------------------------------------------------
-- reserva y reserva_detalle: una reserva lleva una o varias películas
-- (con la cantidad de boletos de cada una). Se crean en una sola
-- transacción que también descuenta los boletos disponibles.
-- Al cancelar se reponen los boletos y se cobra un recargo si es tarde.
-- ---------------------------------------------------------------------
CREATE TABLE reserva (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cliente_id         BIGINT        NOT NULL REFERENCES cliente (id),
    fecha_reserva      DATE          NOT NULL DEFAULT CURRENT_DATE,
    fecha_funcion      DATE          NOT NULL,
    fecha_cancelacion  DATE,
    estado             VARCHAR(10)   NOT NULL DEFAULT 'ACTIVA',
    recargo            NUMERIC(10,2) NOT NULL DEFAULT 0,
    CONSTRAINT ck_reserva_estado  CHECK (estado IN ('ACTIVA', 'CANCELADA')),
    CONSTRAINT ck_reserva_plazo   CHECK (fecha_funcion > fecha_reserva
                                         AND fecha_funcion <= fecha_reserva + 30),
    CONSTRAINT ck_reserva_real    CHECK (fecha_cancelacion IS NULL OR fecha_cancelacion >= fecha_reserva),
    CONSTRAINT ck_reserva_cierre  CHECK ((estado = 'ACTIVA' AND fecha_cancelacion IS NULL)
                                      OR (estado = 'CANCELADA' AND fecha_cancelacion IS NOT NULL)),
    CONSTRAINT ck_reserva_recargo CHECK (recargo >= 0)
);

CREATE INDEX ix_reserva_cliente ON reserva (cliente_id);

CREATE TABLE reserva_detalle (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reserva_id   BIGINT  NOT NULL REFERENCES reserva (id) ON DELETE CASCADE,
    pelicula_id  BIGINT  NOT NULL REFERENCES pelicula (id),
    cantidad     INTEGER NOT NULL,
    CONSTRAINT uq_detalle_pelicula UNIQUE (reserva_id, pelicula_id),
    CONSTRAINT ck_detalle_cantidad CHECK (cantidad BETWEEN 1 AND 5)
);

CREATE INDEX ix_detalle_pelicula ON reserva_detalle (pelicula_id);

-- ---------------------------------------------------------------------
-- usuario: personal que entra al sistema (inicio de sesión con JWT).
-- El administrador NO va aquí: la aplicación lo crea al arrancar con las
-- variables de entorno ADMIN_USUARIO y ADMIN_CLAVE, así su clave nunca
-- queda en Git. Las cuentas de la semilla no tienen clave (password_hash
-- NULL y activo = false): sirven de ejemplo hasta que se les asigne una.
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cedula         VARCHAR(10)  NOT NULL,
    username       VARCHAR(50)  NOT NULL,
    nombre         VARCHAR(120) NOT NULL,
    password_hash  VARCHAR(200),
    rol            VARCHAR(15)  NOT NULL DEFAULT 'TAQUILLERO',
    activo         BOOLEAN      NOT NULL DEFAULT TRUE,
    creado_en      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_usuario_cedula   UNIQUE (cedula),
    CONSTRAINT ck_usuario_cedula   CHECK (cedula ~ '^[0-9]{10}$'),
    CONSTRAINT uq_usuario_username UNIQUE (username),
    CONSTRAINT ck_usuario_username CHECK (username ~ '^[a-z0-9._-]{3,50}$'),
    CONSTRAINT ck_usuario_rol      CHECK (rol IN ('ADMIN', 'TAQUILLERO')),
    CONSTRAINT ck_usuario_activo   CHECK (NOT activo OR password_hash IS NOT NULL)
);

-- =====================================================================
-- Semilla (5 registros o más por tabla)
-- =====================================================================
INSERT INTO director (nombre, nacionalidad) VALUES
    ('Guillermo del Toro',  'Mexicana'),
    ('Sebastián Cordero',   'Ecuatoriana'),
    ('Alfonso Cuarón',      'Mexicana'),
    ('Christopher Nolan',   'Británica'),
    ('Greta Gerwig',        'Estadounidense'),
    ('Tania Hermida',       'Ecuatoriana'),
    ('Hayao Miyazaki',      'Japonesa');

-- Los códigos son de 13 dígitos con dígito de control válido.
INSERT INTO pelicula (codigo, titulo, director_id, anio_estreno, genero, precio_entrada,
                      boletos_total, boletos_disponibles, origen) VALUES
    ('9780307474728', 'El laberinto del fauno',  1, 2006, 'DRAMA',           5.50,  80,  79, 'CINE'),
    ('9789978670019', 'Ratas, ratones, rateros', 2, 1999, 'DRAMA',           4.50,  60,  59, 'CINE'),
    ('9780525433422', 'Gravity',                 3, 2013, 'CIENCIA_FICCION', 6.00,  70,  70, 'CINE'),
    ('9788437604572', 'Interstellar',            4, 2014, 'CIENCIA_FICCION', 6.50,  40,   1, 'CINE'),
    ('9789561123410', 'Lady Bird',               5, 2017, 'COMEDIA',         5.00,  50,  50, 'CINE'),
    ('9789978770016', 'Qué tan lejos',           6, 2006, 'DRAMA',           4.00,  40,  40, 'DISTRIBUIDORA'),
    ('9780062316097', 'El viaje de Chihiro',     7, 2001, 'ANIMACION',       5.50, 100, 100, 'DISTRIBUIDORA'),
    ('9788497592208', 'Dunkerque',               4, 2017, 'ACCION',          6.00,  60,  60, 'CINE');

-- Cédulas ecuatorianas válidas (módulo 10).
INSERT INTO cliente (cedula, nombre, apellido, correo, telefono, fecha_registro) VALUES
    ('1710034065', 'María',  'Quishpe',  'maria.quishpe@correo.ec',  '0991112233', DATE '2026-09-01'),
    ('0931811087', 'Jorge',  'Villacís', 'jorge.villacis@correo.ec', NULL,         DATE '2026-09-15'),
    ('1713175071', 'Lucía',  'Andrade',  'lucia.andrade@correo.ec',  '0987654321', DATE '2026-10-02'),
    ('0150000214', 'Pablo',  'Cevallos', 'pablo.cevallos@correo.ec', '022555123',  DATE '2026-10-20'),
    ('1712345675', 'Andrés', 'Guamán',   'andres.guaman@correo.ec',  '0995550000', DATE '2026-11-05');

-- Reservas: los boletos de las reservas ACTIVA ya están descontados en boletos_disponibles.
-- Interstellar queda con 1 boleto (función casi agotada): sirve para probar el rollback.
-- Recargo al cancelar: 0 con 2+ días de anticipación, 1,00 el día anterior, 2,50 el mismo día.
INSERT INTO reserva (cliente_id, fecha_reserva, fecha_funcion, fecha_cancelacion, estado, recargo) VALUES
    (1, DATE '2026-11-02', DATE '2026-11-16', DATE '2026-11-10', 'CANCELADA', 0.00),
    (2, DATE '2026-11-10', DATE '2026-11-24', DATE '2026-11-24', 'CANCELADA', 2.50),
    (3, DATE '2026-11-20', DATE '2026-12-04', DATE '2026-12-03', 'CANCELADA', 1.00),
    (1, DATE '2026-12-01', DATE '2026-12-15', NULL,              'ACTIVA',    0.00),
    (4, DATE '2026-12-03', DATE '2026-12-17', NULL,              'ACTIVA',    0.00),
    (5, DATE '2026-12-05', DATE '2026-12-19', NULL,              'ACTIVA',    0.00);

INSERT INTO reserva_detalle (reserva_id, pelicula_id, cantidad) VALUES
    (1, 3, 2),
    (2, 5, 1),
    (3, 7, 3),
    (4, 1, 1),
    (5, 2, 1),
    (6, 4, 1);

INSERT INTO usuario (cedula, username, nombre, password_hash, rol, activo) VALUES
    ('1704567898', 'cmora',     'Carla Mora',       NULL, 'TAQUILLERO', FALSE),
    ('0912345675', 'dparedes',  'Diego Paredes',    NULL, 'TAQUILLERO', FALSE),
    ('0109876540', 'elopez',    'Elena López',      NULL, 'TAQUILLERO', FALSE),
    ('1807654320', 'fsalazar',  'Fernando Salazar', NULL, 'TAQUILLERO', FALSE),
    ('0605432103', 'gtorres',   'Gabriela Torres',  NULL, 'TAQUILLERO', FALSE);
