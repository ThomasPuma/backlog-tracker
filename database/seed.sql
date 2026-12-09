-- Datos de prueba iniciales (solo si la tabla obra está vacía)
INSERT INTO obra (titulo, tipo, subtipo, autor, anio, imagen_url, unidad, total_unidades, progreso_actual, estado, puntuacion, notas_generales)
SELECT * FROM (VALUES
    ('El Camino de los Reyes', 'LIBRO', 'NOVELA', 'Brandon Sanderson', 2010, 'https://covers.openlibrary.org/b/isbn/9780765326355-M.jpg', 'paginas', 1200, 420, 'EN_PROGRESO', NULL, 'Archivo de las Tormentas #1'),
    ('Berserk', 'LIBRO', 'MANGA', 'Kentaro Miura', 1989, 'https://cdn.myanimelist.net/images/manga/1/157897.jpg', 'capitulos', NULL, 110, 'EN_PROGRESO', 10, 'Arco de la Edad Dorada increíble (en publicación)'),
    ('Frieren: Beyond Journey''s End', 'ANIME', NULL, 'Madhouse', 2023, 'https://cdn.myanimelist.net/images/anime/1015/138006.jpg', 'episodios', 28, 28, 'COMPLETADO', 10, 'Excelente ritmo y banda sonora'),
    ('Severance', 'SERIE', NULL, 'Apple TV+', 2022, 'https://static.tvmaze.com/uploads/images/medium_portrait/393/984624.jpg', 'episodios', 19, 9, 'EN_PROGRESO', 9, 'Temporada 1 terminada, tremendo final'),
    ('Elden Ring', 'VIDEOJUEGO', NULL, 'FromSoftware', 2022, 'https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1245620/capsule_231x87.jpg', 'horas', NULL, 45, 'EN_PROGRESO', 9, 'Explorando Altus Plateau'),
    ('El Nombre del Viento', 'LIBRO', 'NOVELA', 'Patrick Rothfuss', 2007, 'https://covers.openlibrary.org/b/isbn/9780756404741-M.jpg', 'paginas', 880, 0, 'PENDIENTE', NULL, 'Crónica del Asesino de Reyes #1')
) AS datos(titulo, tipo, subtipo, autor, anio, imagen_url, unidad, total_unidades, progreso_actual, estado, puntuacion, notas_generales)
WHERE NOT EXISTS (SELECT 1 FROM obra);

INSERT INTO registro_avance (obra_id, cantidad_avanzada, nota)
SELECT id, 45, 'Llegué a la capital Leyndell tras derrotar a Radahn'
FROM obra
WHERE titulo = 'Elden Ring'
  AND NOT EXISTS (SELECT 1 FROM registro_avance WHERE obra_id = obra.id);

INSERT INTO registro_avance (obra_id, cantidad_avanzada, nota)
SELECT id, 120, 'Terminada la Parte 2 del libro, los capítulos de Kaladin son buenísimos'
FROM obra
WHERE titulo = 'El Camino de los Reyes'
  AND NOT EXISTS (SELECT 1 FROM registro_avance WHERE obra_id = obra.id);
