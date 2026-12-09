-- ============================================================
-- BACKLOG TRACKER - Esquema de Base de Datos (PostgreSQL)
-- Seguimiento personal de videojuegos, anime, series y lectura.
-- ============================================================

CREATE TABLE IF NOT EXISTS obra (
    id              BIGSERIAL PRIMARY KEY,
    titulo          VARCHAR(150) NOT NULL,
    tipo            VARCHAR(20)  NOT NULL
        CHECK (tipo IN ('VIDEOJUEGO', 'ANIME', 'SERIE', 'LIBRO')),
    subtipo         VARCHAR(30),
    autor           VARCHAR(150),
    anio            INT CHECK (anio IS NULL OR (anio >= 1900 AND anio <= 2100)),
    imagen_url      VARCHAR(500),
    unidad          VARCHAR(20)  NOT NULL
        CHECK (unidad IN ('horas', 'episodios', 'paginas', 'capitulos')),
    total_unidades  INT          CHECK (total_unidades IS NULL OR total_unidades > 0),
    progreso_actual INT          NOT NULL DEFAULT 0
        CHECK (progreso_actual >= 0 AND (total_unidades IS NULL OR progreso_actual <= total_unidades)),
    estado          VARCHAR(20)  NOT NULL DEFAULT 'PENDIENTE'
        CHECK (estado IN ('PENDIENTE', 'EN_PROGRESO', 'COMPLETADO', 'ABANDONADO')),
    puntuacion      INT
        CHECK (puntuacion IS NULL OR (puntuacion >= 1 AND puntuacion <= 10)),
    notas_generales TEXT,
    creado_en       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    actualizado_en  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS registro_avance (
    id                BIGSERIAL PRIMARY KEY,
    obra_id           BIGINT      NOT NULL REFERENCES obra(id) ON DELETE CASCADE,
    cantidad_avanzada INT         NOT NULL CHECK (cantidad_avanzada > 0),
    nota              TEXT,
    registrado_en     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Índices para acelerar filtros frecuentes y el JOIN del historial
CREATE INDEX IF NOT EXISTS idx_obra_tipo ON obra(tipo);
CREATE INDEX IF NOT EXISTS idx_obra_subtipo ON obra(subtipo);
CREATE INDEX IF NOT EXISTS idx_obra_estado ON obra(estado);
CREATE INDEX IF NOT EXISTS idx_registro_avance_obra ON registro_avance(obra_id, registrado_en DESC);
