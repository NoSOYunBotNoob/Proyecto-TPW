package itch.tpw.config;

/** Lista exacta de lecturas anonimas; no abre los GET privados. */
public final class RutasPublicas {
    private RutasPublicas() {}
    public static boolean esLectura(String metodo, String ruta) {
        if (!("GET".equals(metodo) || "HEAD".equals(metodo))) return false;
        return ruta.equals("/api/publico/eventos") || ruta.matches("/api/publico/eventos/-?[0-9]+");
    }
}
