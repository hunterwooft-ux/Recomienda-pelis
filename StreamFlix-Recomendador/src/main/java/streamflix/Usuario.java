package streamflix;

/** Suscriptor de la plataforma (datos ficticios). */
public record Usuario(int id, int edad, String pais) {

    public String grupoEdad() {
        if (edad < 25) return "Joven";
        if (edad < 45) return "Adulto";
        return "Mayor";
    }
}
