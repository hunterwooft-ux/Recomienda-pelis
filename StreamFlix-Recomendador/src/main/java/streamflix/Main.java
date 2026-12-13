package streamflix;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Punto de entrada: genera datos, analiza patrones, valida los modelos y compara con el sistema actual. */
public class Main {
    private static final StringBuilder REPORTE = new StringBuilder();

    private static void p(String s) {
        System.out.println(s);
        REPORTE.append(s).append('\n');
    }

    public static void main(String[] args) throws IOException {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        long semilla = 42;
        GeneradorDatos g = new GeneradorDatos(semilla, 300, 120);

        p("==============================================================");
        p(" StreamFlix - Sistema de recomendación de películas (datos ficticios)");
        p("==============================================================");
        p(String.format("Usuarios: %d | Películas: %d | Calificaciones: %d | Densidad: %.1f%%",
            g.usuarios.size(), g.peliculas.size(), g.calificaciones.size(),
            100.0 * g.calificaciones.size() / (g.usuarios.size() * g.peliculas.size())));
        guardarCsv(g);
        p("Tipos de datos -> numéricos: edad, año, duración, calidad, nota (1-5), minutos | categóricos: país, género,");
        p("  década, grupo de edad (se categorizan: duración Corta/Media/Larga; afinidad Alta/Media/Baja).");
        p("Dato = una calificación suelta (usuario 5, película 12, nota 4). Información = lo que se deduce de");
        p("  muchos datos (el usuario 5 prefiere Drama; la película 12 tiene promedio 3,8).");

        p("\n--- 1. PATRONES Y CORRELACIONES ---");
        AnalisisPatrones.reporte(g, Main::p);

        p("\n--- 2. ESTRUCTURA RECURSIVA DEL CATÁLOGO (taxonomía) ---");
        Map<String, Integer> porGenero = new HashMap<>();
        for (Pelicula pel : g.peliculas) porGenero.merge(pel.genero(), 1, Integer::sum);
        Taxonomia tax = Taxonomia.catalogoStreamFlix();
        StringBuilder sb = new StringBuilder();
        tax.imprimir("  ", porGenero, sb);
        p(sb.toString().stripTrailing());
        p("Ruta de 'Ciencia Ficción': " + tax.ruta("Ciencia Ficción"));

        p("\n--- 3. VALIDACIÓN CRUZADA (5-fold) ---");
        double[][][] cv = Evaluador.validacionCruzada(g, 5, semilla);
        p("Regresión (predecir la nota 1-5): RMSE y MAE | Clasificación (¿le gusta? nota>=4): precisión, recall, F1, exactitud");
        p(String.format("%-34s %-12s %-12s %-10s %-10s %-10s %-10s %-10s", "Modelo",
            "RMSE", "MAE", "Precisión", "Recall", "F1", "Exactitud", "P@3"));
        for (int m = 0; m < Evaluador.MODELOS.length; m++) {
            p(String.format("%-34s %-12s %-12s %-10.3f %-10.3f %-10.3f %-10.3f %-10.3f", Evaluador.MODELOS[m],
                String.format("%.3f±%.3f", Evaluador.media(cv[m], 0), Evaluador.desv(cv[m], 0)),
                String.format("%.3f±%.3f", Evaluador.media(cv[m], 1), Evaluador.desv(cv[m], 1)),
                Evaluador.media(cv[m], 2), Evaluador.media(cv[m], 3), Evaluador.media(cv[m], 4),
                Evaluador.media(cv[m], 5), Evaluador.media(cv[m], 6)));
        }
        p("RMSE por fold (híbrido): " + Arrays.toString(Arrays.stream(cv[4]).mapToDouble(f -> Math.round(f[0] * 1000) / 1000.0).toArray()));
        double mejora = 100 * (1 - Evaluador.media(cv[4], 0) / Evaluador.media(cv[0], 0));
        p(String.format("Reducción del RMSE del híbrido vs. sistema actual: %.1f%%", mejora));

        // Entrenamiento con todos los datos para árbol, ejemplos y simulación
        Recomendador rec = new Recomendador(g.peliculas, g.usuarios, g.calificaciones);

        p("\n--- 4. ÁRBOL DE DECISIÓN (ID3) ---");
        p(String.format("Nodos: %d | Profundidad: %d", rec.arbol.contarNodos(), rec.arbol.profundidad()));
        p("Importancia de atributos:");
        rec.arbol.importancia().entrySet().stream()
            .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
            .forEach(e -> p(String.format("  %-16s %5.1f%%", e.getKey(), 100 * e.getValue())));
        p("Primeros niveles del árbol:");
        p(rec.arbol.imprimir(2).stripTrailing());

        p("\nRecorridos recursivos del árbol (primeros 8 nodos):");
        p("  Pre-order : " + rec.arbol.preOrden().subList(0, 8));
        p("  Post-order: " + rec.arbol.postOrden().subList(0, 8));

        p("\n--- 4B. ÁRBOL MULTIRRAMA vs ÁRBOL BINARIO (80 % entrenamiento / 20 % prueba) ---");
        List<Calificacion> todas = new ArrayList<>(g.calificaciones);
        Collections.shuffle(todas, new Random(7));
        int corte = (int) (todas.size() * 0.8);
        List<Calificacion> tr = todas.subList(0, corte), te = todas.subList(corte, todas.size());
        Recomendador r2 = new Recomendador(g.peliculas, g.usuarios, tr);
        ArbolBinario ab = new ArbolBinario(Caracteristicas.NOMBRES, 5, 30);
        ab.entrenar(r2.ejemplos);
        Map<Integer, Pelicula> porId = new HashMap<>();
        for (Pelicula pel : g.peliculas) porId.put(pel.id(), pel);
        int[][] cm = new int[2][4]; // {tp, fp, fn, tn}
        for (Calificacion c : te) {
            String[] f = Caracteristicas.de(g.usuarios.get(c.usuarioId() - 1), porId.get(c.peliculaId()), r2.contenido, null);
            boolean real = c.nota() >= 4;
            boolean[] pr = {r2.arbol.probabilidad(f) >= 0.5, ab.probabilidad(f) >= 0.5};
            for (int m = 0; m < 2; m++) {
                int k = real && pr[m] ? 0 : (!real && pr[m] ? 1 : (real ? 2 : 3));
                cm[m][k]++;
            }
        }
        String[] nm = {"Multirrama (ID3)", "Binario"};
        int[] nodos = {r2.arbol.contarNodos(), ab.contarNodos()};
        for (int m = 0; m < 2; m++) {
            double prec = cm[m][0] / (double) Math.max(1, cm[m][0] + cm[m][1]);
            double recl = cm[m][0] / (double) Math.max(1, cm[m][0] + cm[m][2]);
            double acc = (cm[m][0] + cm[m][3]) / (double) te.size();
            p(String.format("  %-18s nodos=%-4d exactitud=%.3f precisión=%.3f recall=%.3f F1=%.3f", nm[m], nodos[m], acc, prec, recl, 2 * prec * recl / Math.max(1e-9, prec + recl)));
        }
        p("Primeras preguntas del árbol binario:");
        p(ab.imprimir(2).stripTrailing());

        p("\n--- 5. SIMULACIÓN: SATISFACCIÓN Y TIEMPO DE VISUALIZACIÓN (Top-5 por usuario) ---");
        double[][] sim = Evaluador.simulacion(g, rec, 5);
        p(String.format("%-34s %14s %14s %16s %12s", "Sistema", "Satisfacción", "% gustan(>=4)", "Min. vistos/rec.", "ms/usuario"));
        for (int s = 0; s < sim.length; s++) {
            p(String.format("%-34s %14.2f %13.1f%% %16.1f %12.1f", Evaluador.MODELOS[s], sim[s][0], sim[s][1], sim[s][2], sim[s][3]));
        }
        p(String.format("Mejora de satisfacción (híbrido vs. actual): %+.1f%% | Mejora de tiempo visto: %+.1f%%",
            100 * (sim[4][0] / sim[0][0] - 1), 100 * (sim[4][2] / sim[0][2] - 1)));

        p("\n--- 6. EJEMPLO: RECOMENDACIONES PARA EL USUARIO 1 ---");
        Usuario u = g.usuarios.get(0);
        Map<String, Double> aff = new HashMap<>();
        for (int i = 0; i < GeneradorDatos.GENEROS.length; i++) aff.put(GeneradorDatos.GENEROS[i], g.afinidad[0][i]);
        p(String.format("Usuario 1: %d años, %s. Rama favorita: %s", u.edad(), u.pais(), tax.mejorRama(aff)));
        p("Sistema actual:");
        for (Recomendacion r : rec.recomendarActual(1, 5)) p(String.format("  %-26s %-16s %.2f", r.pelicula().titulo(), r.pelicula().genero(), r.puntaje()));
        p("Sistema propuesto (híbrido):");
        for (Recomendacion r : rec.recomendar(1, 5)) p(String.format("  %-26s %-16s %.2f", r.pelicula().titulo(), r.pelicula().genero(), r.puntaje()));

        p("\n--- 7. APRENDIZAJE NO SUPERVISADO: K-MEANS (k = 3) SOBRE LOS GUSTOS DE LOS USUARIOS ---");
        int G = GeneradorDatos.GENEROS.length;
        double[][] X = new double[g.usuarios.size()][G];
        for (Usuario us : g.usuarios) {
            for (int j = 0; j < G; j++) {
                double m = rec.contenido.mediaGenero(us.id(), GeneradorDatos.GENEROS[j], null);
                X[us.id() - 1][j] = Double.isNaN(m) ? rec.colaborativo.mediaUsuario(us.id()) : m;
            }
        }
        KMeans km = new KMeans(X, 3, 50, semilla);
        for (int c = 0; c < 3; c++) {
            int n = 0; double edad = 0;
            for (int i = 0; i < X.length; i++) if (km.asignacion[i] == c) { n++; edad += g.usuarios.get(i).edad(); }
            Integer[] ord = {0, 1, 2, 3, 4, 5, 6, 7};
            final int cc = c;
            Arrays.sort(ord, (a, b) -> Double.compare(km.centroides[cc][b], km.centroides[cc][a]));
            p(String.format("  Grupo %d: %d usuarios, edad media %.1f, géneros preferidos: %s (%.2f) y %s (%.2f)", c + 1, n, edad / Math.max(1, n),
                GeneradorDatos.GENEROS[ord[0]], km.centroides[c][ord[0]], GeneradorDatos.GENEROS[ord[1]], km.centroides[c][ord[1]]));
        }
        p("Clasificación (árbol: ¿le gusta?) y regresión (nota 1-5) son aprendizaje SUPERVISADO; K-Means agrupa sin etiquetas.");

        ExportadorWeb.exportar(Path.of("web", "data.js"), g, cv, sim, rec, km, X, nodos, cm, te.size());

        Files.createDirectories(Path.of("salida"));
        Files.writeString(Path.of("salida", "resultados.txt"), REPORTE.toString(), StandardCharsets.UTF_8);
        p("\nResultados guardados en salida/resultados.txt y datos en data/*.csv; página web en web/index.html");
    }

