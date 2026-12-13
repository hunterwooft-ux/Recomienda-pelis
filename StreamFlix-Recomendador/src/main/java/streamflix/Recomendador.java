package streamflix;

import java.util.*;

/** Recomendador HÍBRIDO: combina filtrado colaborativo, contenido y árbol de decisión. */
public class Recomendador {
    public static final double W_COLAB = 0.45, W_CONT = 0.35, W_ARBOL = 0.20;

    public final SistemaActual actual;
    public final ModeloColaborativo colaborativo;
    public final ModeloContenido contenido;
    public final ArbolDecision arbol;
    public final List<ArbolDecision.Ejemplo> ejemplos = new ArrayList<>();
    private final List<Pelicula> peliculas;
    private final Map<Integer, Usuario> usuarios = new HashMap<>();
    private final Map<Integer, Set<Integer>> vistos = new HashMap<>();

    public Recomendador(List<Pelicula> peliculas, List<Usuario> listaUsuarios, List<Calificacion> train) {
        this.peliculas = peliculas;
        for (Usuario u : listaUsuarios) usuarios.put(u.id(), u);
        for (Calificacion c : train) vistos.computeIfAbsent(c.usuarioId(), k -> new HashSet<>()).add(c.peliculaId());
        actual = new SistemaActual(train);
        colaborativo = new ModeloColaborativo(train, 20);
        contenido = new ModeloContenido(peliculas, train);
        arbol = new ArbolDecision(Caracteristicas.NOMBRES, 4, 30);
        Map<Integer, Pelicula> porId = new HashMap<>();
        for (Pelicula p : peliculas) porId.put(p.id(), p);
        List<ArbolDecision.Ejemplo> datos = ejemplos;
        for (Calificacion c : train) {
            Usuario u = usuarios.get(c.usuarioId());
            Pelicula p = porId.get(c.peliculaId());
            datos.add(new ArbolDecision.Ejemplo(Caracteristicas.de(u, p, contenido, c.nota()), c.nota() >= 4));
        }
        arbol.entrenar(datos);
    }

    public double probArbol(int usuarioId, Pelicula p) {
        return arbol.probabilidad(Caracteristicas.de(usuarios.get(usuarioId), p, contenido, null));
    }

    public double predecirArbol(int usuarioId, Pelicula p) { return 1 + 4 * probArbol(usuarioId, p); }

    public double predecirHibrido(int usuarioId, Pelicula p) {
        return W_COLAB * colaborativo.predecir(usuarioId, p.id())
             + W_CONT * contenido.predecir(usuarioId, p.id())
             + W_ARBOL * predecirArbol(usuarioId, p);
    }

    /** Top-N películas NO vistas, ordenadas con merge sort recursivo. */
    public List<Recomendacion> recomendar(int usuarioId, int n) {
        Set<Integer> yaVistas = vistos.getOrDefault(usuarioId, Set.of());
        List<Recomendacion> candidatas = new ArrayList<>();
        for (Pelicula p : peliculas) {
            if (!yaVistas.contains(p.id())) candidatas.add(new Recomendacion(p, predecirHibrido(usuarioId, p)));
        }
        List<Recomendacion> ordenadas = Ordenamiento.mergeSort(candidatas);
        return new ArrayList<>(ordenadas.subList(0, Math.min(n, ordenadas.size())));
    }

    /** Top-N del sistema actual (ranking general no personalizado). */
    public List<Recomendacion> recomendarActual(int usuarioId, int n) {
        Set<Integer> yaVistas = vistos.getOrDefault(usuarioId, Set.of());
        List<Recomendacion> candidatas = new ArrayList<>();
        for (Pelicula p : peliculas) {
            if (!yaVistas.contains(p.id())) candidatas.add(new Recomendacion(p, actual.predecir(p.id())));
        }
        List<Recomendacion> ordenadas = Ordenamiento.mergeSort(candidatas);
        return new ArrayList<>(ordenadas.subList(0, Math.min(n, ordenadas.size())));
    }

    public List<Recomendacion> recomendarPorModelo(int usuarioId, int n, String modelo) {
        Set<Integer> yaVistas = vistos.getOrDefault(usuarioId, Set.of());
        List<Recomendacion> c = new ArrayList<>();
        for (Pelicula p : peliculas) {
            if (yaVistas.contains(p.id())) continue;
            double s = switch (modelo) {
                case "colab" -> colaborativo.predecir(usuarioId, p.id());
                case "contenido" -> contenido.predecir(usuarioId, p.id());
                default -> predecirArbol(usuarioId, p);
            };
            c.add(new Recomendacion(p, s));
        }
        List<Recomendacion> o = Ordenamiento.mergeSort(c);
        return new ArrayList<>(o.subList(0, Math.min(n, o.size())));
    }
}
