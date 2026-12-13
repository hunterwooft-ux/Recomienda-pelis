package streamflix;

/** Película recomendada con su puntaje estimado (escala 1-5). */
public record Recomendacion(Pelicula pelicula, double puntaje) {
}