    private static void guardarCsv(GeneradorDatos g) throws IOException {
        Files.createDirectories(Path.of("data"));
        StringBuilder a = new StringBuilder("id,titulo,genero,anio,duracion,calidad\n");
        for (Pelicula x : g.peliculas) a.append(x.id()).append(',').append(x.titulo()).append(',').append(x.genero()).append(',')
            .append(x.anio()).append(',').append(x.duracion()).append(',').append(x.calidad()).append('\n');
        Files.writeString(Path.of("data", "peliculas.csv"), a.toString(), StandardCharsets.UTF_8);
        StringBuilder b = new StringBuilder("id,edad,pais\n");
        for (Usuario x : g.usuarios) b.append(x.id()).append(',').append(x.edad()).append(',').append(x.pais()).append('\n');
        Files.writeString(Path.of("data", "usuarios.csv"), b.toString(), StandardCharsets.UTF_8);
        StringBuilder c = new StringBuilder("usuario_id,pelicula_id,nota,minutos\n");
        for (Calificacion x : g.calificaciones) c.append(x.usuarioId()).append(',').append(x.peliculaId()).append(',')
            .append(x.nota()).append(',').append(x.minutos()).append('\n');
        Files.writeString(Path.of("data", "calificaciones.csv"), c.toString(), StandardCharsets.UTF_8);
    }
}
