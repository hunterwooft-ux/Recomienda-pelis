package streamflix;

import java.util.*;

/**
 * Árbol de decisión ID3 (entropía + ganancia de información) para predecir si a un usuario
 * "le gustará" una película (nota >= 4). Toda la construcción y consulta es RECURSIVA.
 */
public class ArbolDecision {

    public record Ejemplo(String[] valores, boolean leGusta) {}

    public static final class Nodo {
        String atributo;                       // null si es hoja
        int indiceAtributo = -1;
        double ganancia;
        int n;
        double probSi;                         // proporción de "le gusta" en este nodo
        final Map<String, Nodo> hijos = new TreeMap<>();
        boolean esHoja() { return atributo == null; }
    }

    private final int maxProfundidad;
    private final int minMuestras;
    private final String[] nombres;
    private Nodo raiz;
    private int totalEntrenamiento;

    public ArbolDecision(String[] nombres, int maxProfundidad, int minMuestras) {
        this.nombres = nombres;
        this.maxProfundidad = maxProfundidad;
        this.minMuestras = minMuestras;
    }

    public void entrenar(List<Ejemplo> datos) {
        totalEntrenamiento = datos.size();
        Set<Integer> atributos = new TreeSet<>();
        for (int i = 0; i < nombres.length; i++) atributos.add(i);
        raiz = construir(datos, atributos, 0);
    }

    static double entropia(List<Ejemplo> datos) {
        if (datos.isEmpty()) return 0;
        double p = datos.stream().filter(Ejemplo::leGusta).count() / (double) datos.size();
        if (p == 0 || p == 1) return 0;
        return -p * log2(p) - (1 - p) * log2(1 - p);
    }

    private static double log2(double x) { return Math.log(x) / Math.log(2); }

    private static Map<String, List<Ejemplo>> dividir(List<Ejemplo> datos, int atributo) {
        Map<String, List<Ejemplo>> g = new TreeMap<>();
        for (Ejemplo e : datos) g.computeIfAbsent(e.valores()[atributo], k -> new ArrayList<>()).add(e);
        return g;
    }

    static double ganancia(List<Ejemplo> datos, int atributo) {
        double resto = 0;
        for (List<Ejemplo> sub : dividir(datos, atributo).values()) {
            resto += (sub.size() / (double) datos.size()) * entropia(sub);
        }
        return entropia(datos) - resto;
    }

    /** Construcción recursiva: caso base = nodo puro, sin atributos, poca data o profundidad máxima. */
    private Nodo construir(List<Ejemplo> datos, Set<Integer> atributos, int profundidad) {
        Nodo nodo = new Nodo();
        nodo.n = datos.size();
        nodo.probSi = datos.isEmpty() ? 0.5 : datos.stream().filter(Ejemplo::leGusta).count() / (double) datos.size();
        if (entropia(datos) == 0 || atributos.isEmpty() || profundidad >= maxProfundidad || datos.size() < minMuestras) {
            return nodo; // hoja
        }
        int mejor = -1;
        double mejorGanancia = 1e-9;
        for (int a : atributos) {
            double g = ganancia(datos, a);
            if (g > mejorGanancia) { mejorGanancia = g; mejor = a; }
        }
        if (mejor < 0) return nodo;
        nodo.atributo = nombres[mejor];
        nodo.indiceAtributo = mejor;
        nodo.ganancia = mejorGanancia;
        Set<Integer> restantes = new TreeSet<>(atributos);
        restantes.remove(mejor);
        for (var e : dividir(datos, mejor).entrySet()) {
            nodo.hijos.put(e.getKey(), construir(e.getValue(), restantes, profundidad + 1)); // llamada recursiva
        }
        return nodo;
    }

    /** Probabilidad de que le guste (descenso recursivo por el árbol). */
    public double probabilidad(String[] valores) {
        return probabilidad(raiz, valores);
    }

    private double probabilidad(Nodo nodo, String[] v) {
        if (nodo.esHoja()) return nodo.probSi;
        Nodo hijo = nodo.hijos.get(v[nodo.indiceAtributo]);
        if (hijo == null) return nodo.probSi; // valor no visto: usar la estimación del nodo actual
        return probabilidad(hijo, v);
    }

    public int contarNodos() { return contarNodos(raiz); }

    private int contarNodos(Nodo n) {
        int total = 1;
        for (Nodo h : n.hijos.values()) total += contarNodos(h);
        return total;
    }

    public int profundidad() { return profundidad(raiz); }

    private int profundidad(Nodo n) {
        int max = 0;
        for (Nodo h : n.hijos.values()) max = Math.max(max, 1 + profundidad(h));
        return max;
    }

    /** Importancia de cada atributo = suma recursiva de (n/N * ganancia) de los nodos que lo usan. */
    public Map<String, Double> importancia() {
        Map<String, Double> imp = new LinkedHashMap<>();
        for (String s : nombres) imp.put(s, 0.0);
        acumular(raiz, imp);
        double total = imp.values().stream().mapToDouble(d -> d).sum();
        if (total > 0) imp.replaceAll((k, v) -> v / total);
        return imp;
    }

    private void acumular(Nodo n, Map<String, Double> imp) {
        if (!n.esHoja()) imp.merge(n.atributo, n.n / (double) totalEntrenamiento * n.ganancia, Double::sum);
        for (Nodo h : n.hijos.values()) acumular(h, imp);
    }

    /** Representación textual del árbol (recursiva), limitada a cierta profundidad. */
    public String imprimir(int profundidadMax) {
        StringBuilder sb = new StringBuilder();
        imprimir(raiz, "", profundidadMax, 0, sb);
        return sb.toString();
    }

    private void imprimir(Nodo n, String sangria, int max, int nivel, StringBuilder sb) {
        if (n.esHoja() || nivel >= max) {
            sb.append(sangria).append(String.format("-> P(le gusta)=%.2f  (n=%d)%n", n.probSi, n.n));
            return;
        }
        for (var e : n.hijos.entrySet()) {
            sb.append(sangria).append("[").append(n.atributo).append(" = ").append(e.getKey()).append("]\n");
            imprimir(e.getValue(), sangria + "   ", max, nivel + 1, sb);
        }
    }

    private String etiqueta(Nodo n) {
        return n.esHoja() ? String.format("Hoja(P=%.2f, n=%d)", n.probSi, n.n) : n.atributo;
    }

    /** Recorrido pre-order recursivo: primero el nodo y luego sus hijos. */
    public List<String> preOrden() {
        List<String> r = new ArrayList<>();
        preOrden(raiz, r);
        return r;
    }

    private void preOrden(Nodo n, List<String> r) {
        r.add(etiqueta(n));
        for (Nodo h : n.hijos.values()) preOrden(h, r);
    }

    /** Recorrido post-order recursivo: primero los hijos y luego el nodo. */
    public List<String> postOrden() {
        List<String> r = new ArrayList<>();
        postOrden(raiz, r);
        return r;
    }

    private void postOrden(Nodo n, List<String> r) {
        for (Nodo h : n.hijos.values()) postOrden(h, r);
        r.add(etiqueta(n));
    }
}
