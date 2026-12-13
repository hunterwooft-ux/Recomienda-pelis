package streamflix;

import java.util.*;

/** K-Means (aprendizaje NO supervisado) para agrupar usuarios con gustos parecidos. */
public class KMeans {
    public final double[][] centroides;
    public final int[] asignacion;

    public KMeans(double[][] datos, int k, int iteraciones, long semilla) {
        Random rnd = new Random(semilla);
        centroides = new double[k][];
        // 1) Inicialización de centroides: k usuarios elegidos al azar
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < datos.length; i++) idx.add(i);
        Collections.shuffle(idx, rnd);
        for (int c = 0; c < k; c++) centroides[c] = datos[idx.get(c)].clone();
        asignacion = new int[datos.length];
        for (int it = 0; it < iteraciones; it++) {
            // 2) Asignación de puntos al centroide más cercano
            boolean cambio = false;
            for (int i = 0; i < datos.length; i++) {
                int mejor = 0; double md = Double.MAX_VALUE;
                for (int c = 0; c < k; c++) {
                    double d = distancia2(datos[i], centroides[c]);
                    if (d < md) { md = d; mejor = c; }
                }
                if (asignacion[i] != mejor || it == 0) cambio = true;
                asignacion[i] = mejor;
            }
            // 3) Actualización de los centroides (promedio de cada grupo)
            double[][] suma = new double[k][datos[0].length];
            int[] cuenta = new int[k];
            for (int i = 0; i < datos.length; i++) {
                cuenta[asignacion[i]]++;
                for (int j = 0; j < datos[i].length; j++) suma[asignacion[i]][j] += datos[i][j];
            }
            for (int c = 0; c < k; c++) {
                if (cuenta[c] == 0) continue;
                for (int j = 0; j < suma[c].length; j++) centroides[c][j] = suma[c][j] / cuenta[c];
            }
            if (!cambio) break;
        }
    }

    static double distancia2(double[] a, double[] b) {
        double s = 0;
        for (int i = 0; i < a.length; i++) s += (a[i] - b[i]) * (a[i] - b[i]);
        return s;
    }
}
