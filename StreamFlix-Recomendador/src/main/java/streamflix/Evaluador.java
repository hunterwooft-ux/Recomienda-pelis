package streamflix;

import java.util.*;

/** Validación cruzada k-fold y comparación contra el sistema actual. */
public class Evaluador {

    public static final String[] MODELOS = {
        "Sistema actual (ranking general)", "Filtrado colaborativo", "Basado en contenido",
        "Árbol de decisión", "Híbrido (propuesto)"
    };
    public static final String[] METRICAS = {"RMSE", "MAE", "Precisión", "Recall", "F1", "Exactitud", "P@3"};

    /** resultado[modelo][fold][metrica] */
    public static double[][][] validacionCruzada(GeneradorDatos g, int k, long semilla) {
        List<Calificacion> todas = new ArrayList<>(g.calificaciones);
        Collections.shuffle(todas, new Random(semilla));
        double[][][] res = new double[MODELOS.length][k][METRICAS.length];
        Map<Integer, Pelicula> porId = new HashMap<>();
        for (Pelicula p : g.peliculas) porId.put(p.id(), p);

        for (int fold = 0; fold < k; fold++) {
            List<Calificacion> train = new ArrayList<>(), test = new ArrayList<>();
            for (int i = 0; i < todas.size(); i++) (i % k == fold ? test : train).add(todas.get(i));
            Recomendador rec = new Recomendador(g.peliculas, g.usuarios, train);

            double[][] pred = new double[MODELOS.length][test.size()];
            for (int i = 0; i < test.size(); i++) {
                Calificacion c = test.get(i);
                Pelicula p = porId.get(c.peliculaId());
                pred[0][i] = rec.actual.predecir(p.id());
                pred[1][i] = rec.colaborativo.predecir(c.usuarioId(), p.id());
                pred[2][i] = rec.contenido.predecir(c.usuarioId(), p.id());
                pred[3][i] = rec.predecirArbol(c.usuarioId(), p);
                pred[4][i] = rec.predecirHibrido(c.usuarioId(), p);
            }
            for (int m = 0; m < MODELOS.length; m++) res[m][fold] = metricas(test, pred[m]);
        }
        return res;
    }

    private static double[] metricas(List<Calificacion> test, double[] pred) {
        double se = 0, ae = 0;
        int tp = 0, fp = 0, fn = 0, tn = 0;
        Map<Integer, List<double[]>> porUsuario = new HashMap<>(); // {pred, esLike}
        for (int i = 0; i < test.size(); i++) {
            double err = pred[i] - test.get(i).nota();
            se += err * err; ae += Math.abs(err);
            boolean real = test.get(i).nota() >= 4, predicho = pred[i] >= 3.5;
            if (real && predicho) tp++; else if (!real && predicho) fp++; else if (real) fn++; else tn++;
            porUsuario.computeIfAbsent(test.get(i).usuarioId(), x -> new ArrayList<>())
                    .add(new double[]{pred[i], real ? 1 : 0});
        }
        double prec = tp + fp == 0 ? 0 : tp / (double) (tp + fp);
        double rec = tp + fn == 0 ? 0 : tp / (double) (tp + fn);
        double f1 = prec + rec == 0 ? 0 : 2 * prec * rec / (prec + rec);
        double exact = (tp + tn) / (double) test.size();
        double suma = 0; int usuarios = 0;
        for (List<double[]> l : porUsuario.values()) {
            if (l.size() < 3) continue;
            l.sort((a, b) -> Double.compare(b[0], a[0]));
            suma += (l.get(0)[1] + l.get(1)[1] + l.get(2)[1]) / 3.0;
            usuarios++;
        }
        return new double[]{Math.sqrt(se / test.size()), ae / test.size(), prec, rec, f1, exact,
                usuarios == 0 ? 0 : suma / usuarios};
    }

    public static double media(double[][] foldXMetrica, int metrica) {
        double s = 0;
        for (double[] f : foldXMetrica) s += f[metrica];
        return s / foldXMetrica.length;
    }

    public static double desv(double[][] foldXMetrica, int metrica) {
        double m = media(foldXMetrica, metrica), s = 0;
        for (double[] f : foldXMetrica) s += (f[metrica] - m) * (f[metrica] - m);
        return Math.sqrt(s / foldXMetrica.length);
    }

    /** Simulación A/B: satisfacción y tiempo de visualización esperados con la "verdad oculta". */
    public static double[][] simulacion(GeneradorDatos g, Recomendador rec, int topN) {
        String[] sistemas = {"actual", "colab", "contenido", "arbol", "hibrido"};
        double[][] r = new double[sistemas.length][4]; // satisfacción, %likes, minutos, ms por usuario
        for (int s = 0; s < sistemas.length; s++) {
            double sat = 0, likes = 0, min = 0; int n = 0;
            long t0 = System.nanoTime();
            for (Usuario u : g.usuarios) {
                List<Recomendacion> top = switch (sistemas[s]) {
                    case "actual" -> rec.recomendarActual(u.id(), topN);
                    case "hibrido" -> rec.recomendar(u.id(), topN);
                    default -> rec.recomendarPorModelo(u.id(), topN, sistemas[s]);
                };
                for (Recomendacion x : top) {
                    double v = g.verdad(u, x.pelicula());
                    sat += v;
                    likes += v >= 4 ? 1 : 0;
                    min += x.pelicula().duracion() * g.fraccionVista(u, x.pelicula());
                    n++;
                }
            }
            long ms = (System.nanoTime() - t0) / 1_000_000;
            r[s] = new double[]{sat / n, 100.0 * likes / n, min / n, (double) ms / g.usuarios.size()};
        }
        return r;
    }
}
