package streamflix;

import java.util.*;

/**
 * Filtrado colaborativo basado en usuarios (user-based kNN).
 * Similitud: correlación de Pearson centrada en la media de cada usuario,
 * calculada sobre las películas calificadas en común.
 */
public class ModeloColaborativo {
    private final Map<Integer, Map<Integer, Integer>> porUsuario = new HashMap<>();
    private final Map<Integer, List<Integer>> usuariosPorPelicula = new HashMap<>();
    private final Map<Integer, Double> media = new HashMap<>();
    private final Map<Long, Double> cache = new HashMap<>();
    private final double mediaGlobal;
    private final int k;

    public ModeloColaborativo(List<Calificacion> train, int k) {
        this.k = k;
        double total = 0;
        for (Calificacion c : train) {
            porUsuario.computeIfAbsent(c.usuarioId(), x -> new HashMap<>()).put(c.peliculaId(), c.nota());
            usuariosPorPelicula.computeIfAbsent(c.peliculaId(), x -> new ArrayList<>()).add(c.usuarioId());
            total += c.nota();
        }
        mediaGlobal = train.isEmpty() ? 3 : total / train.size();
        for (var e : porUsuario.entrySet()) {
            media.put(e.getKey(), e.getValue().values().stream().mapToInt(i -> i).average().orElse(mediaGlobal));
        }
    }

    public double mediaUsuario(int u) { return media.getOrDefault(u, mediaGlobal); }

    /** Similitud de Pearson entre dos usuarios (memoizada). */
    public double similitud(int a, int b) {
        long clave = a < b ? ((long) a << 32) | b : ((long) b << 32) | a;
        Double c = cache.get(clave);
        if (c != null) return c;
        Map<Integer, Integer> ra = porUsuario.getOrDefault(a, Map.of());
        Map<Integer, Integer> rb = porUsuario.getOrDefault(b, Map.of());
        double ma = mediaUsuario(a), mb = mediaUsuario(b);
        double num = 0, da = 0, db = 0;
        int n = 0;
        for (var e : ra.entrySet()) {
            Integer vb = rb.get(e.getKey());
            if (vb == null) continue;
            double x = e.getValue() - ma, y = vb - mb;
            num += x * y; da += x * x; db += y * y;
            n++;
        }
        double sim = (n < 3 || da == 0 || db == 0) ? 0 : num / Math.sqrt(da * db);
        sim *= Math.min(n, 8) / 8.0; // ponderación por significancia
        cache.put(clave, sim);
        return sim;
    }

    public double predecir(int u, int peliculaId) {
        double mu = mediaUsuario(u);
        List<Integer> candidatos = usuariosPorPelicula.get(peliculaId);
        if (candidatos == null) return mu;
        List<double[]> vecinos = new ArrayList<>(); // {sim, desviación}
        for (int v : candidatos) {
            if (v == u) continue;
            double s = similitud(u, v);
            if (s > 0) vecinos.add(new double[]{s, porUsuario.get(v).get(peliculaId) - mediaUsuario(v)});
        }
        if (vecinos.isEmpty()) return mu;
        vecinos.sort((x, y) -> Double.compare(y[0], x[0]));
        double num = 0, den = 0;
        for (int i = 0; i < Math.min(k, vecinos.size()); i++) {
            num += vecinos.get(i)[0] * vecinos.get(i)[1];
            den += vecinos.get(i)[0];
        }
        return Math.max(1, Math.min(5, mu + num / den));
    }
}
