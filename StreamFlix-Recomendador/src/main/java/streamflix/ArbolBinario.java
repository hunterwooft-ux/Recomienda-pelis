package streamflix;

import java.util.*;

/**
 * Árbol de decisión BINARIO: cada nodo pregunta "¿atributo = valor?" (rama izquierda: Sí,
 * rama derecha: No). Se construye de forma recursiva con la ganancia de información.
 */
public class ArbolBinario {

    private static final class Nodo {
        int atributo = -1;
        String valor;
        Nodo si, no;
        double probSi;
        int n;
        boolean esHoja() { return si == null; }
    }

    private final String[] nombres;
    private final int maxProfundidad, minMuestras;
    private Nodo raiz;

    public ArbolBinario(String[] nombres, int maxProfundidad, int minMuestras) {
        this.nombres = nombres;
        this.maxProfundidad = maxProfundidad;
        this.minMuestras = minMuestras;
    }

    public void entrenar(List<ArbolDecision.Ejemplo> datos) {
        raiz = construir(datos, 0);
    }

    private Nodo construir(List<ArbolDecision.Ejemplo> datos, int profundidad) {
        Nodo nodo = new Nodo();
        nodo.n = datos.size();
        nodo.probSi = datos.isEmpty() ? 0.5 : datos.stream().filter(ArbolDecision.Ejemplo::leGusta).count() / (double) datos.size();
        double h = ArbolDecision.entropia(datos);
        if (h == 0 || profundidad >= maxProfundidad || datos.size() < minMuestras) return nodo;
        int mejorA = -1; String mejorV = null; double mejorG = 1e-9;
        for (int a = 0; a < nombres.length; a++) {
            Set<String> valores = new TreeSet<>();
            for (ArbolDecision.Ejemplo e : datos) valores.add(e.valores()[a]);
            if (valores.size() < 2) continue;
            for (String v : valores) {
                List<ArbolDecision.Ejemplo> si = new ArrayList<>(), no = new ArrayList<>();
                for (ArbolDecision.Ejemplo e : datos) (e.valores()[a].equals(v) ? si : no).add(e);
                double g = h - (si.size() * ArbolDecision.entropia(si) + no.size() * ArbolDecision.entropia(no)) / datos.size();
                if (g > mejorG) { mejorG = g; mejorA = a; mejorV = v; }
            }
        }
        if (mejorA < 0) return nodo;
        nodo.atributo = mejorA; nodo.valor = mejorV;
        List<ArbolDecision.Ejemplo> si = new ArrayList<>(), no = new ArrayList<>();
        for (ArbolDecision.Ejemplo e : datos) (e.valores()[mejorA].equals(mejorV) ? si : no).add(e);
        nodo.si = construir(si, profundidad + 1);   // llamadas recursivas
        nodo.no = construir(no, profundidad + 1);
        return nodo;
    }

    public double probabilidad(String[] v) { return probabilidad(raiz, v); }

    private double probabilidad(Nodo n, String[] v) {
        if (n.esHoja()) return n.probSi;
        return probabilidad(v[n.atributo].equals(n.valor) ? n.si : n.no, v);
    }

    public int contarNodos() { return contar(raiz); }

    private int contar(Nodo n) { return n.esHoja() ? 1 : 1 + contar(n.si) + contar(n.no); }

    /** Texto de las primeras preguntas del árbol (pre-order, recursivo). */
    public String imprimir(int maxNivel) {
        StringBuilder sb = new StringBuilder();
        imprimir(raiz, "", 0, maxNivel, sb);
        return sb.toString();
    }

    private void imprimir(Nodo n, String sangria, int nivel, int max, StringBuilder sb) {
        if (n.esHoja() || nivel >= max) {
            sb.append(sangria).append(String.format("-> P(le gusta)=%.2f (n=%d)%n", n.probSi, n.n));
            return;
        }
        sb.append(sangria).append("¿").append(nombres[n.atributo]).append(" = ").append(n.valor).append("?\n");
        sb.append(sangria).append(" Sí:\n");
        imprimir(n.si, sangria + "   ", nivel + 1, max, sb);
        sb.append(sangria).append(" No:\n");
        imprimir(n.no, sangria + "   ", nivel + 1, max, sb);
    }
}
