package streamflix;

import java.util.*;

/** Identificación de patrones y correlaciones en el comportamiento de los usuarios. */
public class AnalisisPatrones {

    static double pearson(List<double[]> xy) {
        int n = xy.size();
        double mx = 0, my = 0;
        for (double[] p : xy) { mx += p[0]; my += p[1]; }
        mx /= n; my /= n;
        double num = 0, dx = 0, dy = 0;
        for (double[] p : xy) {
            num += (p[0] - mx) * (p[1] - my);
            dx += (p[0] - mx) * (p[0] - mx);
            dy += (p[1] - my) * (p[1] - my);
        }
        return dx == 0 || dy == 0 ? 0 : num / Math.sqrt(dx * dy);
    }

    public static void reporte(GeneradorDatos g, java.util.function.Consumer<String> out) {
        Map<Integer, Pelicula> pel = new HashMap<>();
        for (Pelicula p : g.peliculas) pel.put(p.id(), p);
        Map<Integer, Usuario> usu = new HashMap<>();
        for (Usuario u : g.usuarios) usu.put(u.id(), u);

        out.accept("Nota promedio, % de notas altas (>=4) y correlación edad-nota por género:");
        out.accept(String.format("  %-16s %8s %10s %14s", "Género", "Promedio", "% >= 4", "r(edad,nota)"));
        for (String gen : GeneradorDatos.GENEROS) {
            double suma = 0; int n = 0, altas = 0;
            List<double[]> xy = new ArrayList<>();
            for (Calificacion c : g.calificaciones) {
                if (!pel.get(c.peliculaId()).genero().equals(gen)) continue;
                suma += c.nota(); n++;
                if (c.nota() >= 4) altas++;
                xy.add(new double[]{usu.get(c.usuarioId()).edad(), c.nota()});
            }
            out.accept(String.format("  %-16s %8.2f %9.1f%% %14.2f", gen, suma / n, 100.0 * altas / n, pearson(xy)));
        }

        // Patrón de co-gusto: usuarios a los que les gusta el género A también les gusta B (lift)
        int G = GeneradorDatos.GENEROS.length;
        Map<Integer, boolean[]> gusta = new HashMap<>();
        Map<Integer, double[][]> acum = new HashMap<>();
        for (Calificacion c : g.calificaciones) {
            double[][] a = acum.computeIfAbsent(c.usuarioId(), k -> new double[G][2]);
            int gi = GeneradorDatos.indiceGenero(pel.get(c.peliculaId()).genero());
            a[gi][0] += c.nota(); a[gi][1]++;
        }
        for (var e : acum.entrySet()) {
            boolean[] b = new boolean[G];
            for (int i = 0; i < G; i++) b[i] = e.getValue()[i][1] >= 2 && e.getValue()[i][0] / e.getValue()[i][1] >= 4.0;
            gusta.put(e.getKey(), b);
        }
        int N = gusta.size();
        List<String> pares = new ArrayList<>();
        List<Double> lifts = new ArrayList<>();
        for (int a = 0; a < G; a++) {
            for (int b = a + 1; b < G; b++) {
                int ca = 0, cb = 0, cab = 0;
                for (boolean[] x : gusta.values()) {
                    if (x[a]) ca++;
                    if (x[b]) cb++;
                    if (x[a] && x[b]) cab++;
                }
                if (ca < 5 || cb < 5) continue;
                double lift = (cab / (double) N) / ((ca / (double) N) * (cb / (double) N));
                pares.add(String.format("  %s + %s: lift %.2f (%d usuarios)", GeneradorDatos.GENEROS[a], GeneradorDatos.GENEROS[b], lift, cab));
                lifts.add(lift);
            }
        }
        Integer[] idx = new Integer[pares.size()];
        for (int i = 0; i < idx.length; i++) idx[i] = i;
        Arrays.sort(idx, (x, y) -> Double.compare(lifts.get(y), lifts.get(x)));
        out.accept("Pares de géneros que suelen gustar al mismo usuario (lift > 1 = asociación positiva):");
        for (int i = 0; i < Math.min(4, idx.length); i++) out.accept(pares.get(idx[i]));

        List<double[]> dn = new ArrayList<>(), mn = new ArrayList<>();
        for (Calificacion c : g.calificaciones) {
            dn.add(new double[]{pel.get(c.peliculaId()).duracion(), c.nota()});
            mn.add(new double[]{c.nota(), c.minutos() / (double) pel.get(c.peliculaId()).duracion()});
        }
        out.accept(String.format("Correlación duración de la película vs. nota: r = %.2f", pearson(dn)));
        out.accept(String.format("Correlación nota vs. fracción de la película vista: r = %.2f", pearson(mn)));
    }
}
