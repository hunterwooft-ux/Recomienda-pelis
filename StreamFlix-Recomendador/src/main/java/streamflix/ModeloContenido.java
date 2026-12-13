package streamflix;

import java.util.*;

/**
 * Filtrado basado en contenido: construye un perfil de gustos del usuario a partir de las
 * características de las películas que calificó (género, década y duración) y de la
 * calidad promedio de cada película.
 */
public class ModeloContenido {
    private final Map<Integer, Pelicula> catalogo = new HashMap<>();
    private final Map<Integer, Double> mediaUsuario = new HashMap<>();
    /** perfil[usuario]["tipo:valor"] = {suma de (nota - media usuario), conteo} */
    private final Map<Integer, Map<String, double[]>> perfil = new HashMap<>();
    private final Map<Integer, double[]> porPelicula = new HashMap<>();
    /** suma y conteo de notas por usuario y género, para el árbol de decisión. */
    private final Map<Integer, Map<String, double[]>> notasGenero = new HashMap<>();
    private final double mediaGlobal;

    public ModeloContenido(List<Pelicula> peliculas, List<Calificacion> train) {
        for (Pelicula p : peliculas) catalogo.put(p.id(), p);
        double total = 0;
        Map<Integer, double[]> sumUsuario = new HashMap<>();
        for (Calificacion c : train) {
            sumUsuario.computeIfAbsent(c.usuarioId(), x -> new double[2]);
            sumUsuario.get(c.usuarioId())[0] += c.nota();
            sumUsuario.get(c.usuarioId())[1]++;
            double[] pp = porPelicula.computeIfAbsent(c.peliculaId(), x -> new double[2]);
            pp[0] += c.nota(); pp[1]++;
            total += c.nota();
        }
        mediaGlobal = train.isEmpty() ? 3 : total / train.size();
        for (var e : sumUsuario.entrySet()) mediaUsuario.put(e.getKey(), e.getValue()[0] / e.getValue()[1]);
        for (Calificacion c : train) {
            Pelicula p = catalogo.get(c.peliculaId());
            double dev = c.nota() - mediaUsuario.get(c.usuarioId());
            Map<String, double[]> m = perfil.computeIfAbsent(c.usuarioId(), x -> new HashMap<>());
            for (String clave : claves(p)) {
                double[] a = m.computeIfAbsent(clave, x -> new double[2]);
                a[0] += dev; a[1]++;
            }
            double[] g = notasGenero.computeIfAbsent(c.usuarioId(), x -> new HashMap<>())
                    .computeIfAbsent(p.genero(), x -> new double[2]);
            g[0] += c.nota(); g[1]++;
        }
    }

    private static List<String> claves(Pelicula p) {
        return List.of("G:" + p.genero(), "D:" + p.decada(), "L:" + p.categoriaDuracion());
    }

    private double desviacion(int u, String clave, double suavizado) {
        double[] a = perfil.getOrDefault(u, Map.of()).get(clave);
        return a == null ? 0 : a[0] / (a[1] + suavizado);
    }

    public double predecir(int u, int peliculaId) {
        Pelicula p = catalogo.get(peliculaId);
        double mu = mediaUsuario.getOrDefault(u, mediaGlobal);
        double[] pp = porPelicula.get(peliculaId);
        double devPelicula = pp == null ? 0 : (pp[0] + 5 * mediaGlobal) / (pp[1] + 5) - mediaGlobal;
        double pred = mu + desviacion(u, "G:" + p.genero(), 1.5)
                + 0.4 * desviacion(u, "D:" + p.decada(), 3)
                + 0.4 * desviacion(u, "L:" + p.categoriaDuracion(), 3)
                + 0.6 * devPelicula;
        return Math.max(1, Math.min(5, pred));
    }

    /** Promedio de notas del usuario en un género (NaN si no hay datos). Puede excluir un ejemplo. */
    public double mediaGenero(int u, String genero, Integer notaAExcluir) {
        double[] a = notasGenero.getOrDefault(u, Map.of()).get(genero);
        if (a == null) return Double.NaN;
        double s = a[0], n = a[1];
        if (notaAExcluir != null) { s -= notaAExcluir; n--; }
        return n <= 0 ? Double.NaN : s / n;
    }

    public double mediaPelicula(int peliculaId) {
        double[] pp = porPelicula.get(peliculaId);
        return pp == null ? Double.NaN : pp[0] / pp[1];
    }
}
