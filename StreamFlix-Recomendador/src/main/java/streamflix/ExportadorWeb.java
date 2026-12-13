package streamflix;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Exporta los resultados calculados por Java a web/data.js para que la página los muestre. */
public final class ExportadorWeb {
    private ExportadorWeb() {}

    private static String s(String t) { return "\"" + t.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "").replace("\n", "\\n").replace("\t", "\\t") + "\""; }
    private static String n(double v) { return String.format(Locale.ROOT, "%.4f", v); }

    private static String lista(List<Recomendacion> l) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < l.size(); i++) {
            Recomendacion r = l.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"t\":").append(s(r.pelicula().titulo())).append(",\"g\":").append(s(r.pelicula().genero()))
              .append(",\"a\":").append(r.pelicula().anio()).append(",\"p\":").append(n(r.puntaje())).append('}');
        }
        return sb.append(']').toString();
    }

    public static void exportar(Path salida, GeneradorDatos g, double[][][] cv, double[][] sim, Recomendador rec,
                                KMeans km, double[][] X, int[] nodos, int[][] cm, int tamPrueba) throws IOException {
        StringBuilder sb = new StringBuilder("const DATA = {\n");
        sb.append("\"resumen\":{\"usuarios\":").append(g.usuarios.size()).append(",\"peliculas\":").append(g.peliculas.size())
          .append(",\"calificaciones\":").append(g.calificaciones.size()).append("},\n");

        sb.append("\"validacion\":[");
        for (int m = 0; m < Evaluador.MODELOS.length; m++) {
            if (m > 0) sb.append(',');
            sb.append("{\"modelo\":").append(s(Evaluador.MODELOS[m]));
            String[] claves = {"rmse", "mae", "precision", "recall", "f1", "exactitud", "p3"};
            for (int k = 0; k < claves.length; k++) sb.append(",\"").append(claves[k]).append("\":").append(n(Evaluador.media(cv[m], k)));
            sb.append('}');
        }
        sb.append("],\n\"simulacion\":[");
        for (int m = 0; m < sim.length; m++) {
            if (m > 0) sb.append(',');
            sb.append("{\"modelo\":").append(s(Evaluador.MODELOS[m])).append(",\"satisfaccion\":").append(n(sim[m][0]))
              .append(",\"gustan\":").append(n(sim[m][1])).append(",\"minutos\":").append(n(sim[m][2])).append('}');
        }
        sb.append("],\n\"importancia\":[");
        boolean primero = true;
        List<Map.Entry<String, Double>> imp = new ArrayList<>(rec.arbol.importancia().entrySet());
        imp.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (var e : imp) {
            if (!primero) sb.append(',');
            primero = false;
            sb.append("{\"atributo\":").append(s(e.getKey())).append(",\"valor\":").append(n(100 * e.getValue())).append('}');
        }
        sb.append("],\n\"arbolTexto\":").append(s(rec.arbol.imprimir(2).stripTrailing())).append(",\n");
        List<String> pre = rec.arbol.preOrden(), post = rec.arbol.postOrden();
        sb.append("\"preOrden\":").append(jsonLista(pre.subList(0, 8))).append(",\"postOrden\":").append(jsonLista(post.subList(0, 8))).append(",\n");

        sb.append("\"arboles\":[");
        String[] nm = {"Multirrama (ID3)", "Binario"};
        for (int m = 0; m < 2; m++) {
            double prec = cm[m][0] / (double) Math.max(1, cm[m][0] + cm[m][1]);
            double recl = cm[m][0] / (double) Math.max(1, cm[m][0] + cm[m][2]);
            double f1 = 2 * prec * recl / Math.max(1e-9, prec + recl);
            if (m > 0) sb.append(',');
            sb.append("{\"nombre\":").append(s(nm[m])).append(",\"nodos\":").append(nodos[m]).append(",\"f1\":").append(n(f1))
              .append(",\"exactitud\":").append(n((cm[m][0] + cm[m][3]) / (double) tamPrueba)).append('}');
        }
        sb.append("],\n\"grupos\":[");
        int G = GeneradorDatos.GENEROS.length;
        for (int c = 0; c < km.centroides.length; c++) {
            int cnt = 0; double edad = 0;
            for (int i = 0; i < X.length; i++) if (km.asignacion[i] == c) { cnt++; edad += g.usuarios.get(i).edad(); }
            Integer[] ord = new Integer[G];
            for (int i = 0; i < G; i++) ord[i] = i;
            final int cc = c;
            Arrays.sort(ord, (a, b) -> Double.compare(km.centroides[cc][b], km.centroides[cc][a]));
            if (c > 0) sb.append(',');
            sb.append("{\"usuarios\":").append(cnt).append(",\"edad\":").append(n(edad / Math.max(1, cnt)))
              .append(",\"generos\":[").append(s(GeneradorDatos.GENEROS[ord[0]])).append(',').append(s(GeneradorDatos.GENEROS[ord[1]])).append("]}");
        }
        sb.append("],\n\"usuariosRec\":[");
        for (int i = 0; i < g.usuarios.size(); i++) {
            Usuario u = g.usuarios.get(i);
            if (i > 0) sb.append(",\n");
            sb.append("{\"id\":").append(u.id()).append(",\"edad\":").append(u.edad()).append(",\"pais\":").append(s(u.pais()))
              .append(",\"grupo\":").append(km.asignacion[i] + 1)
              .append(",\"actual\":").append(lista(rec.recomendarActual(u.id(), 5)))
              .append(",\"hibrido\":").append(lista(rec.recomendar(u.id(), 5))).append('}');
        }
        sb.append("]\n};\n");
        Files.createDirectories(salida.getParent());
        Files.writeString(salida, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String jsonLista(List<String> l) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < l.size(); i++) { if (i > 0) sb.append(','); sb.append(s(l.get(i))); }
        return sb.append(']').toString();
    }
}
