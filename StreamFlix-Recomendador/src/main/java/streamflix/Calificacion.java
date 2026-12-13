package streamflix;

/** Historial de visualización: nota (1-5) y minutos vistos. */
public record Calificacion(int usuarioId, int peliculaId, int nota, int minutos) {
}
