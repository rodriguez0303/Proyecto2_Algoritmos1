package convitec;

/** Punto de entrada sencillo para IntelliJ o una terminal. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        // Evita que el acceso alternativo arranque una aplicación incompleta.
        convitec.configuracion.AplicacionConviTEC.main(args);
    }
}
