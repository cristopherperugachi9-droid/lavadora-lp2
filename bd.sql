-- =====================================================================
-- Lavadora de Autos · Sistema de turnos de lavado (Tema 4)
-- Crea desde cero las 2 tablas del módulo: bahia y turno.
--   psql -U postgres -d lavadora -f bd.sql
-- Se puede volver a ejecutar: borra las dos tablas y las crea de nuevo.
-- Las tablas del proyecto base (usuario, etc.) están en bd-base.sql.
-- =====================================================================

-- El archivo está en UTF-8: evita que las tildes se dañen con psql en Windows.
SET client_encoding = 'UTF8';

BEGIN;

-- Primero la tabla hija (turno), porque tiene la FK hacia bahia.
DROP TABLE IF EXISTS turno;
DROP TABLE IF EXISTS bahia;

-- ---------------------------------------------------------------------
-- bahia: espacio físico donde se lava el vehículo (tabla relacionada).
-- ---------------------------------------------------------------------
CREATE TABLE bahia (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre  VARCHAR(60)   NOT NULL,
    tarifa  NUMERIC(10,2) NOT NULL,
    CONSTRAINT uq_bahia_nombre UNIQUE (nombre),
    CONSTRAINT ck_bahia_nombre CHECK (length(trim(nombre)) >= 2),
    CONSTRAINT ck_bahia_tarifa CHECK (tarifa > 0)
);

-- ---------------------------------------------------------------------
-- turno: turno de lavado de un vehículo en una bahía (tabla principal).
-- ---------------------------------------------------------------------
CREATE TABLE turno (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo          VARCHAR(8)   NOT NULL,
    placa           VARCHAR(8)   NOT NULL,
    cliente_nombre  VARCHAR(120) NOT NULL,
    fecha_ingreso   TIMESTAMP    NOT NULL,
    minutos         INTEGER      NOT NULL,
    estado          VARCHAR(10)  NOT NULL,
    bahia_id        BIGINT       NOT NULL,
    CONSTRAINT fk_turno_bahia   FOREIGN KEY (bahia_id) REFERENCES bahia (id),
    CONSTRAINT uq_turno_codigo  UNIQUE (codigo),
    CONSTRAINT ck_turno_codigo  CHECK (codigo ~ '^LVD-[0-9]{4}$'),
    CONSTRAINT ck_turno_placa   CHECK (placa ~ '^[A-Z]{3}-[0-9]{4}$'),
    CONSTRAINT ck_turno_cliente CHECK (length(trim(cliente_nombre)) >= 2),
    CONSTRAINT ck_turno_minutos CHECK (minutos BETWEEN 10 AND 240),
    CONSTRAINT ck_turno_estado  CHECK (estado IN ('EN_PROCESO', 'TERMINADO'))
);

-- Las FK no crean índice solas en PostgreSQL: acelera el JOIN con bahia.
CREATE INDEX ix_turno_bahia ON turno (bahia_id);

-- Última barrera de la regla de negocio: el índice UNIQUE es parcial, solo mira
-- los turnos EN_PROCESO, así que una bahía puede tener muchos TERMINADO pero
-- un único turno EN_PROCESO.
CREATE UNIQUE INDEX uq_turno_bahia_en_proceso ON turno (bahia_id) WHERE estado = 'EN_PROCESO';

-- =====================================================================
-- Semilla: 5 registros por tabla.
-- Quedan libres las bahías 3, 4 y 5 para probar turnos nuevos.
-- =====================================================================
INSERT INTO bahia (nombre, tarifa) VALUES
    ('Bahía 1 · Lavado exprés',      6.00),
    ('Bahía 2 · Lavado completo',   12.50),
    ('Bahía 3 · Lavado de motor',   18.00),
    ('Bahía 4 · Encerado y pulido', 25.00),
    ('Bahía 5 · Vehículos grandes', 20.00);

-- El bahia_id se busca por nombre: no depende de qué id asignó la base.
INSERT INTO turno (codigo, placa, cliente_nombre, fecha_ingreso, minutos, estado, bahia_id)
SELECT t.codigo, t.placa, t.cliente, t.ingreso, t.minutos, t.estado, b.id
FROM (VALUES
    ('LVD-0001', 'PBA-1234', 'María Quishpe',   TIMESTAMP '2026-12-21 08:30:00',  30, 'TERMINADO',  'Bahía 1 · Lavado exprés'),
    ('LVD-0002', 'GSK-4821', 'Jorge Villacís',  TIMESTAMP '2026-12-21 09:15:00',  60, 'TERMINADO',  'Bahía 2 · Lavado completo'),
    ('LVD-0003', 'PCD-7750', 'Lucía Andrade',   TIMESTAMP '2026-12-22 10:00:00',  90, 'TERMINADO',  'Bahía 3 · Lavado de motor'),
    ('LVD-0004', 'TBE-3096', 'Pablo Cevallos',  TIMESTAMP '2026-12-23 08:45:00',  25, 'EN_PROCESO', 'Bahía 1 · Lavado exprés'),
    ('LVD-0005', 'IBC-5518', 'Andrés Guamán',   TIMESTAMP '2026-12-23 09:10:00',  75, 'EN_PROCESO', 'Bahía 2 · Lavado completo')
) AS t (codigo, placa, cliente, ingreso, minutos, estado, bahia)
JOIN bahia b ON b.nombre = t.bahia
ORDER BY t.codigo;

COMMIT;
