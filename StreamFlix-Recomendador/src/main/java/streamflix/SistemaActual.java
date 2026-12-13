package streamflix;

import java.util.*;

/**
 * Representa el sistema ACTUAL de StreamFlix: ranking general (no personalizado).
 * Puntaje = promedio de la película suavizado con la media global.
 */
public class SistemaActual {
    private final Map<Integer, double[]> porPelicula = new HashMap<>(); // {suma, n}
    private double mediaGlobal;

    public SistemaActual(List<Calificacion> train) {
        double suma = 0;
        for (Calificacion c : train) {
            double[] a = porPelicula.computeIfAbsent(c.peliculaId(), k -> new double[2]);
            a[0] += c.nota();
            a[1]++;
            suma += c.nota();
        }
        mediaGlobal = train.isEmpty() ? 3.0 : suma / train.size();
    }

    public double mediaGlobal() { return mediaGlobal; }

    public int popularidad(int peliculaId) {
        double[] a = porPelicula.get(peliculaId);
        return a == null ? 0 : (int) a[1];
    }

    /** Promedio suavizado (k = 5 calificaciones "virtuales" con la media global). */
    public double predecir(int peliculaId) {
        double[] a = porPelicula.get(peliculaId);
        if (a == null) return mediaGlobal;
        return (a[0] + 5 * mediaGlobal) / (a[1] + 5);
    }
}
