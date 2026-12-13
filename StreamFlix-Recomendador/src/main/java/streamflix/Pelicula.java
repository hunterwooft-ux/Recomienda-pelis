package streamflix;

/** Película del catálogo de StreamFlix (datos ficticios). */
public record Pelicula(int id, String titulo, String genero, int anio, int duracion, double calidad) {

    /** Década de estreno, p. ej. "2010s". */
    public String decada() {
        return (anio / 10 * 10) + "s";
    }

    /** Categoría de duración: Corta (&lt;95 min), Media, Larga (&gt;125 min). */
    public String categoriaDuracion() {
        if (duracion < 95) return "Corta";
        if (duracion > 125) return "Larga";
        return "Media";
    }
}
