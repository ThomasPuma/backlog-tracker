package cl.backlog.api.service;

import cl.backlog.api.dto.ResultadoCatalogoExterno;
import cl.backlog.api.model.TipoObra;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Consulta APIs públicas y gratuitas (sin API key) para autocompletar datos
 * de obras (título, portada, autor, año y total sugerido):
 *  - Anime / Manga: AniList API (GraphQL)
 *  - Series:        TVMaze API
 *  - Libros/Cómic:  Apple Books (títulos/portadas en español) + Open Library (páginas)
 *  - Videojuegos:   RAWG API (multiplataforma, vía RAWG_API_KEY) con respaldo de Steam Store
 */
@Service
public class CatalogoExternoService {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
        new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_MAP_TYPE =
        new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final String rawgApiKey;

    public CatalogoExternoService(@Value("${rawg.api-key:}") String rawgApiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(8));

        this.restClient = RestClient.builder()
            .requestFactory(factory)
            .defaultHeader("User-Agent", "BacklogTracker/1.0")
            .build();
        this.rawgApiKey = rawgApiKey != null ? rawgApiKey.trim() : "";
    }

    public List<ResultadoCatalogoExterno> buscar(TipoObra tipo, String subtipo, String consulta) {
        if (consulta == null || consulta.trim().length() < 2) {
            return List.of();
        }

        String q = consulta.trim();
        String subtipoNorm = (subtipo == null || subtipo.isBlank()) ? "" : subtipo.trim().toUpperCase();

        try {
            return switch (tipo) {
                case ANIME -> buscarEnAniList(q, "ANIME", TipoObra.ANIME, null, "episodios");
                case SERIE -> buscarEnTvMaze(q);
                case VIDEOJUEGO -> buscarVideojuegos(q);
                case LIBRO -> "MANGA".equals(subtipoNorm)
                    ? buscarEnAniList(q, "MANGA", TipoObra.LIBRO, "MANGA", "capitulos")
                    : buscarLibrosEnEspanol(q, subtipoNorm.isEmpty() ? "NOVELA" : subtipoNorm);
            };
        } catch (Exception ex) {
            // Si la API externa falla o hace timeout, devolvemos lista vacía para
            // que el usuario siempre pueda ingresar la obra manualmente.
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<ResultadoCatalogoExterno> buscarEnAniList(
        String q,
        String mediaType,
        TipoObra tipoDestino,
        String subtipoDestino,
        String unidadSugerida
    ) {
        String query = """
            query ($search: String, $type: MediaType) {
              Page(perPage: 6) {
                media(search: $search, type: $type) {
                  title { english romaji }
                  episodes
                  chapters
                  seasonYear
                  startDate { year }
                  coverImage { large }
                  studios(isMain: true) { nodes { name } }
                }
              }
            }
            """;

        Map<String, Object> payload = Map.of(
            "query", query,
            "variables", Map.of("search", q, "type", mediaType)
        );

        Map<String, Object> body = restClient.post()
            .uri("https://graphql.anilist.co")
            .header("Content-Type", "application/json")
            .body(payload)
            .retrieve()
            .body(MAP_TYPE);

        if (body == null || !(body.get("data") instanceof Map<?, ?> data)
            || !(data.get("Page") instanceof Map<?, ?> page)) {
            return List.of();
        }

        List<Map<String, Object>> mediaList = extraerLista((Map<String, Object>) page, "media");
        List<ResultadoCatalogoExterno> resultados = new ArrayList<>();

        for (Map<String, Object> item : mediaList) {
            String titulo = null;
            if (item.get("title") instanceof Map<?, ?> t) {
                titulo = texto(t.get("english"));
                if (titulo == null) titulo = texto(t.get("romaji"));
            }
            if (titulo == null) continue;

            Integer total = "ANIME".equals(mediaType)
                ? enteroPositivo(item.get("episodes"))
                : enteroPositivo(item.get("chapters"));

            Integer anio = enteroPositivo(item.get("seasonYear"));
            if (anio == null && item.get("startDate") instanceof Map<?, ?> sd) {
                anio = enteroPositivo(sd.get("year"));
            }

            String imagen = null;
            if (item.get("coverImage") instanceof Map<?, ?> img) {
                imagen = texto(img.get("large"));
            }

            String autor = null;
            if (item.get("studios") instanceof Map<?, ?> st) {
                autor = extraerPrimerNombre(extraerLista((Map<String, Object>) st, "nodes"));
            }

            resultados.add(new ResultadoCatalogoExterno(
                titulo, tipoDestino, subtipoDestino, autor, anio, imagen,
                total, unidadSugerida, "AniList"
            ));
        }
        return resultados;
    }

    @SuppressWarnings("unchecked")
    private List<ResultadoCatalogoExterno> buscarEnTvMaze(String q) {
        List<Map<String, Object>> datos = restClient.get()
            .uri("https://api.tvmaze.com/search/shows?q={q}", q)
            .retrieve()
            .body(LIST_MAP_TYPE);

        if (datos == null) return List.of();
        List<ResultadoCatalogoExterno> resultados = new ArrayList<>();

        for (Map<String, Object> fila : datos.stream().limit(6).toList()) {
            Object showObj = fila.get("show");
            if (!(showObj instanceof Map<?, ?> showMap)) continue;
            Map<String, Object> show = (Map<String, Object>) showMap;

            String titulo = texto(show.get("name"));
            if (titulo == null) continue;

            Integer anio = extraerAnioFecha(texto(show.get("premiered")));
            String cadena = null;
            if (show.get("network") instanceof Map<?, ?> net) {
                cadena = texto(net.get("name"));
            } else if (show.get("webChannel") instanceof Map<?, ?> web) {
                cadena = texto(web.get("name"));
            }

            String imagen = null;
            if (show.get("image") instanceof Map<?, ?> img) {
                imagen = texto(img.get("medium"));
            }

            resultados.add(new ResultadoCatalogoExterno(
                titulo, TipoObra.SERIE, null, cadena, anio, imagen,
                null, "episodios", "TVMaze"
            ));
        }
        return resultados;
    }

    /**
     * Busca libros en español usando Apple Books (catálogo Chile) y enriquece
     * el número de páginas consultando Open Library. Si Apple Books no devuelve
     * resultados, cae automáticamente a Open Library.
     */
    private List<ResultadoCatalogoExterno> buscarLibrosEnEspanol(String q, String subtipo) {
        String unidad = "COMIC".equals(subtipo) ? "capitulos" : "paginas";
        List<ResultadoCatalogoExterno> openLibrary = intentarOpenLibrary(q, subtipo);

        try {
            // Apple Books responde JSON con Content-Type text/javascript; lo leemos
            // como String y lo parseamos con el parser JSON de Spring Boot.
            String raw = restClient.get()
                .uri("https://itunes.apple.com/search?term={q}&media=ebook&country=cl&limit=6", q)
                .retrieve()
                .body(String.class);

            Map<String, Object> body = raw != null
                ? JsonParserFactory.getJsonParser().parseMap(raw)
                : Map.of();

            List<Map<String, Object>> items = extraerLista(body, "results");
            List<ResultadoCatalogoExterno> resultados = new ArrayList<>();

            for (Map<String, Object> item : items) {
                String titulo = texto(item.get("trackName"));
                if (titulo == null) continue;

                String autor = texto(item.get("artistName"));
                Integer anio = extraerAnioFecha(texto(item.get("releaseDate")));
                String imagen = texto(item.get("artworkUrl100"));
                if (imagen != null) {
                    imagen = imagen.replace("100x100bb", "400x400bb");
                }

                Integer paginas = buscarPaginasPorAutor(openLibrary, autor);

                resultados.add(new ResultadoCatalogoExterno(
                    titulo, TipoObra.LIBRO, subtipo, autor, anio, imagen,
                    paginas, unidad, "Apple Books"
                ));
            }

            if (!resultados.isEmpty()) {
                return resultados;
            }
        } catch (Exception ignored) {
            // Si Apple Books falla, usamos los resultados de Open Library como respaldo.
        }

        return openLibrary;
    }

    private Integer buscarPaginasPorAutor(List<ResultadoCatalogoExterno> openLibrary, String autor) {
        if (openLibrary.isEmpty()) return null;

        if (autor != null) {
            String autorNorm = autor.toLowerCase();
            for (ResultadoCatalogoExterno ol : openLibrary) {
                if (ol.totalSugerido() != null && ol.autor() != null
                    && ol.autor().toLowerCase().contains(autorNorm)) {
                    return ol.totalSugerido();
                }
            }
        }

        return null;
    }

    private List<ResultadoCatalogoExterno> intentarOpenLibrary(String q, String subtipo) {
        try {
            return buscarEnOpenLibrary(q, subtipo);
        } catch (Exception ignored) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<ResultadoCatalogoExterno> buscarEnOpenLibrary(String q, String subtipo) {
        Map<String, Object> body = restClient.get()
            .uri(
                "https://openlibrary.org/search.json?q={q}&fields=title,author_name,first_publish_year,number_of_pages_median,cover_i&limit=6",
                q
            )
            .retrieve()
            .body(MAP_TYPE);

        List<Map<String, Object>> docs = extraerLista(body, "docs");
        List<ResultadoCatalogoExterno> resultados = new ArrayList<>();
        String unidad = "COMIC".equals(subtipo) ? "capitulos" : "paginas";

        for (Map<String, Object> doc : docs) {
            String titulo = texto(doc.get("title"));
            if (titulo == null) continue;

            String autor = null;
            if (doc.get("author_name") instanceof List<?> autores && !autores.isEmpty()) {
                autor = texto(autores.get(0));
            }

            Integer anio = enteroPositivo(doc.get("first_publish_year"));
            Integer paginas = enteroPositivo(doc.get("number_of_pages_median"));
            Integer coverId = enteroPositivo(doc.get("cover_i"));
            String imagen = coverId != null
                ? "https://covers.openlibrary.org/b/id/" + coverId + "-M.jpg"
                : null;

            resultados.add(new ResultadoCatalogoExterno(
                titulo, TipoObra.LIBRO, subtipo, autor, anio, imagen,
                paginas, unidad, "Open Library"
            ));
        }
        return resultados;
    }

    private static final Pattern PATRON_ANIO = Pattern.compile("(19|20)\\d{2}");

    private List<ResultadoCatalogoExterno> buscarVideojuegos(String q) {
        if (!rawgApiKey.isEmpty()) {
            try {
                List<ResultadoCatalogoExterno> rawg = buscarEnRawg(q);
                if (!rawg.isEmpty()) return rawg;
            } catch (Exception ignored) {
                // Si RAWG falla, usamos Steam como respaldo.
            }
        }
        return buscarEnSteam(q);
    }

    @SuppressWarnings("unchecked")
    private List<ResultadoCatalogoExterno> buscarEnRawg(String q) {
        Map<String, Object> body = restClient.get()
            .uri("https://api.rawg.io/api/games?key={key}&search={q}&page_size=6", rawgApiKey, q)
            .retrieve()
            .body(MAP_TYPE);

        List<Map<String, Object>> items = extraerLista(body, "results");
        List<ResultadoCatalogoExterno> resultados = new ArrayList<>();

        for (Map<String, Object> item : items) {
            String titulo = texto(item.get("name"));
            if (titulo == null) continue;

            Integer anio = extraerAnioFecha(texto(item.get("released")));
            String imagen = texto(item.get("background_image"));
            String plataformas = extraerPlataformasRawg(item);

            resultados.add(new ResultadoCatalogoExterno(
                titulo, TipoObra.VIDEOJUEGO, null,
                plataformas != null ? plataformas : "RAWG",
                anio, imagen,
                null, "horas", "RAWG"
            ));
        }
        return resultados;
    }

    private String extraerPlataformasRawg(Map<String, Object> item) {
        List<Map<String, Object>> lista = extraerLista(item, "platforms");
        List<String> nombres = new ArrayList<>();

        for (Map<String, Object> entrada : lista) {
            if (entrada.get("platform") instanceof Map<?, ?> plat) {
                String nombre = texto(plat.get("name"));
                if (nombre != null) nombres.add(nombre);
            }
            if (nombres.size() == 2) break;
        }
        return nombres.isEmpty() ? null : String.join(" / ", nombres);
    }

    @SuppressWarnings("unchecked")
    private List<ResultadoCatalogoExterno> buscarEnSteam(String q) {
        Map<String, Object> body = restClient.get()
            .uri("https://store.steampowered.com/api/storesearch/?term={q}&l=spanish&cc=CL", q)
            .retrieve()
            .body(MAP_TYPE);

        List<Map<String, Object>> items = extraerLista(body, "items");
        List<ResultadoCatalogoExterno> resultados = new ArrayList<>();

        for (Map<String, Object> item : items.stream().limit(5).toList()) {
            String titulo = texto(item.get("name"));
            if (titulo == null) continue;

            String imagen = texto(item.get("tiny_image"));
            String desarrollador = null;
            Integer anio = null;

            Integer appId = enteroPositivo(item.get("id"));
            if (appId != null) {
                try {
                    Map<String, Object> detalle = restClient.get()
                        .uri(
                            "https://store.steampowered.com/api/appdetails?appids={id}&filters=developers,release_date",
                            appId
                        )
                        .retrieve()
                        .body(MAP_TYPE);

                    if (detalle != null && detalle.get(String.valueOf(appId)) instanceof Map<?, ?> env
                        && env.get("data") instanceof Map<?, ?> data) {
                        if (data.get("developers") instanceof List<?> devs && !devs.isEmpty()) {
                            desarrollador = texto(devs.get(0));
                        }
                        if (data.get("release_date") instanceof Map<?, ?> rd) {
                            anio = extraerAnioDeTexto(texto(rd.get("date")));
                        }
                    }
                } catch (Exception ignored) {
                    // Si falla el detalle de un juego puntual, igual devolvemos el resultado base.
                }
            }

            resultados.add(new ResultadoCatalogoExterno(
                titulo, TipoObra.VIDEOJUEGO, null,
                desarrollador != null ? desarrollador : "Steam",
                anio, imagen,
                null, "horas", "Steam Store"
            ));
        }
        return resultados;
    }

    private Integer extraerAnioDeTexto(String textoFecha) {
        if (textoFecha == null) return null;
        Matcher m = PATRON_ANIO.matcher(textoFecha);
        return m.find() ? Integer.parseInt(m.group()) : null;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extraerLista(Map<String, Object> mapa, String clave) {
        if (mapa == null) return List.of();
        Object valor = mapa.get(clave);
        if (valor instanceof List<?> lista) {
            return (List<Map<String, Object>>) lista;
        }
        return List.of();
    }

    private String extraerPrimerNombre(List<Map<String, Object>> lista) {
        if (lista.isEmpty()) return null;
        return texto(lista.get(0).get("name"));
    }

    private Integer extraerAnioFecha(String fecha) {
        if (fecha == null || fecha.length() < 4) return null;
        try {
            return Integer.parseInt(fecha.substring(0, 4));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer enteroPositivo(Object valor) {
        if (valor instanceof Number num) {
            int entero = num.intValue();
            return entero > 0 ? entero : null;
        }
        return null;
    }

    private String texto(Object valor) {
        if (valor == null) return null;
        String s = String.valueOf(valor).trim();
        return s.isEmpty() ? null : s;
    }
}
