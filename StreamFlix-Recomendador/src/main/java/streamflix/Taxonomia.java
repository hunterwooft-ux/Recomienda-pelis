package streamflix;

import java.util.*;

/**
 * Jerarquía de categorías (árbol n-ario) para explorar recomendaciones por rama.
 * Todas las operaciones son recursivas.
 */
public class Taxonomia {
    public final String nombre;
    public final List<Taxonomia> hijos = new ArrayList<>();

    public Taxonomia(String nombre, Taxonomia... hs) {
        this.nombre = nombre;
        hijos.addAll(Arrays.asList(hs));
    }

    public static Taxonomia catalogoStreamFlix() {
        return new Taxonomia("Catálogo",
            new Taxonomia("Entretenimiento", new Taxonomia("Acción"), new Taxonomia("Comedia"), new Taxonomia("Animación")),
            new Taxonomia("Emocional", new Taxonomia("Drama"), new Taxonomia("Romance")),
            new Taxonomia("Fantasía y suspenso", new Taxonomia("Ciencia Ficción"), new Taxonomia("Terror")),
            new Taxonomia("Realidad", new Taxonomia("Documental")));
    }

    public boolean esHoja() { return hijos.isEmpty(); }

    /** Cantidad de películas en esta rama (suma recursiva de las hojas). */
    public int contarPeliculas(Map<String, Integer> porGenero) {
        if (esHoja()) return porGenero.getOrDefault(nombre, 0);
        int total = 0;
        for (Taxonomia h : hijos) total += h.contarPeliculas(porGenero);
        return total;
    }

    /** Ruta desde la raíz hasta un género (búsqueda en profundidad), o null si no existe. */
    public List<String> ruta(String genero) {
        if (nombre.equals(genero)) return new ArrayList<>(List.of(nombre));
        for (Taxonomia h : hijos) {
            List<String> r = h.ruta(genero);
            if (r != null) { r.add(0, nombre); return r; }
        }
        return null;
    }

    /** Afinidad media de la rama (promedio recursivo de las hojas). */
    public double afinidadMedia(Map<String, Double> afinidad) {
        if (esHoja()) return afinidad.getOrDefault(nombre, 0.0);
        double s = 0;
        for (Taxonomia h : hijos) s += h.afinidadMedia(afinidad);
        return s / hijos.size();
    }

    /** Desciende por la rama de mayor afinidad hasta una hoja y devuelve el recorrido. */
    public List<String> mejorRama(Map<String, Double> afinidad) {
        List<String> camino = new ArrayList<>();
        camino.add(nombre);
        if (esHoja()) return camino;
        Taxonomia mejor = hijos.get(0);
        double mejorA = -1;
        for (Taxonomia h : hijos) {
            double a = h.afinidadMedia(afinidad);
            if (a > mejorA) { mejorA = a; mejor = h; }
        }
        camino.addAll(mejor.mejorRama(afinidad));
        return camino;
    }

    public void imprimir(String sangria, Map<String, Integer> porGenero, StringBuilder sb) {
        sb.append(sangria).append(nombre).append(" (").append(contarPeliculas(porGenero)).append(")\n");
        for (Taxonomia h : hijos) h.imprimir(sangria + "  ", porGenero, sb);
    }
}
