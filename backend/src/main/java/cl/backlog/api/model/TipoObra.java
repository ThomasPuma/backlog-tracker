package cl.backlog.api.model;

public enum TipoObra {
    VIDEOJUEGO("horas"),
    ANIME("episodios"),
    SERIE("episodios"),
    LIBRO("paginas");

    private final String unidadPorDefecto;

    TipoObra(String unidadPorDefecto) {
        this.unidadPorDefecto = unidadPorDefecto;
    }

    public String getUnidadPorDefecto() {
        return unidadPorDefecto;
    }
}
