package streamflix;

import java.util.ArrayList;
import java.util.List;

/** Merge sort recursivo (divide y vencerás) para ordenar recomendaciones de mayor a menor puntaje. */
public final class Ordenamiento {
    private Ordenamiento() {}

    public static List<Recomendacion> mergeSort(List<Recomendacion> lista) {
        if (lista.size() <= 1) return lista;
        int medio = lista.size() / 2;
        List<Recomendacion> izq = mergeSort(new ArrayList<>(lista.subList(0, medio)));
        List<Recomendacion> der = mergeSort(new ArrayList<>(lista.subList(medio, lista.size())));
        return mezclar(izq, der);
    }

    private static List<Recomendacion> mezclar(List<Recomendacion> a, List<Recomendacion> b) {
        List<Recomendacion> r = new ArrayList<>(a.size() + b.size());
        int i = 0, j = 0;
        while (i < a.size() && j < b.size()) {
            r.add(a.get(i).puntaje() >= b.get(j).puntaje() ? a.get(i++) : b.get(j++));
        }
        while (i < a.size()) r.add(a.get(i++));
        while (j < b.size()) r.add(b.get(j++));
        return r;
    }
}
