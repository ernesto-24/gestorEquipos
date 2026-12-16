-- Tablas de Gestor de Equipos en SQLite Cloud (base listaAvatares.sqlite).
-- Se puede ejecutar varias veces: no borra nada que ya exista.
-- En la consola del panel, ejecutarlo dentro de la base (no en "All databases") con "Run all".
-- Ids: texto (uid de Firebase o UUID). Fechas: texto ISO (2026-12-12 / 2026-12-12T15:30:00Z). Booleanos: 0/1.

CREATE TABLE IF NOT EXISTS usuarios (
    id            TEXT PRIMARY KEY,           -- uid de Firebase
    nombre        TEXT NOT NULL,
    correo        TEXT NOT NULL UNIQUE,
    plan          TEXT NOT NULL DEFAULT 'GRATIS',
    estilo_avatar TEXT NOT NULL DEFAULT 'ADVENTURER'
);

CREATE TABLE IF NOT EXISTS plantillas (
    id         TEXT PRIMARY KEY,
    nombre     TEXT NOT NULL,
    creador_id TEXT                           -- null = plantilla de la app
);

CREATE TABLE IF NOT EXISTS niveles_peso (
    id           TEXT PRIMARY KEY,
    plantilla_id TEXT NOT NULL,
    etiqueta     TEXT NOT NULL,
    valor        INTEGER NOT NULL,
    orden        INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_niveles_plantilla ON niveles_peso (plantilla_id);

CREATE TABLE IF NOT EXISTS proyectos (
    id                  TEXT PRIMARY KEY,
    nombre              TEXT NOT NULL,
    creador_id          TEXT NOT NULL,
    plantilla_id        TEXT,
    recompensas_activas INTEGER NOT NULL DEFAULT 0,
    creado_en           TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_proyectos_creador ON proyectos (creador_id);

CREATE TABLE IF NOT EXISTS miembros (
    proyecto_id TEXT NOT NULL,
    usuario_id  TEXT NOT NULL,
    PRIMARY KEY (proyecto_id, usuario_id)
);
CREATE INDEX IF NOT EXISTS idx_miembros_usuario ON miembros (usuario_id);

CREATE TABLE IF NOT EXISTS ciclos (
    id             TEXT PRIMARY KEY,
    proyecto_id    TEXT NOT NULL,
    meta           TEXT NOT NULL,
    inicio         TEXT NOT NULL,
    fin            TEXT NOT NULL,
    coordinador_id TEXT NOT NULL,
    cerrado        INTEGER NOT NULL DEFAULT 0,
    meta_cumplida  INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ciclos_proyecto ON ciclos (proyecto_id);

CREATE TABLE IF NOT EXISTS tareas (
    id             TEXT PRIMARY KEY,
    ciclo_id       TEXT NOT NULL,
    titulo         TEXT NOT NULL,
    descripcion    TEXT NOT NULL DEFAULT '',
    fecha_limite   TEXT NOT NULL,
    responsable_id TEXT,
    estado         TEXT NOT NULL DEFAULT 'PENDIENTE',
    fue_a_tiempo   INTEGER NOT NULL DEFAULT 0
);
-- Si la tabla ya existía: ALTER TABLE tareas ADD COLUMN descripcion TEXT NOT NULL DEFAULT ''
CREATE INDEX IF NOT EXISTS idx_tareas_ciclo ON tareas (ciclo_id);

-- Un voto por persona y tarea. El peso de la tarea es el nivel más votado.
CREATE TABLE IF NOT EXISTS votos (
    tarea_id   TEXT NOT NULL,
    usuario_id TEXT NOT NULL,
    nivel_id   TEXT NOT NULL,
    PRIMARY KEY (tarea_id, usuario_id)
);

CREATE TABLE IF NOT EXISTS entregas (
    id         TEXT PRIMARY KEY,
    tarea_id   TEXT NOT NULL,
    autor_id   TEXT NOT NULL,
    mensaje    TEXT NOT NULL,
    fecha      TEXT NOT NULL,
    revisor_id TEXT,
    aprobada   INTEGER                        -- null = sin revisar
);
CREATE INDEX IF NOT EXISTS idx_entregas_tarea ON entregas (tarea_id);

-- tipo: ARCHIVO (contenido = nombre del archivo), ENLACE (contenido = URL) o NOTA (contenido = texto).
CREATE TABLE IF NOT EXISTS adjuntos (
    id         TEXT PRIMARY KEY,
    entrega_id TEXT NOT NULL,
    tipo       TEXT NOT NULL,
    contenido  TEXT NOT NULL,
    archivo_id TEXT
);
CREATE INDEX IF NOT EXISTS idx_adjuntos_entrega ON adjuntos (entrega_id);

-- Archivos subidos (máximo 5 MB), separados para no descargarlos al sincronizar.
CREATE TABLE IF NOT EXISTS archivos (
    id        TEXT PRIMARY KEY,
    nombre    TEXT NOT NULL,
    tipo_mime TEXT NOT NULL,
    tamano    INTEGER NOT NULL,
    datos     TEXT NOT NULL                   -- contenido en Base64
);

-- Plantilla de la app.
INSERT OR IGNORE INTO plantillas (id, nombre, creador_id) VALUES ('pl1', 'Tallas de camiseta', NULL);
INSERT OR IGNORE INTO niveles_peso (id, plantilla_id, etiqueta, valor, orden) VALUES
    ('n1', 'pl1', 'S', 1, 1),
    ('n2', 'pl1', 'M', 2, 2),
    ('n3', 'pl1', 'L', 3, 3),
    ('n4', 'pl1', 'XL', 5, 4);

-- Borrado en cascada: al borrar una fila (desde la app o a mano en la consola), se borra todo lo que depende de ella.
CREATE TRIGGER IF NOT EXISTS borrar_proyecto AFTER DELETE ON proyectos BEGIN
    DELETE FROM miembros WHERE proyecto_id = OLD.id;
    DELETE FROM ciclos WHERE proyecto_id = OLD.id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_ciclo AFTER DELETE ON ciclos BEGIN
    DELETE FROM tareas WHERE ciclo_id = OLD.id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_tarea AFTER DELETE ON tareas BEGIN
    DELETE FROM votos WHERE tarea_id = OLD.id;
    DELETE FROM entregas WHERE tarea_id = OLD.id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_entrega AFTER DELETE ON entregas BEGIN
    DELETE FROM adjuntos WHERE entrega_id = OLD.id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_adjunto AFTER DELETE ON adjuntos WHEN OLD.archivo_id IS NOT NULL BEGIN
    DELETE FROM archivos WHERE id = OLD.archivo_id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_plantilla AFTER DELETE ON plantillas BEGIN
    DELETE FROM niveles_peso WHERE plantilla_id = OLD.id;
    UPDATE proyectos SET plantilla_id = NULL WHERE plantilla_id = OLD.id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_nivel AFTER DELETE ON niveles_peso BEGIN
    DELETE FROM votos WHERE nivel_id = OLD.id;
END;
CREATE TRIGGER IF NOT EXISTS borrar_usuario AFTER DELETE ON usuarios BEGIN
    DELETE FROM miembros WHERE usuario_id = OLD.id;
    DELETE FROM votos WHERE usuario_id = OLD.id;
END;
