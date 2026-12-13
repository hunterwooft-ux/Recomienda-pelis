package streamflix;

import java.util.*;

/**
 * Genera un conjunto de datos FICTICIO y reproducible (semilla fija).
 * Cada usuario tiene afinidades ocultas por género que dependen de su edad;
 * las notas observadas son la "verdad" más ruido.
 */
public class GeneradorDatos {

    public static final String[] GENEROS = {
        "Acción", "Comedia", "Drama", "Ciencia Ficción", "Terror", "Romance", "Animación", "Documental"
    };
    private static final String[] PAISES = {"Perú", "México", "Colombia", "Chile", "España", "Argentina"};
    private static final String[] ADJ = {"Último", "Oscuro", "Eterno", "Salvaje", "Silencioso", "Perdido",
        "Brillante", "Secreto", "Lejano", "Frágil", "Infinito", "Dorado"};
    private static final String[] SUS = {"Horizonte", "Reino", "Viaje", "Destino", "Camino", "Misterio",
        "Verano", "Código", "Océano", "Legado", "Refugio", "Instante"};

    // Pesos de afinidad base por grupo de edad (mismo orden que GENEROS)
    private static final double[] W_JOVEN  = {0.9, 0.7, 0.3, 0.9, 0.5, 0.3, 1.0, 0.1};
    private static final double[] W_ADULTO = {0.7, 0.8, 0.6, 0.7, 0.4, 0.6, 0.4, 0.4};
    private static final double[] W_MAYOR  = {0.3, 0.6, 1.0, 0.2, 0.2, 0.8, 0.2, 0.9};

    private final Random rnd;
    public final List<Pelicula> peliculas = new ArrayList<>();
    public final List<Usuario> usuarios = new ArrayList<>();
    public final List<Calificacion> calificaciones = new ArrayList<>();
    /** afinidad[indiceUsuario][indiceGenero] en [0,1]; es la "verdad oculta". */
    public final double[][] afinidad;

    public GeneradorDatos(long semilla, int nUsuarios, int nPeliculas) {
        this.rnd = new Random(semilla);
        generarPeliculas(nPeliculas);
        afinidad = new double[nUsuarios][GENEROS.length];
        generarUsuarios(nUsuarios);
        generarCalificaciones();
    }

    public static int indiceGenero(String g) {
        for (int i = 0; i < GENEROS.length; i++) if (GENEROS[i].equals(g)) return i;
        return -1;
    }

    private void generarPeliculas(int n) {
        Set<String> usados = new HashSet<>();
        for (int i = 1; i <= n; i++) {
            String genero = GENEROS[rnd.nextInt(GENEROS.length)];
            String titulo;
            do {
                titulo = "El " + ADJ[rnd.nextInt(ADJ.length)] + " " + SUS[rnd.nextInt(SUS.length)];
            } while (!usados.add(titulo));
            int anio = 1990 + rnd.nextInt(35);
            int duracion = 80 + rnd.nextInt(91);
            double calidad = Math.max(0.05, Math.min(1.0, 0.55 + 0.2 * rnd.nextGaussian()));
            peliculas.add(new Pelicula(i, titulo, genero, anio, duracion, Math.round(calidad * 100) / 100.0));
        }
    }

    private void generarUsuarios(int n) {
        for (int i = 0; i < n; i++) {
            int edad = 16 + rnd.nextInt(55);
            usuarios.add(new Usuario(i + 1, edad, PAISES[rnd.nextInt(PAISES.length)]));
            double[] w = edad < 25 ? W_JOVEN : (edad < 45 ? W_ADULTO : W_MAYOR);
            // dos géneros favoritos elegidos según el peso del grupo de edad
            int fav1 = elegirPonderado(w, -1);
            int fav2 = elegirPonderado(w, fav1);
            int odiado = rnd.nextInt(GENEROS.length);
            for (int g = 0; g < GENEROS.length; g++) {
                afinidad[i][g] = 0.15 + 0.30 * rnd.nextDouble();
            }
            afinidad[i][fav1] = 0.85 + 0.15 * rnd.nextDouble();
            afinidad[i][fav2] = 0.75 + 0.15 * rnd.nextDouble();
            if (odiado != fav1 && odiado != fav2) afinidad[i][odiado] = 0.10 * rnd.nextDouble();
        }
    }

    private int elegirPonderado(double[] w, int excluir) {
        double total = 0;
        for (int i = 0; i < w.length; i++) if (i != excluir) total += w[i];
        double r = rnd.nextDouble() * total;
        for (int i = 0; i < w.length; i++) {
            if (i == excluir) continue;
            r -= w[i];
            if (r <= 0) return i;
        }
        return w.length - 1;
    }

    /** Nota esperada real (1-5) sin ruido: sirve como "oráculo" para la simulación. */
    public double verdad(Usuario u, Pelicula p) {
        double aff = afinidad[u.id() - 1][indiceGenero(p.genero())];
        double era = u.edad() < 30 ? (p.anio() >= 2010 ? 1.0 : 0.4) : 0.7;
        double s = 0.65 * aff + 0.25 * p.calidad() + 0.10 * era;
        s = Math.max(0, Math.min(1, s));
        return 1 + 4 * s;
    }

    /** Fracción de la película que el usuario vería (0.25 - 1.0). */
    public double fraccionVista(Usuario u, Pelicula p) {
        return Math.min(1.0, 0.25 + 0.75 * (verdad(u, p) - 1) / 4.0);
    }

    private void generarCalificaciones() {
        for (Usuario u : usuarios) {
            int cantidad = 20 + rnd.nextInt(21);
            // muestreo ponderado sin reemplazo (Efraimidis-Spirakis): más exposición a géneros afines
            List<double[]> claves = new ArrayList<>();
            for (int j = 0; j < peliculas.size(); j++) {
                Pelicula p = peliculas.get(j);
                double w = 1 + 3 * afinidad[u.id() - 1][indiceGenero(p.genero())];
                double clave = -Math.log(1 - rnd.nextDouble()) / w;
                claves.add(new double[]{clave, j});
            }
            claves.sort(Comparator.comparingDouble(a -> a[0]));
            for (int k = 0; k < cantidad; k++) {
                Pelicula p = peliculas.get((int) claves.get(k)[1]);
                double v = verdad(u, p);
                int nota = (int) Math.round(Math.max(1, Math.min(5, v + 0.6 * rnd.nextGaussian())));
                int minutos = (int) (p.duracion() * fraccionVista(u, p) * (0.85 + 0.3 * rnd.nextDouble()));
                calificaciones.add(new Calificacion(u.id(), p.id(), nota, Math.min(minutos, p.duracion())));
            }
        }
    }
}
