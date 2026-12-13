package streamflix;

/** Convierte un par (usuario, película) en atributos categóricos para el árbol de decisión. */
public final class Caracteristicas {
    private Caracteristicas() {}

    public static final String[] NOMBRES = {
        "afinidadGenero", "genero", "decada", "duracion", "calidadPelicula", "grupoEdad"
    };

    /**
     * @param notaExcluir si es no nulo, se excluye esa nota del cálculo de afinidad (leave-one-out)
     *                    para evitar fuga de información al entrenar.
     */
    public static String[] de(Usuario u, Pelicula p, ModeloContenido contenido, Integer notaExcluir) {
        double afin = contenido.mediaGenero(u.id(), p.genero(), notaExcluir);
        String sAfin = Double.isNaN(afin) ? "Desconocida" : afin >= 4.0 ? "Alta" : afin >= 3.0 ? "Media" : "Baja";
        double mp = contenido.mediaPelicula(p.id());
        String sCal = Double.isNaN(mp) ? "Desconocida" : mp >= 3.8 ? "Alta" : mp >= 3.0 ? "Media" : "Baja";
        return new String[]{sAfin, p.genero(), p.decada(), p.categoriaDuracion(), sCal, u.grupoEdad()};
    }
}
